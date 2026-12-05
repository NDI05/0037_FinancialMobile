# Gap Kontrak FR-27 — 5 Desember 2026

**Status:** PARTIAL — filter sumber dan pagination sudah diperbaiki di klien; filter hari masih lokal; tidak ada perubahan backend atau OpenAPI pada lane ini.

**Basis yang diperiksa**

- SRS v0.8, FR-27 (baris 285) dan NFR-15 (baris 442).
- OpenAPI live `GET /v1/transactions` dan salinan repo backend `main` @ `4d025dc`.
- Handler `internal/httpapi/handlers_data.go` dan store `internal/store/transactions.go` pada SHA tersebut.
- Android `work/sprint5-fr27` @ `59bc153` ditambah perubahan Analisis/status pada lane ini.

## 1. Isi requirement

FR-27 meminta filter **bulan/tanggal, bank, kategori, arah, dan sumber**, pencarian deskripsi, rentang tampil **tidak lebih dari 31 hari**, cursor yang stabil, serta truncation/continuation yang terlihat. Detail transaksi harus menunjukkan sumber dan provenance.

## 2. Ringkasan per area

| Area | Status | Catatan |
|---|---|---|
| Bulan dan batas 31 hari | PASS | `month` wajib berformat `YYYY-MM`; satu bulan kalender maksimal 31 hari. Klien tidak pernah meminta rentang lebih besar. |
| Tanggal/hari | PARTIAL | Tidak ada predikat `day`/`from`/`to` di kontrak. Chip hari memfilter baris yang sudah dimuat; baris hari itu yang berada di halaman berikutnya baru muncul setelah "Muat lagi". |
| Bank | PASS | `bankId` dikirim klien dan menjadi bagian scope cursor. |
| Kategori | PASS | `categoryId` dikirim klien dan menjadi bagian scope cursor. |
| Arah | PASS | `direction` dikirim klien dan menjadi bagian scope cursor. |
| Sumber | PASS (diperbaiki) | Sebelumnya hanya filter lokal; sejak `59bc153` klien mengirim `source` ke server dan cursor di-reset saat chip berubah. |
| Pencarian deskripsi | PARTIAL | `q` dibatasi 120 karakter; server memindai maksimal 2.000 baris per halaman. Truncation dan cursor lanjutan tersedia, tetapi tidak ada cara meminta hasil di luar batas pindai selain melanjutkan cursor. |
| Cursor stabil | PASS | Keyset `(event_at_ms DESC, id DESC)` dengan scope owner+bulan+filter; cursor dari scope lain ditolak `400 invalid_cursor`. |
| Truncation/continuation | PASS | `nextCursor` menjadi "Muat lagi"; `search.truncated` ditampilkan sebagai "Server memeriksa N transaksi; hasil mungkin belum lengkap." |
| Retensi 12 bulan WIB | PASS | Bulan yang seluruhnya kedaluwarsa ditolak; bulan batas dipotong ke awal window. Klien juga meng-clamp bulan sebelum meminta. |
| Detail: sumber dan provenance | PARTIAL | Detail menampilkan sumber Manual/Email dan atribut aman; provenance mentah (mis. versi parser atau message id) sengaja tidak ditampilkan karena NFR-18. |

## 3. Bukti kode

### Kontrak dan server

- `internal/httpapi/openapi.json`, `GET /v1/transactions`: parameter `month` (wajib, pola `^[0-9]{4}-(0[1-9]|1[0-2])$`), `bankId`, `categoryId`, `direction`, `source`, `q`, `limit` (1–100), `cursor`. Tidak ada `day`, `from`, atau `to`.
- `internal/httpapi/handlers_data.go:343-365`: handler meneruskan `month`, filter, `limit`, dan `cursor` apa adanya ke store.
- `internal/store/transactions.go:217-231`: `limit` di-clamp 1–100, rentang bulan dari `ParseMonth`, lalu `retention.Window.ClampMonthStart` memotong bulan batas.
- `internal/store/transactions.go:260-275`: cursor adalah keyset `(event_at_ms < ? OR (event_at_ms = ? AND id < ?))`; scope cursor mencakup owner, bulan, kategori, arah, sumber, bank, dan query.
- `internal/store/transactions.go:300-330`: pencarian memindai maksimal `searchScanWindow = 2000` baris; bila pindai habis, `truncated=true` dan cursor tetap diberikan dari baris terakhir yang diperiksa.
- `internal/store/store.go:182-196`: `ParseMonth` memakai batas bulan WIB (`Asia/Jakarta`), bukan UTC.
- `internal/httpapi/retention.go:49-59`: bulan yang seluruhnya di luar window ditolak sebelum handler menyentuh store.

### Klien Android

- `PamApiClient.kt:233-262`: `searchTransactions` mengirim `month`, `limit` (di-clamp 1–100), `q`, `categoryId`, `direction`, `bankId`, `source`, dan `cursor`.
- `ServerFinanceRepositoryImpl.kt:176-200`: memetakan `nextCursor`, `search.scanned`, dan `search.truncated` ke domain.
- `TransactionsViewModel.kt:289-314`: perubahan bulan, hari, kategori, arah, query, bank, atau sumber memicu `requestLoad` baru.
- `TransactionsViewModel.kt:497-507`: halaman pertama selalu memakai `cursor = null`, sehingga cursor tidak pernah dipakai ulang setelah filter berubah.
- `TransactionsViewModel.kt:549-606`: "Muat lagi" memakai cursor dan scope yang tersimpan; hasil digabung dengan `distinctBy { it.id }`.
- `TransactionsViewModel.kt:638-660`: filter hari diterapkan di klien atas `allItems`; chip hari tidak menjadi predikat server.
- `TransactionsViewModel.kt:316-331`: bulan dari route atau pilihan tab di-clamp ke window retensi sebelum diminta.
- `TransactionsScreen.kt:487-497`: truncation pencarian ditampilkan; `nextCursor` menjadi tombol "Muat lagi".
- `TransactionDetailScreen.kt:126-129`: detail menampilkan label sumber Manual/Email.

## 4. Gap yang tersisa

1. **Filter hari tidak eksak saat pagination (prioritas utama).** `day` hanya memotong `allItems` yang sudah dimuat. Bila satu hari memiliki lebih dari satu halaman baris, halaman pertama bisa menampilkan sebagian hari itu; pengguna harus menekan "Muat lagi" sampai `hasMore=false`. Indikator `hasMore` bersifat bulanan, bukan "hari ini masih ada lagi".
2. **Pencarian dibatasi 2.000 baris per halaman.** Truncation terlihat dan cursor lanjutan tersedia, tetapi tidak ada cara melompat ke hasil setelah batas pindai selain melanjutkan halaman. Ini dapat diterima sebagai perilaku yang jujur, tetapi perlu keputusan produk.
3. **Provenance detail terbatas.** Sumber dan atribut aman sudah tampil; versi parser, fingerprint, atau ID pesan tidak ditampilkan. ID pesan memang tidak boleh masuk UI/log (NFR-18), jadi "provenance" perlu didefinisikan ulang bila PM menginginkan lebih dari sumber.

## 5. Usulan kontrak untuk keputusan PM

**Opsi A — tambah `day` (rekomendasi, perubahan minimum).**

- `GET /v1/transactions?month=YYYY-MM&day=YYYY-MM-DD`.
- Validasi: `day` harus berada di dalam `month`; format tanggal WIB; tidak boleh masa depan atau di luar retensi.
- Store menambah predikat `event_at_ms >= dayStart AND event_at_ms < dayEnd`; cursor scope memasukkan `day`.
- Klien mengirim `day` saat chip hari aktif dan menghapus filter lokal (atau mempertahankannya sebagai guard).
- Keuntungan: cocok dengan day strip yang sudah ada, tidak membuka rentang arbitrer, dan tidak memerlukan aturan 31 hari baru.

**Opsi B — tambah `from` dan `to`.**

- `from`/`to` inklusif dalam WIB, validasi `to - from <= 31 hari`, keduanya wajib bila salah satu dikirim.
- Lebih umum, tetapi menambah permukaan validasi, cursor scope, dan tes; belum dibutuhkan UI saat ini.

**Keputusan PM yang diminta**

1. Pilih Opsi A atau B; bila B, tegaskan apakah batas 31 hari dihitung inklusif dan bagaimana bulan batas retensi diperlakukan.
2. Putuskan apakah batas pindai pencarian 2.000 baris diterima sebagai truncation yang jujur, atau pencarian harus dapat melanjutkan tanpa batas.
3. Definisikan "provenance" yang wajib terlihat di detail tanpa melanggar NFR-18.
4. Konfirmasi bahwa `source` tidak berubah kontrak (hanya klien yang sebelumnya belum mengirimnya).

## 6. Perubahan yang sudah dilakukan

- `59bc153` — `fix(transactions): send the source filter to the server`: `PamApiClient`, `ServerFinanceRepository`/impl, `TransactionsViewModel`, dan tes.
- Tes terarah yang lulus pada lane ini: `PamApiClientTest` dan `TransactionsDirectionFilterTest` (permintaan `source`, reset cursor, dan paging).
- Dokumen ini tidak mengubah backend, OpenAPI, atau data produksi.

## 7. Verifikasi

- `assembleDebug` lane FR-27: PASS.
- Tes terarah FR-27/status/Analisis: lihat laporan Sprint 5 pada SHA integrasi final.
- Uji UI Xiaomi untuk filter hari dan "Muat lagi": dicatat pada matriks QA Sprint 5; bukan klaim lulus dari dokumen ini.
