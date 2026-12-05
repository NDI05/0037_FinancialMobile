# FR-27 — celah kontrak dan UI Transaksi

**Tanggal:** 5 Desember 2026 WIB · **Branch:** `work/sprint5-fr27` (basis `59bc153`) ·
**Worktree:** `fm-sprint5-se/pam-app-fr27`

Dokumen ini membandingkan FR-27 SRS Lock dengan kontrak backend yang aktif dan perilaku klien.
Sumber acuan: SRS v0.8 baris 285, `internal/httpapi/openapi.json`, `handlers_data.go`,
`internal/store/transactions.go`, serta kode Android di worktree ini. Tidak ada perubahan backend
atau OpenAPI dalam pekerjaan ini.

## Ringkasan

FR-27 meminta filter bulan/tanggal, bank, kategori, arah, dan sumber, pencarian deskripsi dengan
cursor stabil, serta tampilan truncation/continuation pada rentang tampil maksimal 31 hari. Detail
juga harus menampilkan sumber dan provenance.

Kontrak aktif sudah mendukung bulan, bank, kategori, arah, sumber, pencarian, cursor, dan
`search.scanned`/`search.truncated`. **Filter tanggal/hari tidak ada di kontrak**; klien masih
memfilternya secara lokal di atas halaman yang sudah dimuat. Dua hal yang belum sesuai FR-27 adalah
filter hari yang belum eksak sampai semua halaman dimuat, dan provenance detail yang tidak
ditampilkan. Keduanya butuh keputusan PM; tidak ada yang diubah di server.

## Kontrak yang aktif

| Bagian | Bukti | Catatan |
|---|---|---|
| Endpoint | `internal/httpapi/openapi.json:302-306`; `internal/httpapi/server.go:117` | `GET /v1/transactions`, terautentikasi. |
| Parameter | `openapi.json:304`; `handlers_data.go:343-352` | `month`, `bankId`, `categoryId`, `direction`, `source`, `q`, `limit`, `cursor`. Tidak ada `day`, `from`, atau `to`. |
| Filter SQL | `internal/store/transactions.go:217-267` | Bulan + bank + kategori + arah + sumber + query; semua predicate ikut ke scope cursor. |
| Cursor | `transactions.go:247-266` | Keyset `(event_at_ms, id)` menurun; cursor ditolak bila scope filter berubah. |
| Pencarian | `transactions.go:211-215`, `283-284`, `320-336` | Scan window 2.000 baris terdekripsi; `truncated` dan `nextCursor` tetap tersedia agar hasil lebih dalam bisa dijangkau. |
| Retensi | `internal/retention/policy.go:53-112`; `transactions.go:225-233` | Jendela bergulir 12 bulan WIB; awal bulan batas diklem. |
| Respons | `handlers_data.go:353-364`; `openapi.json:518` | `items`, `nextCursor`, `search.scanned`, `search.truncated`. |

## Tabel celah FR-27

| # | Kebutuhan FR-27 | Kontrak | Klien sekarang | Status / tindakan |
|---|---|---|---|---|
| 1 | Filter bulan | `month` wajib | `TransactionsViewModel` memakai bulan aktif dan retensi | **SESUAI** |
| 2 | Filter tanggal/hari | Tidak ada parameter hari | `renderServer()` memfilter `allItems` dengan tanggal lokal (`TransactionsViewModel.kt:640-646`); daftar hari dihitung dari halaman yang sudah dimuat (`648-650`) | **CELAH** — hasil hari baru lengkap setelah semua halaman dimuat. Perlu `day` atau `from`/`to` di kontrak, atau keputusan PM bahwa filter lokal dapat diterima. |
| 3 | Filter bank | `bankId` | Dikirim per halaman; cursor menyimpan bank | **SESUAI** |
| 4 | Filter kategori | `categoryId` | Kode kategori diresolusi ke id server sebelum query (`TransactionsViewModel.kt:683-700`) | **SESUAI** |
| 5 | Filter arah | `direction` | Dikirim per halaman | **SESUAI** |
| 6 | Filter sumber | `source` (`MANUAL`/`EMAIL`) | Dikirim sebagai predicate server, bukan filter lokal lagi (`PamApiClient.kt:233-256`; `ServerFinanceRepository.kt:240-250`; `ServerFinanceRepositoryImpl.kt:176-189`; `TransactionsViewModel.kt:497-507`, `564-575`) | **SESUAI** — diperbaiki di `59bc153`, tes di `TransactionsDirectionFilterTest.kt:120-145` dan `PamApiClientTest.kt:134-158`. |
| 7 | Pencarian deskripsi | `q` + scan 2.000 baris | Dikirim ke server; `scanned`/`truncated` ditampilkan (`TransactionsScreen.kt:494-500`) | **SESUAI** — batas scan adalah perilaku kontrak, bukan bug klien. |
| 8 | Cursor stabil | Keyset + scope filter | Cursor dibuang saat filter berubah; halaman berikutnya memakai `serverCursor` (`TransactionsViewModel.kt:520-575`) | **SESUAI** |
| 9 | Truncation / continuation | `nextCursor` + `truncated` | Footer “hasil mungkin belum lengkap” dan tombol muat lagi (`TransactionsScreen.kt:494-500`, `549-560`) | **SESUAI** |
| 10 | Rentang tampil ≤ 31 hari | Bulan kalender; retensi 12 bulan | Daftar bulanan; bulan batas retensi ditandai parsial (`UpdateStatusSheet.kt:190-217`) | **SESUAI** |
| 11 | Detail menampilkan sumber | `source` ada di respons | Chip `Manual`/`Email` di detail (`TransactionDetailScreen.kt:126-141`) | **SESUAI (sebagian)** — hanya label sumber. |
| 12 | Detail menampilkan provenance | `parserVersion`, `parserConfidence`, `fingerprint`, `categoryOrigin`, `categoryRuleVersion` ada di `transactionJSON` (`handlers_data.go:440-460`) | Tidak dirender; R-06 sengaja menghapus kartu “Asal data”/“Jejak Audit” (`TransactionDetailScreen.kt:87-89`) | **CELAH** — FR-27 meminta provenance, desain R-06 menghapusnya. Perlu keputusan PM: tampilkan provenance ringkas atau revisi FR-27/R-06. |

## Usulan kontrak (belum diterapkan)

Hanya relevan bila PM memilih filter hari di server:

1. Tambah `day=YYYY-MM-DD` **atau** `from`/`to` (ISO-8601, inklusif untuk hari) pada
   `GET /v1/transactions`.
2. Validasi bahwa rentang berada di dalam `month` dan jendela retensi; tolak kombinasi yang
   bertentangan dengan `400 invalid_request`.
3. Masukkan `day`/`from`/`to` ke `cursorScope` agar cursor tidak dapat dipakai ulang dengan rentang
   berbeda.
4. Pertahankan `search.scanned`/`search.truncated`; tidak perlu field baru.
5. Untuk provenance, tidak perlu kontrak baru: field sudah dikirim. Cukup keputusan UI apakah
   ditampilkan.

## Keputusan PM yang dibutuhkan

| ID | Keputusan | Pilihan | Dampak |
|---|---|---|---|
| PM-27-1 | Filter hari | (a) tambah `day`/`from`/`to` di kontrak; (b) pertahankan filter lokal dan terima bahwa hasil baru lengkap setelah semua halaman dimuat | (a) perubahan backend + OpenAPI + cursor scope; (b) tanpa perubahan server, tetapi UI harus menjelaskan cakupan halaman. |
| PM-27-2 | Provenance detail | (a) tampilkan provenance ringkas (parser/version/origin) tanpa nominal; (b) revisi FR-27 agar chip sumber dianggap cukup | (a) perubahan UI + tes; (b) perubahan SRS/desain, bukan kode. |
| PM-27-3 | Batas scan pencarian 2.000 baris | (a) terima sebagai batas kontrak; (b) minta backend menaikkan/mengubah strategi | (a) tidak ada kerja; (b) perubahan backend dan biaya query. |

## Yang diimplementasikan di klien

- `source` dikirim ke server dan menjadi bagian dari `ScreenFilters`, `QueryInput`, `ServerPageKey`,
  halaman pertama, dan `loadMore`; cursor tidak dibawa saat predicate berubah.
- Tidak ada perubahan pada kontrak, handler, OpenAPI, autentikasi, widget, atau FCM.
- Filter hari tetap lokal; dokumen ini tidak mengklaim hasil hari sudah eksak untuk seluruh bulan.

## Verifikasi

| Perintah / bukti | Status |
|---|---|
| `:app:testDebugUnitTest --tests 'com.pam.recap.ui.feature.transactions.*' --tests 'com.pam.recap.data.backend.*'` | **PASS** — 234 tes gabungan paket analysis/status/transactions/backend/AutoCategory, 0 gagal. |
| Bukti kontrak backend | Dibaca dari `0037-Backend-Financial` pada basis yang sama; tidak diubah. |
| Uji perangkat untuk filter hari | **NOT RUN** — tidak ada tapping UI dalam tugas ini. |

## Kesimpulan

FR-27 **PARTIAL**: filter bulan, bank, kategori, arah, sumber, pencarian, cursor, dan truncation
sudah sesuai kontrak. Filter hari dan provenance detail masih terbuka dan memerlukan keputusan PM;
keduanya tidak diselesaikan dengan perubahan server diam-diam.
