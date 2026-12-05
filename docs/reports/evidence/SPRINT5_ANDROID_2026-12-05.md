# Sprint 5 Android — status paket A–G

**Tanggal:** 5–6 Desember 2026 WIB · **Branch:** `feat/sprint-5-android` · **Worktree:**
`fm-sprint5-se/pam-app` · **Basis integrasi:** `5d2b5ee` · **Tip kode terverifikasi:**
`3a4bf82` (`origin/feat/sprint-5-android`; dokumen ini di-commit setelah gate kode)

Dokumen ini mencatat implementasi dan UAT Sprint 5 pada branch kerja. Sumber kebutuhan tetap SRS
Lock, desain Stitch final, dan kontrak Go aktif; angka PASS di bawah hanya berlaku untuk SHA,
varian, dan lingkungan yang disebut. Tidak ada email, nominal transaksi, atau kredensial di
dokumen ini; bukti layar disimpan privat di luar workspace.

## Commit yang diuji

| Tahap | Commit | Isi |
|---|---|---|
| Integrasi fitur | `5d2b5ee` | Baseline integrasi: auth Google-only dengan rute ditentukan identitas server, FR-27 sumber server + pagination, hero Analisis gross outflow + cakupan, retry kategori terpisah, widget 2×2/4×2, R-08. |
| Lane defect | `88b26ee` → `0763735` | Lima defect: pill status memakai proyeksi hosted Gmail, proyeksi server dimuat saat sesi baru tersedia, kegagalan daftar kategori dipisah dari filter kosong, bar refresh filter, judul English tanpa email. |
| Widget dingin | `4532e89`, `d85550e`, `b4cc258`, `d0884a7`, `a00765c` | Scope widget dibawa di data URI, target bertahan melalui gate, retry `applyInitialScope`, publish hanya setelah drag pengguna, URI unik per instance. |
| Widget hangat | `b17a013` | Tap hangat memaksa entry baru sehingga bank widget diterapkan ulang setelah pemilik swipe ke bank lain. |
| Regenerasi Analisis | `3a4bf82` | “Buat ulang analisis” memakai nonce idempotency agar backend tidak memutar ulang laporan lama; retry biasa tetap idempoten. |

## Matriks gate

| Gate | Status | Bukti / catatan |
|---|---|---|
| `:app:assembleDebug` | **PASS** | Varian `debug`, JDK Android Studio (Java 21), tree `3a4bf82`. |
| `:app:testDebugUnitTest` | **PASS** | `817` tes, 0 gagal, 0 error, 0 skipped. |
| `:app:lintDebug` | **PASS** | `0 errors, 307 warnings, 1 hint` (`--rerun-tasks`). |
| APK debug | **PASS** | 51.480.951 B, SHA-256 `2f0496130a69e08751b94139b6d9f1223ffa40cfd19234b59c7934d1b7af6af1`. |
| APK terpasang | **PASS** | Checksum hasil `adb pull` sama dengan APK gate; paket `com.pam.recap.debug`, versi `1.0.0-debug`. |
| UAT UI Xiaomi `21061119AG` | **PASS** | Auth, Ringkasan, Transaksi/FR-27, Analisis, Kategori/Gmail, widget 2×2 & 4×2 dingin/hangat. |
| FCM perangkat | **PASS** (APK `98b814a3`) | Foreground, background, proses mati, tap → Transaksi (FR-106), opt-out 4→4 record. |
| FCM backend `DELTA` → `SENT` | **BLOCKED** | Host UAT tidak dapat diakses dari sini (SSH publickey ditolak); `FCM_ENABLED` default mati. Tindakan pemilik. |
| Onboarding akun Google baru | **NOT RUN** | Picker hanya menawarkan akun pemilik yang sudah terdaftar; tidak ada identitas Google baru. |
| Hapus akun sampai `COMPLETED` | **BLOCKED** | Guard dan kuitansi sudah diuji; tidak ada akun uji baru dan akun pemilik tidak dihapus. |
| Merge `main` / deploy | **NOT AUTHORIZED** | Menunggu instruksi pemilik. |

## Hasil UAT perangkat

Perangkat: Xiaomi `21061119AG`, Android 13/API 33, layar 1080×2400, USB (wireless tidak
terjangkau; pemilik menyetujui USB pada 5 Des 2026). Screenshot dan rekaman disimpan privat di luar
workspace karena memuat data pemilik.

### A. Autentikasi dan onboarding — PASS (akun terdaftar)

- **Keluar.** Dari Pengaturan → `Keluar`, sesi berakhir dan layar Daftar/Masuk tampil tanpa bottom
  navigation.
- **Tanpa kata sandi.** Layar hanya memuat tab Daftar/Masuk, satu tombol “Lanjutkan dengan Google”,
  dan tidak ada kolom email/kata sandi.
- **Daftar/Masuk + akun terdaftar.** Kedua tab memakai alur Google yang sama dan berakhir di
  **Ringkasan**; identitas server, bukan tab, yang menentukan rute.
- **Pemulihan sesi.** Force-stop/relaunch mempertahankan sesi. Setelah update APK sesi sempat hilang;
  masuk ulang lewat Google SSO akun terdaftar berhasil dan `wrapped_backend_session_v1` kembali.
- **Toggle notifikasi.** Tetap `enabled=true` setelah masuk ulang.
- **Akun baru → onboarding.** **NOT RUN** — butuh identitas Google baru.

### B. Ringkasan — PASS

- Ringkasan menampilkan bulan WIB, kartu bank, kategori utama, dan transaksi terbaru.
- Kartu bank dapat digeser; bank aktif tersimpan dan dipulihkan setelah masuk ulang.
- Angka kartu tidak dicatat di dokumen publik.

### C. Transaksi dan FR-27 — PASS

- Header hari tampil berurutan: `Jumat, 4 Des`, `Kamis, 3 Des`, `Rabu, 2 Des`, `Selasa, 1 Des`,
  `Senin, 30 Nov`, dan `Selasa, 3 Nov`.
- Sumber tiap baris tampil sebagai `Email Livin`; chip bank dan sumber dapat difilter.
- “Muat lebih banyak” menambah halaman 50 → 100 pada November 2026 dan footer berubah menjadi
  “100 transaksi dimuat; masih ada halaman berikutnya.”
- Tidak ada duplikat setelah pagination (`distinctBy { it.id }`).
- Gap yang tersisa: filter hari masih lokal; pencarian dibatasi 2.000 baris per halaman; provenance
  detail belum didefinisikan ulang. Keputusan PM diminta di
  [`FR27_CONTRACT_GAP_2026-12-05.md`](FR27_CONTRACT_GAP_2026-12-05.md).

### D. Analisis — PASS

- Analisis tersimpan Desember 2026 Bank Mandiri tampil dengan peringatan `Kedaluwarsa`, insight
  utama, dan kategori utama.
- Gate regenerasi adalah consent `AI_PROCESSING` (toggle **Analisis AI**), bukan tautan Gmail.
  Setelah consent diaktifkan, “Buat ulang analisis” menjalankan provider lagi: badge `Kedaluwarsa`
  hilang dan teks insight berubah menjadi analisis baru.
- “Buat analisis” pertama untuk November 2026 juga berhasil (analisis server baru tampil).
- Gmail sudah tertaut dan tersinkron (`a***@gmail.com`, sinkron terakhir 5 Des 2026 23:54); izin
  Gmail dan izin AI tetap terpisah.

### E. Kategori dan Gmail — PASS

- Layar Kategori menampilkan **11 kategori** dengan ikon, tipe `Pengeluaran`/`Pemasukan`, badge
  `Bawaan`, kolom pencarian, dan tombol tambah.
- Layar Akun menampilkan Google tertaut; layar Gmail menampilkan status `Terhubung`, waktu sinkron
  terakhir, dan penjelasan retensi/izin.

### F. Widget dan notifikasi — PASS (widget)

- **4×2 (id 4).** Dingin: tap membuka **Bank Jago/Desember 2026** dan bertahan 100 s. Hangat:
  aplikasi digeser ke Mandiri, tap widget kembali ke Jago.
- **2×2 (id 5).** Dingin: tap membuka **Bank Mandiri/Desember 2026** dan bertahan 100 s. Hangat:
  aplikasi digeser ke Jago, tap widget kembali ke Mandiri.
- Setiap instance memakai URI unik (`pam://widget/<appWidgetId>/overview?bank=…&month=…`), sehingga
  PendingIntent tidak saling menimpa.
- Setelah keluar lalu masuk kembali, widget sempat menampilkan status masuk; membuka Ringkasan
  memulihkan snapshot kedua widget (2×2 Mandiri, 4×2 Jago). Tidak ada crash.
- **Notifikasi.** Kanal “Transaksi baru” dan tap aman ke Transaksi ditutup unit test; rantai FCM
  perangkat diuji pada APK `98b814a3` (lihat H).

### G. Privasi dan hapus akun — BLOCKED

- Layar Hapus data menjelaskan cakupan, meminta ketik `HAPUS`, dan tombol `Verifikasi & Hapus` tetap
  disabled sampai input benar.
- Uji akun baru sampai status `COMPLETED` **BLOCKED** — tidak ada identitas Google uji baru; akun
  pemilik tidak dihapus.

### H. FCM — perangkat PASS, backend BLOCKED

- Pada APK `98b814a3`: notifikasi tampil di foreground, background, dan saat proses mati; tap
  membuka tab Transaksi (FR-106); opt-out menghentikan penerimaan tanpa menghapus 4 record.
- `DELTA` dari backend belum terbukti: host UAT tidak dapat diakses dari lingkungan ini dan
  `FCM_ENABLED` default mati. Pemilik perlu mengaktifkan `FCM_ENABLED=true`,
  `FCM_PROJECT_ID=pam-recap`, serta kredensial/token file di server, lalu memverifikasi
  `DELTA` → `SENT` → notifikasi.
- Perubahan sejak `98b814a3` hanya jalur regenerasi Analisis; kode FCM tidak berubah.

## Temuan UAT dan perbaikan

| # | Temuan | Perbaikan | Status |
|---|---|---|---|
| 1 | Atribut Gmail numerik membuat seluruh halaman gagal dibaca. | `586f87f` menerima angka dan nested. | **PASS** |
| 2 | Widget berlabel Mandiri memakai agregat semua bank. | `ff95c70` snapshot per bank, resolusi ID bank, migrasi snapshot. | **PASS** |
| 3 | Copy akun menyebut kata sandi PAM. | Dihapus; UI Google-only. | **PASS** |
| 4 | Status reauth Gmail menampilkan “Akses email dicabut” saat transisi. | `e0eea64` menyembunyikan error pipeline perangkat yang basi saat proyeksi server aktif. | **PASS (kode/tes)** |
| 5 | Drain kategori menyimpan “Pembaruan terakhir gagal” tanpa aksi. | `7c27742` mempertahankan rule, copy per scope, dan tombol retry kategori. | **PASS (kode/tes)** |
| 6 | Hero Analisis memakai pengeluaran terkategori. | `7c27742` memakai gross outflow + chip cakupan. | **PASS (kode/tes)** |
| 7 | Widget 4×2 belum terbukti di MIUI. | `e76cd80` provider 4×2 terpisah; UAT menampilkan 4 kolom dan tap Jago. | **PASS** |
| 8 | Cold widget tap kehilangan bank. | `4532e89`, `d85550e`, `b4cc258`, `d0884a7`, `a00765c`; UAT dingin 2×2/4×2 bertahan 100 s. | **PASS** |
| 9 | Warm widget tap dilewati setelah pemilik swipe ke bank lain. | `b17a013` memaksa entry baru dan menjalankan ulang `applyInitialScope`; UAT hangat 2×2/4×2 kembali ke bank widget. | **PASS** |
| 10 | “Buat ulang analisis” mengembalikan laporan lama (replay idempotency) dan badge `Kedaluwarsa` tetap. | `3a4bf82` menambahkan nonce pada key untuk regenerate eksplisit; UAT badge hilang dan insight berubah. | **PASS** |
| 11 | Sesi backend hilang setelah update APK. | Masuk ulang Google SSO memulihkan sesi dan preferensi notifikasi. | **PASS (pemulihan)** |
| 12 | FCM backend belum mengirim `DELTA`. | Belum diperbaiki; menunggu konfigurasi server. | **BLOCKED** |

## ID sesi sub-agent

| Lane | ID sesi | Hasil |
|---|---|---|
| Auth/onboarding | `ses_dbba27434ffeXZUQaDKj3hNt1Y` | **completed**; commit `89507ca`; 113 tes terarah + 384 regresi lulus. |
| FR-27/kategori/Analisis | `ses_dbba27434ffdIA6NiQdpVfa68e` | **error free limit**; pekerjaan diambil alih manual; hasil `7c27742`. |
| Widget/FCM/privasi | `ses_dbba27430ffefsZr5gq70hwTXK` | **error free limit**; pekerjaan diambil alih manual; hasil `e76cd80`. |
| Firebase/FCM | — | Konfigurasi privat diambil alih manual setelah sub-agent kena free tier; kredensial tidak masuk Git. |
| QA Xiaomi independen | — | **tidak di-spawn**; perangkat hanya tersedia via USB dan UAT dijalankan langsung. |

## Keputusan atau akses pemilik yang masih diperlukan

1. **FCM backend.** Aktifkan `FCM_ENABLED=true`, `FCM_PROJECT_ID=pam-recap`, dan kredensial/token
   file di server; verifikasi `DELTA` → `SENT` → notifikasi pada APK final.
2. **Akun Google baru.** Sediakan identitas uji baru untuk onboarding bank pertama dan R-08 sampai
   status `COMPLETED`. Jangan gunakan akun pemilik untuk penghapusan.
3. **FR-27 filter hari.** Pilih `day=YYYY-MM-DD` (rekomendasi) atau `from`/`to` dengan batas 31 hari;
   tentukan apakah batas pindai pencarian 2.000 baris diterima dan bagaimana provenance detail
   didefinisikan tanpa melanggar NFR-18.
4. **Rute kata sandi.** Backend produksi mengembalikan 404 untuk `POST /v1/accounts` dan
   `POST /v1/sessions`, tetapi OpenAPI masih memuatnya. Putuskan pensiun dari kontrak atau nyatakan
   khusus profil development.
5. **Retry kategori.** Putuskan apakah tombol retry boleh memaksa window (`ignoreDue`) atau labelnya
   menjadi “Periksa status”.
6. **Retensi dan cadangan.** Konfirmasi masa simpan cadangan setelah penghapusan; aplikasi hanya
   menampilkan SLA data aktif tujuh hari.
7. **Merge dan deploy.** Beri otorisasi terpisah setelah gate perangkat dan FCM backend selesai.

## Batas

- Gate build, tes, lint, dan APK diukur pada `3a4bf82`; APK terpasang dan diverifikasi checksum.
- UAT perangkat final mencakup auth, Ringkasan, Transaksi/FR-27, Analisis, Kategori/Gmail, dan widget
  2×2/4×2 dingin/hangat. FCM perangkat diuji pada `98b814a3`; perubahan berikutnya hanya jalur
  regenerasi Analisis.
- Emulator hanya dipakai untuk probe terisolasi; bukti acceptance berasal dari Xiaomi.
- Merge ke `main` dan deployment belum diotorisasi.
