# Sprint 5 Android — status paket A–C

**Tanggal:** 5 Desember 2026 WIB · **Branch:** `feat/sprint-5-android` (basis `4d7b4f2`) ·
**Worktree:** `fm-sprint5-se/pam-app`

Dokumen ini mencatat hasil implementasi Sprint 5 pada branch kerja. Sumber kebutuhan tetap SRS Lock,
desain Stitch final, dan kontrak Go aktif; angka PASS di bawah hanya berlaku untuk SHA, varian, dan
lingkungan yang disebut.

## Commit yang diuji

| Paket | Commit | Isi |
|---|---|---|
| A | `c4bf6f9` | Splash dan pemeriksaan `/v1/me`, Daftar/Masuk satu tombol Google, onboarding bank wajib + Gmail opsional, Ringkasan Stitch. |
| B tahap 1 | `1a3effa` | Detail Transaksi R-06 dan hero “Insight utama” Analisis. |
| C tahap 1 | `ba78686` | R-08: konfirmasi HAPUS, reauth Google, kuitansi privat, Status Penghapusan publik. |
| C tahap 2 | `SETELAH_PUSH` | Pengaturan tanpa Riwayat Persetujuan, widget 2×2/4×2 R-07, pembersihan kode pensiun. |

## Matriks gate

| Gate | Status | Bukti / catatan |
|---|---|---|
| `:app:assembleDebug` | **PASS** | Varian `debug`, JDK Android Studio (Java 21), commit `SETELAH_PUSH`. |
| `:app:testDebugUnitTest` | **PASS** | `714` tes, 0 gagal, 0 error. |
| `:app:lintDebug` | **PASS** | `0 errors, 304 warnings, 1 hint`. Dua error baru yang sempat muncul (`MissingPermission` pada `postPushDelta`, 22 `MissingTranslation` untuk `strings_sprint5.xml`) sudah diperbaiki dengan `@SuppressLint` beralasan dan `values-en/strings_sprint5.xml`. |
| APK debug | **PASS** | `app-debug.apk` 51.481.390 B, SHA-256 `3f6ed83ab8a024288ef91810f0746a4b0c04556ac745fdb576f73e5309a31be4`. |
| UAT UI Xiaomi `21061119AG` | **NOT RUN** | `adb devices` hanya menemukan `emulator-5554`; `adb mdns services` kosong. Wireless debugging belum tersedia. |
| FCM delivery/tampil | **NOT RUN** | Worktree tidak membawa `PAM_FIREBASE_*`; build tanpa konfigurasi Firebase. |
| Integrasi API UAT | **NOT RUN** | Tidak ada host/profile UAT pada sesi ini; unit test memakai fake dan kontrak. |

## Cakupan yang selesai

- **Paket A.** Splash memvalidasi sesi lewat `GET /v1/me`; 401/403/404 mengakhiri sesi, kegagalan
  transport mempertahankan sesi cache. `Welcome` menjadi layar Daftar/Masuk dengan satu tombol
  “Lanjutkan dengan Google”. Onboarding dua langkah: bank wajib, lalu Gmail `CONNECT`/`SKIP` yang
  ikut dikirim ke `/v1/onboarding/complete`. Gate consent blocking dihapus.
- **Paket B.** Detail Transaksi mengikuti R-06: kartu Asal data, Jejak Audit, kolom Tambahan, banner
  Mode server, dan sakelar transfer tidak tampil; atribut tersimpan tetap dikirim ulang saat save.
  Hero Analisis memakai nominal 32/700 dan label “Pengeluaran bulan ini”.
- **Paket C.** Pengaturan tidak lagi menautkan Riwayat Persetujuan (R-05); rute dan layarnya
  dipensiunkan. R-08 menambahkan konfirmasi literal `HAPUS`, reauth Google dengan nonce + ID token,
  kuitansi Keystore, dan layar Status Penghapusan publik yang tetap terbaca setelah sesi dicabut.
  Widget 2×2 menampilkan nama bank dan arus kas bersih bertanda; 4×2 menampilkan bulan WIB,
  pengeluaran bruto, pemasukan bruto, arus kas bersih, dan perbandingan bulan sebelumnya bila
  sebanding.

## Keputusan atau akses pemilik yang masih diperlukan

1. Hubungkan Xiaomi `21061119AG` melalui wireless debugging agar UAT UI dapat dijalankan.
2. Sediakan `PAM_FIREBASE_*` privat (application ID, project ID, API key, sender ID) untuk build UAT
   FCM; jangan commit nilainya.
3. Konfirmasi masa simpan cadangan setelah penghapusan; aplikasi hanya menampilkan SLA data aktif
   tujuh hari dan tidak menebak angka cadangan.
4. Konfirmasi apakah rute kata sandi legacy dihapus dari OpenAPI/klien; UI hanya memakai fallback
   kata sandi saat SSO tidak tersedia.
5. Konfirmasi filter tanggal FR-27 (`from`/`to`) dan cakupan 31 hari pada kontrak.
6. Konfirmasi apakah widget 4×2 memerlukan provider terpisah atau cukup responsif seperti sekarang.
7. Konfirmasi rute akun Google baru yang memilih tab Masuk: onboarding atau ditolak.

## Batas

- UAT perangkat, FCM, dan integrasi API UAT belum dijalankan; jangan membaca dokumen ini sebagai
  penerimaan Sprint 5.
- Emulator hanya dipakai untuk probe terisolasi bila ada; bukti acceptance harus berasal dari Xiaomi.
- Merge ke `main` dan deployment belum diotorisasi.
