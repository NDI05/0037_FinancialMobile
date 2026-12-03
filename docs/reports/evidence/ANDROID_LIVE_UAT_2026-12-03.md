# Android live UAT Finance Mobile v0.3 — Daftar, Login, dua bank, Gmail, FCM

**Tanggal:** 3 Desember 2026
**Baseline kode Android:** `dc8be59` (`main`)
**Baseline kode backend:** `f476e1f` (`feat/finance-mobile-v03`)
**Backend uji:** salinan database UAT terisolasi pada `http://10.0.2.2:18090` dari emulator.

Dokumen ini hanya memuat hasil agregat dan data sintetis. Tidak ada email, token, kredensial, ID transaksi, atau identitas akun yang dicetak.

## 1. Perangkat dan konfigurasi

| Item | Nilai |
|---|---|
| Emulator | `Pixel_10_Pro_XL` |
| Android | 17 (SDK 37) |
| Model | `sdk_gphone64_arm64` |
| Google Play Services | tersedia (`com.google.android.gms`, `com.android.vending`) |
| APK | debug, applicationId `com.pam.recap.debug` |
| Backend build property | `http://10.0.2.2:18090` |
| Google SSO client | terkonfigurasi dari `local.properties` (nilai tidak dicetak) |
| FCM build property | kosong (lihat §4) |
| Izin notifikasi | belum diberikan saat uji |

## 2. Matriks UAT

| Skenario | Hasil | Bukti |
|---|---|---|
| Daftar akun baru (email sintetis) | **PASS** | Landing → Buat akun → Persetujuan → Ringkasan. |
| Login ulang setelah data aplikasi dibersihkan | **PASS** | Akun sintetis dapat masuk kembali; dua bank tetap ada di server. |
| Tambah dua bank | **PASS** | Bank Mandiri dan Bank Rakyat Indonesia tampil di `BANK AKTIF`. |
| Login owner A (akun dengan koneksi Gmail) | **PASS** | Ringkasan menampilkan data hasil impor Gmail. |
| Gmail live di Android | **PASS** | Ringkasan Desember 2026: pengeluaran bruto **Rp1.239.001**, **6 transaksi**, daftar transaksi bersumber “Email Livin”. |
| Dua bank pada owner A | **PASS** | `Kelola bank` menampilkan Mandiri dan BRI. |
| FCM foreground | **NOT RUN** | Firebase app/service account belum tersedia. |
| FCM background | **NOT RUN** | Idem. |
| FCM tap notifikasi | **NOT RUN** | Idem. |

## 3. Alur yang diuji

### 3.1 Daftar dan dua bank (akun sintetis)

1. Install debug APK dan bersihkan data aplikasi.
2. Landing → **Buat akun**.
3. Isi email sintetis, kata sandi, dan nama tampilan.
4. Layar **Persetujuan** muncul; izin Gmail diaktifkan, AI/Azure dibiarkan nonaktif.
5. **Lanjut** → **Lewati** pada prompt tautkan Gmail.
6. Ringkasan menampilkan “Belum ada bank aktif”.
7. **Kelola bank** → **Tambah bank** → cari **Mandiri** → tambah; ulangi untuk **BRI**.
8. Kedua bank tampil di `BANK AKTIF`.

### 3.2 Login ulang

1. Bersihkan data aplikasi.
2. **Masuk** dengan akun sintetis yang sama.
3. Layar Persetujuan muncul lagi (lihat §5); pilih **Lanjut tanpa menghubungkan Gmail**.
4. **Lewati** prompt Gmail.
5. Ringkasan menampilkan bank Mandiri; **Kelola bank** tetap menampilkan Mandiri dan BRI. State bank tersimpan di server, bukan hanya cache lokal.

### 3.3 Owner A dan data Gmail

1. Bersihkan data aplikasi, login dengan akun owner A.
2. Layar Persetujuan → **Lanjut tanpa menghubungkan Gmail**.
3. **Lewati** prompt Gmail (koneksi Gmail sudah aktif di backend).
4. Ringkasan Desember 2026 menampilkan:
   - Bank Mandiri
   - Pengeluaran bruto **Rp1.239.001**
   - **6 transaksi**
   - Arus kas bersih **−Rp1.239.001**
   - Daftar transaksi terbaru dengan label “Email Livin”.
5. `Kelola bank` menampilkan Mandiri dan BRI.

Data ini berasal dari backfill Gmail live pada salinan UAT; 6 baris QRIS Mandiri tersimpan, 5 kandidat ditolak `status_unproven`, dan replay bulan yang sama menghasilkan 0 impor/6 duplikat. Detail backend ada di `LIVE_VALIDATION_V03_2026-12-03.md`.

## 4. FCM — belum dapat dijalankan

Kondisi saat uji:

- Firebase project `pam-recap` ada, tetapi **0 Android app** terdaftar.
- Tidak ada `google-services.json` di repo.
- `BuildConfig` FCM kosong: `PAM_FIREBASE_APPLICATION_ID`, `PAM_FIREBASE_PROJECT_ID`, `PAM_FIREBASE_API_KEY`, `PAM_FIREBASE_SENDER_ID`.
- Backend profil uji memakai `FCM_ENABLED=false`; tidak ada service account FCM.
- Emulator memiliki Play Services, tetapi izin `POST_NOTIFICATIONS` belum diberikan.

Kebutuhan minimum agar gate FCM bisa dijalankan:

1. Daftarkan Android app untuk `com.pam.recap` dan/atau `com.pam.recap.debug` di Firebase project `pam-recap`.
2. Sediakan `google-services.json` **atau** isi empat build property FCM di atas.
3. Sediakan service account FCM di backend dan set `FCM_ENABLED=true`, `FCM_PROJECT_ID=pam-recap`, `FCM_CREDENTIALS_JSON=<service account>`.
4. Berikan izin notifikasi pada device/emulator.
5. Kirim data message ke token perangkat; uji foreground, background, dan tap.

## 5. Observasi

- Layar **Persetujuan** menampilkan semua switch nonaktif setelah data aplikasi dibersihkan dan login ulang, walaupun akun sudah pernah memberi consent di server. Ini tidak menghalangi uji, tetapi perlu dikonfirmasi apakah memang desain (persetujuan lokal per perangkat) atau seharusnya memuat state consent server.
- Setelah callback OAuth Gmail, browser mencoba membuka deep link `pam://gmail/connected` dan menampilkan pesan alamat tidak valid. Callback backend sudah selesai dan koneksi tersimpan; pesan browser tersebut bukan kegagalan koneksi.
- Ringkasan menampilkan satu kartu bank pada satu waktu; kedua bank tetap terlihat di `Kelola bank`.

## 6. Batas otorisasi

- Tidak ada merge, deploy, atau perubahan produksi pada sesi ini.
- UAT memakai backend salinan UAT terisolasi dan akun sintetis; database asli tidak diubah.
- FCM live dan Jago live tetap memerlukan konfigurasi/consent tambahan seperti di atas dan di evidence backend.

## 7. Referensi

- Baseline Android: `dc8be59` (`main`).
- Baseline backend: `f476e1f` (`feat/finance-mobile-v03`).
- Evidence backend live: `.worktrees/fm-integration/docs/reports/evidence/LIVE_VALIDATION_V03_2026-12-03.md`.
- Evidence Android sebelumnya: `ANDROID_CLOSURE_2026-12-03.md`.
