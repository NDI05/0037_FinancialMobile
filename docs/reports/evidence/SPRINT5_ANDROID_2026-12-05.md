# Sprint 5 Android — status paket A–C

**Tanggal:** 5 Desember 2026 WIB · **Branch:** `feat/sprint-5-android` (basis `4d7b4f2`) ·
**Worktree:** `fm-sprint5-se/pam-app`

Dokumen ini mencatat hasil implementasi dan UAT Sprint 5 pada branch kerja. Sumber kebutuhan tetap
SRS Lock, desain Stitch final, dan kontrak Go aktif; angka PASS di bawah hanya berlaku untuk SHA,
varian, dan lingkungan yang disebut.

## Commit yang diuji

| Paket | Commit | Isi |
|---|---|---|
| A | `c4bf6f9` | Splash dan pemeriksaan `/v1/me`, Daftar/Masuk satu tombol Google, onboarding bank wajib + Gmail opsional, Ringkasan Stitch. |
| B tahap 1 | `1a3effa` | Detail Transaksi R-06 dan hero “Insight utama” Analisis. |
| C tahap 1 | `ba78686` | R-08: konfirmasi HAPUS, reauth Google, kuitansi privat, Status Penghapusan publik. |
| C tahap 2 | `181cf07` | Pengaturan tanpa Riwayat Persetujuan, widget 2×2/4×2 R-07, pembersihan kode pensiun. |
| UAT fix 1 | `586f87f` | Atribut audit Gmail numerik (`principalMinor`, `feeMinor`, `totalMinor`) diterima sebagai teks. |
| UAT fix 2 | `ff95c70` | Snapshot widget per bank + resolusi `bankId`, status reauth Gmail, copy akun Google-only. |

## Matriks gate

| Gate | Status | Bukti / catatan |
|---|---|---|
| `:app:assembleDebug` | **PASS** | Varian `debug`, JDK Android Studio (Java 21), tree `ff95c70`. |
| `:app:testDebugUnitTest` | **PASS** | `717` tes, 0 gagal, 0 error, 0 skipped. |
| `:app:lintDebug` | **PASS** | `0 errors, 305 warnings, 1 hint`; warning baru hanya `UseKtx` pada store widget. |
| APK debug | **PASS** | `app-debug.apk` 51.482.318 B, SHA-256 `d27631d5aaf174d24abb09776e1f5bfa2ed560a480e464e8499995b1c71a0651`. |
| UAT UI Xiaomi `21061119AG` | **PASS (sebagian)** | Android 13/API 33, wireless debugging; APK di atas dipasang ulang. Rincian di bawah. |
| FCM delivery/tampil | **NOT RUN** | Worktree tidak membawa `PAM_FIREBASE_*`; build tanpa konfigurasi Firebase. |
| Onboarding bank/Gmail end-to-end | **NOT RUN** | Butuh identitas Google baru; perangkat hanya memiliki akun pemilik. |
| Integrasi API UAT | **PARTIAL** | Backend `https://pam-70-153-86-163.sslip.io` hidup; transaksi, ringkasan per bank, bank, kategori, dan status Gmail terbaca. Drain kategori dan sinkron Gmail terakhir gagal di server. |

## Hasil UAT perangkat

Perangkat: Xiaomi `21061119AG`, Android 13/API 33, layar 1080×2400, wireless debugging. Bukti
screenshot dan rekaman layar disimpan privat di luar workspace karena memuat data pemilik.

- **Splash.** Cold start menampilkan splash penuh tanpa bottom navigation; rekaman layar
  membuktikan frame pertama penuh, sedangkan tangkapan ber-bottom-bar hanyalah transisi. Sesi cache
  divalidasi lewat `GET /v1/me` dan langsung membuka Ringkasan.
- **Daftar/Masuk.** Layar hanya memuat tab Daftar/Masuk dan satu tombol “Lanjutkan dengan Google”,
  tanpa kolom kata sandi dan tanpa bottom navigation.
- **Keluar → masuk ulang.** Tombol Keluar mengakhiri sesi dan membuka layar Daftar/Masuk. Tombol
  Google membuka Credential Manager, dan “Continue as …” memulihkan sesi lalu kembali ke Ringkasan.
- **Ringkasan.** Kartu bank (Mandiri, Jago, BRI), kategori utama, dan tepat tiga transaksi terbaru
  tampil; kartu bank dapat digeser dan angkanya sesuai ringkasan per bank.
- **Transaksi.** Daftar bulan berjalan memuat seluruh baris setelah fix atribut Gmail; sebelumnya
  satu baris impor menggagalkan seluruh bulan dengan “Data tidak dapat dibaca”.
- **Detail R-06.** Tidak ada kartu Asal data, Jejak Audit, kolom Tambahan, banner Mode server, atau
  sakelar transfer; atribut tersimpan tetap dikirim ulang saat save.
- **Analisis.** Hero “Insight utama”, pengeluaran per kategori, temuan ringkas, dan tombol analisis
  ulang tampil. Hero memakai pengeluaran terkategori, sedangkan badan temuan menyebut gross outflow;
  selisih ini berasal dari 9 dari 11 transaksi yang belum terkategori karena drain kategori server
  gagal, bukan dari perubahan kontrak. Nominal tidak dicatat di dokumen publik.
- **Pengaturan.** Akun, notifikasi + dua toggle AI, Kelola bank, Kategori, Widget, Hapus semua data,
  dan Keluar. Riwayat Persetujuan tidak ada di navigasi.
- **Akun/Gmail.** Email server tampil, status Gmail “Terhubung” dengan email ter-mask, sinkron
  terakhir, izin/retensi, Ganti akun, dan Putuskan. Setelah sesi berganti, status sempat
  melaporkan “Akses email dicabut”; sinkron berikutnya berhasil dan status kembali normal.
- **Kelola bank.** Tiga bank aktif dengan aksi Arsipkan dan Tambah bank.
- **Kategori.** Daftar 11 kategori bawaan, pencarian, tambah kategori uji (menjadi 12), lalu hapus
  kembali (11). Jalur tulis kategori terbukti; item “Pembaruan terakhir gagal” pada status berasal
  dari drain server, bukan dari CRUD klien.
- **Notifikasi.** Toggle transaksi aktif; “Buka pengaturan sistem” membuka halaman notifikasi
  Finance Mobile dengan kanal “Transaksi baru”.
- **Hapus data (R-08).** Layar menjelaskan cakupan, meminta ketik `HAPUS`, dan tombol
  `Verifikasi & Hapus` tetap disabled sampai input benar. Penghapusan tidak dikonfirmasi karena
  data pemilik.
- **Widget R-07 2×2.** Tiga instance terpasang lewat launcher MIUI. Setelah fix per bank, ketiganya
  menampilkan `Mandiri` dengan net bertanda yang sama persis dengan kartu Ringkasan Mandiri. Widget
  4×2 belum dapat
  diubah ukurannya di MIUI 13 karena launcher tidak menyediakan handle resize; bukti 4×2 masih
  berasal dari kode dan tes.

## Temuan UAT dan perbaikan

1. **Atribut Gmail numerik** — importer menulis angka pada `principalMinor`/`feeMinor`/`totalMinor`;
   mapper Android menolak non-string sehingga seluruh halaman gagal. Diperbaiki di `586f87f`,
   dengan tes baru untuk atribut numerik dan nested.
2. **Cakupan widget** — widget berlabel Mandiri memakai agregat semua bank (20 transaksi) sehingga
   net-nya tidak cocok dengan kartu Ringkasan Mandiri (11 transaksi). Diperbaiki di `ff95c70`: snapshot per
   bank, resolusi ID bank pemilik, migrasi snapshot lama, dan konfigurasi tiga bank.
3. **Copy akun** — “Kata sandi PAM tetap berlaku” bertentangan dengan akses Google-only. Dihapus.
4. **Status reauth Gmail** — layar Gmail kini menampilkan chip gagal, pesan “Akses email dicabut”,
   dan tombol “Tautkan ulang Gmail” saat `needs_reauth`; status transien saat pergantian sesi tidak
   lagi tampil sebagai “Terhubung” tanpa peringatan.
5. **Drain kategori** — status menyimpan “Pembaruan terakhir gagal” sampai run berikutnya dan belum
   memiliki aksi coba lagi. Perlu keputusan apakah status sheet menambah retry kategori.
6. **Hero Analisis** — label “Pengeluaran bulan ini” memakai pengeluaran terkategori; saat cakupan
   belum penuh angkanya lebih kecil dari gross outflow. Perlu keputusan copy atau data.
7. **Widget 4×2** — belum ada bukti visual di MIUI; perlu widget picker atau provider terpisah bila
   launcher tidak mengizinkan resize.

## Cakupan yang selesai

- **Paket A.** Splash memvalidasi sesi lewat `GET /v1/me`; 401/403/404 mengakhiri sesi, kegagalan
  transport mempertahankan sesi cache. `Welcome` menjadi layar Daftar/Masuk dengan satu tombol
  “Lanjutkan dengan Google”. Onboarding dua langkah: bank wajib, lalu Gmail `CONNECT`/`SKIP` yang
  ikut dikirim ke `/v1/onboarding/complete`. Gate consent blocking dihapus.
- **Paket B.** Detail Transaksi mengikuti R-06; atribut tersimpan tetap dikirim ulang saat save.
  Hero Analisis memakai nominal 32/700 dan label “Pengeluaran bulan ini”, dengan temuan cakupan
  di atas.
- **Paket C.** Pengaturan tidak lagi menautkan Riwayat Persetujuan (R-05); rute dan layarnya
  dipensiunkan. R-08 menambahkan konfirmasi literal `HAPUS`, reauth Google dengan nonce + ID token,
  kuitansi Keystore, dan layar Status Penghapusan publik yang tetap terbaca setelah sesi dicabut.
  Widget 2×2 menampilkan nama bank dan arus kas bersih bertanda per bank; 4×2 menampilkan bulan WIB,
  pengeluaran bruto, pemasukan bruto, arus kas bersih, dan perbandingan bulan sebelumnya bila
  sebanding.

## Keputusan atau akses pemilik yang masih diperlukan

1. Sediakan `PAM_FIREBASE_*` privat (application ID, project ID, API key, sender ID) untuk build UAT
   FCM; jangan commit nilainya.
2. Konfirmasi masa simpan cadangan setelah penghapusan; aplikasi hanya menampilkan SLA data aktif
   tujuh hari dan tidak menebak angka cadangan.
3. Konfirmasi apakah rute kata sandi legacy dihapus dari OpenAPI/klien; UI hanya memakai fallback
   kata sandi saat SSO tidak tersedia.
4. Konfirmasi filter tanggal FR-27 (`from`/`to`) dan cakupan 31 hari pada kontrak.
5. Konfirmasi apakah widget 4×2 memerlukan provider terpisah atau cukup responsif seperti sekarang.
6. Konfirmasi rute akun Google baru yang memilih tab Masuk: onboarding atau ditolak.
7. Konfirmasi copy hero Analisis saat cakupan kategori belum penuh (terkategori vs gross outflow)
   dan apakah status sheet perlu tombol coba lagi untuk drain kategori.

## Batas

- Gate build, tes, lint, dan APK diukur pada pohon kode `ff95c70`; commit sesudahnya hanya
  menyentuh dokumen, jadi angka di atas tetap berlaku untuk HEAD `7f2d9a0`.
- UAT perangkat mencakup layar utama, pengaturan, kategori, bank, Gmail, hapus data sampai
  konfirmasi, dan widget 2×2. FCM, onboarding akun baru, dan widget 4×2 belum dijalankan.
- Emulator hanya dipakai untuk probe terisolasi bila ada; bukti acceptance berasal dari Xiaomi.
- Merge ke `main` dan deployment belum diotorisasi.
