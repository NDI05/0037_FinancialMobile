# Diagnosis status drain kategori — 5 Desember 2026

**Tanggal:** 5 Desember 2026 WIB · **Branch:** `work/sprint5-fr27` (basis `59bc153`) ·
**Worktree:** `fm-sprint5-se/pam-app-fr27` · **Perangkat bukti:** Xiaomi `21061119AG` (read-only
logcat; tidak ada tapping UI dalam tugas ini)

Dokumen ini memisahkan dua keluhan yang terlihat sebagai satu baris status:

1. **Transaksi** menampilkan “Pembaruan terakhir gagal. Coba lagi nanti.”
2. **Kategori** menampilkan “Koneksi terputus. Pembaruan mencoba lagi otomatis.” tanpa aksi coba
   lagi.

Keduanya berbeda sumber dan berbeda perbaikan. Tidak ada nominal, email, merchant, atau isi
transaksi yang dicatat; bukti hanya memakai kode error, fase, dan jumlah.

## Bukti yang ada

| Waktu / sumber | Bukti | Arti |
|---|---|---|
| UAT 5 Des 2026 | `docs/reports/evidence/SPRINT5_ANDROID_2026-12-05.md:63` dan `:88` | Drain kategori gagal di server; 9 dari 11 transaksi belum terkategori; status menyimpan kegagalan sampai run berikutnya dan belum punya aksi coba lagi. |
| Logcat read-only, sekitar 10:57:25 WIB | `pam-auto-category: running pending=0 drained=0` | Worker melihat snapshot fase `RUNNING`, `pending=0`, `drained=0`. Tidak ada baris provider/network error. Ini **bukan bukti drain berhasil**; lihat penjelasan single-flight di bawah. |
| Status sheet UAT | `Transaksi: Pembaruan terakhir gagal. Coba lagi nanti.` dan `Kategori: Koneksi terputus…` | Baris transaksi memakai copy generik untuk kode yang tidak dipetakan; baris kategori memakai copy network. |

Tidak ada log server drain pada jendela tersebut. Karena itu penyebab kegagalan provider di server
**tidak dapat dipastikan** dari bukti klien; yang dapat dipastikan adalah bagaimana klien menyimpan
dan menampilkan kegagalan itu.

## Kontrak drain server yang relevan

Dibaca dari `0037-Backend-Financial` (read-only, tanpa perubahan):

- Enqueue memeriksa flag classifier lebih dulu: `503 category_unavailable` bila classifier mati
  (`handlers_category_queue.go:49-52`), lalu `403 consent_required` bila consent kategori belum
  diberikan (`54-56`).
- Drain memakai gate yang sama (`270-277`). State yang dikembalikan: `not_due` bila window 2 jam
  belum jatuh tempo (`134-169`), `budget_exhausted` bila anggaran habis (`216`), selain itu
  `empty`/`drained` dengan `pending` dan `nextDueAt`.
- Klien memetakan state itu ke `IDLE`/`WAITING`/`PAUSED` di `AutoCategoryUseCases.kt:281-295`.
- `503 category_unavailable` dipetakan menjadi `AppError.Validation(CATEGORY_DISABLED)` di
  `BackendErrors.kt:55-60`. Sebelum perbaikan, rule ini hilang saat `fail()` menyimpan kind.

Implikasinya: tombol retry memanggil drain normal. Bila window belum jatuh tempo, server menjawab
`not_due` dan tidak ada provider call; tombol tidak dapat memaksa window baru. Ini keputusan produk,
bukan bug yang boleh diselesaikan dengan mengubah server diam-diam.

## Akar masalah sisi klien

### 1. Status kategori disimpan di memori dan bertahan sampai drain berikutnya

- `CategoryStatusHolder` adalah `MutableStateFlow` in-memory; komentar kode menyebut kebenaran
  durable ada di antrean server (`AutoCategoryUseCases.kt:51-68`). Restart proses mereset seluruh
  status, termasuk `errorCode` (`65-67`).
- `execute()` menghapus `errorCode` hanya saat drain baru benar-benar mulai
  (`AutoCategoryUseCases.kt:269-272`). Jika drain gagal, `fail()` menulis
  `phase = NEEDS_ATTENTION` + `errorCode` (`303-318`).
- Akibatnya kegagalan lama tetap tampil sampai ada drain berikutnya yang benar-benar berjalan dan
  berhasil. Tidak ada tombol coba lagi sebelum perubahan ini; satu-satunya jalan adalah menunggu
  worker periodik atau membuka aplikasi.

### 2. Worker periodik bisa hanya melihat drain lain, bukan melakukan drain

`runIfConnected()` memakai `running.compareAndSet(false, true)`; bila gagal, ia mengembalikan
snapshot yang sedang ada tanpa menjalankan drain (`AutoCategoryUseCases.kt:91-99`). Worker lalu
mencatat snapshot itu (`AutoCategoryWorker.kt:35-40`).

Baris `pam-auto-category: running pending=0 drained=0` konsisten dengan kondisi ini: fase
`RUNNING` berasal dari drain lain yang baru mulai, sedangkan `pending=0`/`drained=0` adalah nilai
awal snapshot, bukan hasil akhir. Drain yang sedang berjalan bisa gagal setelah log itu, dan
kegagalannya kembali mengisi `errorCode`. Jadi log tersebut tidak membuktikan antrean kosong atau
drain sukses.

### 3. Baris “Transaksi: Pembaruan terakhir gagal” berasal dari cursor legacy yang basi

Di build hosted, pipeline sync perangkat dibatalkan saat aplikasi mulai
(`MainActivity.kt:248-249`), tetapi status legacy masih memuat `lastErrorCode` dari cursor yang
tersimpan. `hydrate()` menyalin `cursor.lastErrorCode` ke status saat start
(`AutoSyncUseCases.kt:329-342`), dan kode `watermark_unavailable` ditulis ketika server tidak
memberi batas atas (`AutoSyncUseCases.kt:470-490`). Karena pipeline legacy tidak berjalan lagi,
kode itu tidak pernah dibersihkan oleh sync sukses.

Status sheet sebelumnya merender seluruh `status.attention` tanpa melihat apakah proyeksi server
Gmail aktif. Perbaikan sekarang menyaring attention scope `TRANSACTIONS` saat
`serverSync.available` dan mempertahankan attention `CATEGORIES`
(`UpdateStatusSheet.kt:146-158`).

### 4. Copy status tidak sadar scope dan kehilangan rule validasi

Sebelum perubahan (basis `59bc153`):

- `reasonFor(code)` tidak menerima scope (`UpdateStatusSheet.kt:532-545` pada basis). Kode
  `permission_required` selalu menjadi “Akses email dicabut…”, termasuk saat kegagalan berasal dari
  kategori. Kode yang tidak dikenal selalu menjadi “Pembaruan terakhir gagal. Coba lagi nanti.”
- `fail()` menyimpan `error.kind.name.lowercase()` (`AutoCategoryUseCases.kt:307` pada basis).
  `AppError.Validation("category_unavailable")` karena itu tersimpan sebagai `validation`, bukan
  `category_unavailable`, sehingga copy spesifik “kategorisasi AI belum diaktifkan” tidak pernah
  tercapai.

## Perbaikan yang diterapkan

| Perbaikan | Bukti kode | Tes |
|---|---|---|
| Copy sadar scope; kegagalan kategori tidak pernah memakai copy Gmail | `UpdateStatusSheet.kt:565-596` (`reasonRes`, `transactionReasonRes`, `categoryReasonRes`) | `UpdateStatusReasonCopyTest` (5 tes) |
| Aksi “Coba kategorisasi lagi” khusus attention kategori, disabled saat `RUNNING` | `UpdateStatusSheet.kt:164-177`; `UpdateStatusViewModel.kt:125-131`; `UpdateStatusTopBarAction.kt:83` | `UpdateStatusLabelsTest` (2 tes baru) |
| Rule validasi dipertahankan (`category_unavailable`, `ai_category_consent_required`) | `AutoCategoryUseCases.kt:303-318` | `AutoCategoryUseCaseTest` (tes baru) |
| Build hosted tidak menampilkan error cursor legacy sebagai masalah transaksi | `UpdateStatusSheet.kt:146-158` | `UpdateStatusSheetServerSyncTest` (tes baru) |
| `watermark_unavailable` punya copy sendiri, bukan generik | `UpdateStatusSheet.kt:581` | `UpdateStatusReasonCopyTest` |

Yang **tidak** diubah: worker, jadwal 2 jam, anggaran server, kontrak drain, dan pipeline Gmail.
Tidak ada perubahan server.

## Rekomendasi dan keputusan PM

| ID | Rekomendasi / keputusan | Alasan | Dampak |
|---|---|---|---|
| PM-DR-1 | Tambahkan log server terstruktur untuk hasil drain: `state`, `errorCode`, `pending`, `drained`, `durationMs`, `correlationId`; tanpa email/merchant/nominal | Klien hanya menyimpan kind/rule, jadi penyebab provider tidak bisa diaudit dari perangkat | Perubahan backend + kebijakan retensi log |
| PM-DR-2 | Putuskan apakah kegagalan kategori perlu durable di klien atau cukup di server | Status in-memory hilang saat restart tanpa drain sukses; sebaliknya kegagalan bisa “hilang” hanya karena proses dibunuh | Perubahan storage/status kontrak bila durable |
| PM-DR-3 | Konfirmasi semantics tombol retry: tombol memakai drain normal (`ignoreDue=false`), jadi `not_due` berarti hanya memeriksa status. Putuskan apakah tombol boleh memaksa window (`ignoreDue`) dengan rate limit, atau label diubah menjadi “Periksa status” | Server tetap menjaga budget/window; label “Coba kategorisasi lagi” bisa menjanjikan drain yang belum tentu terjadi | Perubahan kontrak/endpoint atau copy + tes |
| PM-DR-4 | Putuskan apakah tombol retry disembunyikan saat `category_unavailable` | Retry tidak akan berhasil sampai flag server diaktifkan; copy sudah menjelaskan keadaan ini | Perubahan kecil di sheet + tes |
| PM-DR-5 | Pertimbangkan memindahkan pill/headline ke proyeksi server saat Gmail hosted | Sheet sudah menyaring error legacy, tetapi pill masih memakai `UpdateStatusUi.headline` dari mapper legacy dan bisa tetap “Perlu perhatian” karena error cursor basi | Perubahan mapper/VM + tes; residual gap saat ini |
| PM-DR-6 | Pastikan entry “Setujui kategorisasi merchant” benar-benar ada di Pengaturan dan copy izin kategori tidak disalahartikan sebagai izin Gmail | Copy baru mengarahkan ke Pengaturan; izin kategori adalah consent terpisah | Verifikasi UI/UAT |

## Status

| Item | Status |
|---|---|
| Diagnosis akar masalah klien | **PASS** — jalur status, single-flight, dan copy lama terbukti dari kode + log. |
| Diagnosis penyebab server | **NOT RUN** — tidak ada log server drain pada jendela tersebut; butuh PM-DR-1. |
| Perbaikan copy + retry + filter legacy | **PASS** — 234 tes paket analysis/status/transactions/backend/AutoCategory lulus, 0 gagal. |
| UAT ulang di Xiaomi | **NOT RUN** — tugas ini read-only dan tidak melakukan tapping. |
| Bukti bebas PII | **PASS** — hanya kode error, fase, dan jumlah yang dicatat. |

## Kesimpulan

“Pembaruan terakhir gagal” yang persisten bukan satu bug tunggal. Baris **transaksi** berasal dari
error cursor legacy yang tidak pernah dibersihkan di build hosted; baris **kategori** berasal dari
drain yang benar-benar gagal dan status in-memory yang bertahan sampai drain berikutnya. Klien
sekarang menjelaskan keduanya sesuai scope, menyembunyikan error legacy saat proyeksi server aktif,
dan menyediakan retry kategori. Penyebab kegagalan provider di server tetap **PARTIAL** sampai log
server tersedia.
