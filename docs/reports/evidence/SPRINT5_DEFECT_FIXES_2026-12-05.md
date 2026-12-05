# Verifikasi dan perbaikan defect Sprint 5 Android — 5 Desember 2026

**Tanggal:** 5 Desember 2026 WIB · **Branch:** `work/sprint5-feature` (basis
`feat/sprint-5-android` `5d2b5ee`) · **Worktree:** `fm-sprint5-se/pam-app-feature` ·
**Backend rujukan:** `0037-Backend-Financial` `main` `4d025dc` (read-only) ·
**Perangkat UAT:** Xiaomi `21061119AG` (tidak dipakai pada tugas ini; checklist untuk QA)

Dokumen ini mencatat defect yang terbukti dari kode dan kontrak, perbaikannya, hasil gate, serta
keputusan produk yang masih terbuka. Tidak ada nominal, email, merchant, token, atau data pribadi
yang dicatat.

## Ringkasan

Lima defect diperbaiki pada branch kerja, masing-masing dengan regression test:

| Area | Defect | Perbaikan | Commit |
|---|---|---|---|
| Status | Pill top bar memakai `UpdateStatusUi.headline` legacy, jadi build hosted bisa tetap “Perlu perhatian” karena error cursor yang tidak pernah dibersihkan | Proyeksi `forHostedGmail` menyaring attention transaksi, membersihkan `syncError`, dan membangun ulang headline dari fakta yang tersisa; attention kategori tetap tampil | `bbe8fe9` |
| Status | `serverSync` tidak dimuat bila sesi baru tersedia setelah shell ter-mount (login/cold start) | View model mengamati transisi owner dan membaca `GET /v1/gmail/status` tanpa membuka sheet | `126c6a5` |
| Transaksi | Kegagalan `GET /v1/categories` disamakan dengan kode kategori yang tidak ada, sehingga gangguan jaringan tampil sebagai “not found” | `CategoryResolution` memisahkan `Failed(error)` dari `Ready(id?)`; error provider dipertahankan, copy not-found hanya untuk daftar sukses tanpa kode | `96d9174` |
| Transaksi | `isRefreshing` menyimpan baris lama saat filter berubah tetapi tidak pernah dirender, sehingga daftar lama tampak seperti hasil filter baru | Bar tipis `transactions_refreshing` tampil sampai halaman baru tiba; baris lama tetap terlihat | `f33a6f1` |
| i18n | Judul English “No matching email found” pada daftar transaksi | Menjadi “No matching transactions” dengan tes resource English | `88b26ee` |

Remote code tip terverifikasi: `88b26ee` pada `origin/work/sprint5-feature`; dokumen ini
ditambahkan setelah commit kode tersebut.

## Gate pengujian

| Pemeriksaan | Hasil | Catatan |
|---|---|---|
| `:app:testDebugUnitTest` penuh | **PASS — 801 tes, 0 gagal, 0 error, 0 skipped** | 791 tes baseline + 10 tes baru |
| `:app:assembleDebug` | **PASS** | APK debug 50.065.455 B, sha256 `97d846a3c332…` |
| `:app:lintDebug` | **PASS — 0 error, 307 warning, 1 hint** | Baseline 308 warning; tidak ada error baru |
| UAT Xiaomi | **NOT RUN** | Tugas ini tidak memakai perangkat; checklist di bawah untuk QA |
| Backend | Tidak diubah | Hanya dibaca untuk verifikasi kontrak |

Tes baru mencakup proyeksi pill hosted, perhitungan ulang headline, pemuatan proyeksi setelah sesi
masuk, kegagalan daftar kategori vs kode hilang, bar refresh saat baris lama dipertahankan, dan copy
English.

## Bukti kontrak

Dibaca dari `0037-Backend-Financial` (tanpa perubahan):

- `GET /v1/transactions` hanya menerima `month`, `bankId`, `categoryId`, `direction`, `source`,
  `q`, `limit`, `cursor` (`internal/httpapi/openapi.json:300-310`). Tidak ada `day`, `from`, atau
  `to`.
- Cursor terikat pada query scope; mengubah predikat menolak cursor lama
  (`internal/httpapi/contract_slice1_test.go:141-178`).
- `POST /v1/category-jobs/drain` memakai `drainOwnerQueue(..., ignoreDue=false)`
  (`internal/httpapi/handlers_category_queue.go:130-169`); hasil `not_due` berarti window 2 jam
  belum jatuh tempo atau drain lain memegang lock, bukan kegagalan.
- Schema 200 `GET /v1/gmail/status` dan `POST /v1/gmail/sync` masih `type: object` tanpa properti
  (`internal/httpapi/openapi.json:448-452`), sehingga nama field klien hanya dibuktikan dari tag JSON
  handler, bukan schema publik.
- Rute kata sandi `POST /v1/accounts` dan `POST /v1/sessions` ditandai *development/UAT only* dan
  mengembalikan 404 saat `AUTH_PASSWORD_ENABLED=false` (`internal/httpapi/openapi.json:49-69`).
- Notice retensi: data diblokir segera dan dihapus dalam 7 hari; cadangan mengikuti window retensi
  yang diumumkan (`internal/httpapi/handlers_data.go:757`).

## Keputusan produk yang masih terbuka

| ID | Keputusan | Rekomendasi | Dampak |
|---|---|---|---|
| PM-27-1 | Filter hari FR-27 hanya bekerja pada halaman yang sudah dimuat; kontrak tidak punya `day`/`from`/`to` | Tambahkan `day=YYYY-MM-DD` (inklusif) ke kontrak dan cursor scope. Jika tidak, beri label eksplisit bahwa filter hari berlaku pada halaman termuat dan jangan klaim cakupan sebulan | Backend + klien; drill-down hari di luar page 1 saat ini bisa menampilkan daftar kosong dengan “Muat lagi” |
| PM-DR-3 | Tombol “Coba kategorisasi lagi” memanggil drain normal; `not_due` hanya memeriksa status | Ubah label menjadi “Periksa status” sampai ada endpoint paksa ber-rate-limit; jangan menambah `ignoreDue` tanpa keputusan biaya | Copy + tes, atau kontrak baru |
| Rute kata sandi | Rute legacy masih ada di OpenAPI publik meski production menonaktifkannya | Tandai `deprecated: true` dan/atau pindahkan ke schema dev-only; pertahankan untuk UAT | Dokumen kontrak; tidak mengubah perilaku |
| Retensi cadangan | Klien hanya menampilkan SLA aktif 7 hari; notice API menyebut cadangan mengikuti window tersendiri | Pemilik mengonfirmasi window cadangan (≤30 hari sesuai dokumen lama) sebelum klaim penghapusan lengkap | Copy produk + NFR-15 |
| Hero Analisis | Label “Pengeluaran bulan ini” memakai gross outflow (semua debit), sedangkan Ringkasan memakai “Uang keluar” | Samakan istilah dengan “Uang keluar” atau jelaskan definisinya; jangan ubah angka tanpa keputusan | Copy + tes yang saat ini mematok label lama |
| Gmail hosted belum tertaut | Build hosted dengan akun belum tertaut masih menampilkan jalur legacy “Sinkronkan sekarang”, yang akan gagal karena pipeline perangkat dibatalkan | Saat `hostedGmail` aktif dan status server belum tertaut, tampilkan “Hubungkan Gmail” dan sembunyikan aksi sync legacy; perlu state `connected/loaded` yang eksplisit | Perubahan sheet + status; residual gap pill sudah diperbaiki untuk error legacy |

## Checklist UAT QA (Xiaomi `21061119AG`, wireless debugging)

Prasyarat: build dari commit yang diuji, backend UAT dan profil Azure yang sama dengan build
verifikasi, akun Google uji yang sudah tertaut Gmail di server. Jangan merekam layar bernominal
nyata; gunakan data sintetis. Temukan serial ADB dengan `adb devices`/`adb mdns services`, jangan
hardcode.

| # | Langkah | Hasil yang diharapkan | Bukti kontrak/perilaku |
|---|---|---|---|
| 1 | Cold start saat logged out, masuk dengan akun uji, langsung buka sheet “Status pembaruan” tanpa menunggu | Seksi server Gmail langsung tampil (bukan jalur legacy); tidak ada request tulis selain aksi eksplisit | `GET /v1/gmail/status` read-only; commit `126c6a5` |
| 2 | Pada build hosted dengan riwayat error cursor legacy, lihat pill top bar sebelum membuka sheet | Pill tidak menampilkan “Perlu perhatian” hanya karena error transaksi legacy; jika ada kegagalan kategori nyata, pill tetap memberi peringatan | commit `bbe8fe9`; sheet sudah menyaring scope transaksi |
| 3 | Buka sheet saat ada backlog kategori yang gagal | Baris kategori dan tombol retry tetap tampil; baris transaksi legacy tidak muncul | `UpdateStatusSheet` + tes `UpdateStatusServerSyncTest` |
| 4 | Muat daftar transaksi, aktifkan mode pesawat/putuskan backend, pilih chip kategori | Pesan error jaringan dengan aksi retry, bukan “tidak ditemukan”; daftar tidak mengirim query dengan id tebakan | commit `96d9174`; `GET /v1/categories` gagal |
| 5 | Pulihkan jaringan, tekan retry | Daftar termuat dengan filter kategori yang benar; chip tetap aktif | `CategoryResolution.Ready` |
| 6 | Ketik kata pencarian saat daftar sudah berisi baris | Bar tipis “Memperbarui hasil…” tampil, baris lama tetap terlihat, lalu hasil baru menggantikan dan bar hilang | commit `f33a6f1`; `isRefreshing` |
| 7 | Ganti bahasa perangkat ke English, cari kata tanpa hasil | Judul “No matching transactions”, bukan “No matching email found” | commit `88b26ee` |
| 8 | Regresi cepat: pindah bulan, buka detail, kembali, buka Analisis | Tidak ada crash/ANR; daftar dan Analisis memuat scope bulan/bank yang sama | Gate 801 tes + `assembleDebug` |

## Batas dan kepatuhan

- Tidak ada perubahan backend, kontrak, widget, navigasi, `MainActivity`, atau auth.
- Tidak ada merge ke `main`, deployment, atau penggunaan perangkat pada tugas ini.
- Tidak ada secret, email pemilik, nominal transaksi, atau token perangkat di kode, log, commit,
  maupun dokumen ini.
- Perubahan dokumen ini dan indeks sprint dicatat sebagai laporan kerja; penerimaan gate tetap
  menunggu QA dan keputusan pemilik.
