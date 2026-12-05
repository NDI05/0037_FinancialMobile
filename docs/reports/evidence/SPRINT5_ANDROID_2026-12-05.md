# Sprint 5 Android — status paket A–G

**Tanggal:** 5 Desember 2026 WIB · **Branch:** `feat/sprint-5-android` · **Worktree:**
`fm-sprint5-se/pam-app` · **Basis:** `4d7b4f2` · **Gate terakhir:** `c504297`

Dokumen ini mencatat implementasi dan UAT Sprint 5 pada branch kerja. Sumber kebutuhan tetap SRS
Lock, desain Stitch final, dan kontrak Go aktif; angka PASS di bawah hanya berlaku untuk SHA,
varian, dan lingkungan yang disebut. Tidak ada email, nominal transaksi, atau kredensial di
dokumen ini; bukti layar disimpan privat di luar workspace.

## Commit yang diuji

| Paket | Commit | Isi |
|---|---|---|
| A | `c4bf6f9` | Splash dan `/v1/me`, Daftar/Masuk satu tombol Google, onboarding bank wajib + Gmail opsional, Ringkasan Stitch. |
| B tahap 1 | `1a3effa` | Detail Transaksi R-06 dan hero “Insight utama” Analisis. |
| C tahap 1 | `ba78686` | R-08: konfirmasi `HAPUS`, reauth Google, kuitansi privat, Status Penghapusan publik. |
| C tahap 2 | `181cf07` | Pengaturan tanpa Riwayat Persetujuan, widget 2×2/4×2 R-07, pembersihan kode pensiun. |
| UAT fix 1 | `586f87f` | Atribut audit Gmail numerik (`principalMinor`, `feeMinor`, `totalMinor`) diterima. |
| UAT fix 2 | `ff95c70` | Cakupan widget per bank dan status Gmail selaras dengan UAT. |
| Auth lane | `89507ca` → `964db33` | Rute Daftar/Masuk ditentukan identitas server; rute dan form kata sandi pra-sesi dipensiunkan; copy kegagalan Google/onboarding dipisah. |
| FR-27 lane | `59bc153`, `7c27742`, `e0eea64`, `afb4712` → `3a6df5d`, `d3d9eab` | `source` menjadi predikat server; rule drain kategori dipertahankan; copy dan retry kategori terpisah; hero Analisis memakai gross outflow + chip cakupan; dua dokumen evidence FR-27/drain. |
| Widget lane | `e76cd80` → `6f057e8` | Provider 4×2 terpisah untuk MIUI, resolusi bank widget, routing tap, format gross flow, tes notifikasi/privasi. |
| Integrasi | `055e252`, `cd24fe7`, `c504297` | Perbaikan navigasi pasca-merge, suppress Glance `AppWidgetId`, dan target widget bertahan melalui cold launch. |

## Matriks gate

| Gate | Status | Bukti / catatan |
|---|---|---|
| `:app:assembleDebug` | **PASS** | Varian `debug`, JDK Android Studio (Java 21), tree `c504297`. |
| `:app:testDebugUnitTest` | **PASS** | `791` tes, 0 gagal, 0 error, 0 skipped. |
| `:app:lintDebug` | **PASS** | `0 errors, 308 warnings, 1 hint`. |
| APK debug | **PASS** | `app-debug.apk` 51.480.951 B, SHA-256 `4da74611517991b61b398e782ff0a55fdcc92150a3b8ce69d32d1f1ffe93cb31`. |
| UAT UI Xiaomi `21061119AG` | **PARTIAL** | Auth dan widget terbukti; layar tersisa belum dijalankan karena perangkat keluar dari wireless debugging. |
| FCM delivery/tampil | **NOT RUN** | Tidak ada `PAM_FIREBASE_*` atau `google-services.json`; build tanpa konfigurasi Firebase. |
| Onboarding akun Google baru | **NOT RUN** | Picker hanya menawarkan akun pemilik yang sudah terdaftar; tidak ada identitas Google baru. |
| Hapus akun sampai `COMPLETED` | **PARTIAL** | Guard dan kuitansi sudah diuji pada akun pemilik sampai konfirmasi; penghapusan tidak dikonfirmasi. Uji akun baru belum tersedia. |
| Integrasi API UAT | **PARTIAL** | Backend `https://pam-70-153-86-163.sslip.io` hidup; transaksi, ringkasan per bank, bank, kategori, dan status Gmail terbaca. Drain kategori dan sinkron Gmail terakhir gagal di server. |
| QA Xiaomi independen | **NOT RUN** | Belum di-spawn; perangkat offline. |

## Hasil UAT perangkat

Perangkat: Xiaomi `21061119AG`, Android 13/API 33, layar 1080×2400, wireless debugging. Screenshot
dan rekaman disimpan privat di luar workspace karena memuat data pemilik.

### A. Autentikasi dan onboarding — PASS (akun terdaftar)

- **Keluar.** Dari Pengaturan → `Keluar`, sesi berakhir dan layar Daftar/Masuk tampil tanpa bottom
  navigation.
- **Tanpa kata sandi.** Layar hanya memuat tab Daftar/Masuk, satu tombol “Lanjutkan dengan Google”,
  dan tidak ada kolom email/kata sandi.
- **Daftar + akun terdaftar.** Tab Daftar, “Lanjutkan dengan Google”, “Continue as …” → **Ringkasan**
  (bukan onboarding). Ini membuktikan tab tidak menentukan rute; identitas server yang menentukan.
- **Masuk + akun terdaftar.** Tab Masuk, alur yang sama → **Ringkasan**.
- **Picker Google.** Hanya menampilkan akun pemilik yang sudah terdaftar; tidak ada opsi “Use another
  account” pada alur ini.
- **Akun baru → onboarding.** **NOT RUN** — butuh identitas Google baru. Kode dan tes menetapkan
  `registrationRequired`/`sessionScope=onboarding` sebagai penentu, tetapi bukti perangkat belum ada.

### B. Ringkasan — PASS (sebagian)

- Ringkasan menampilkan bulan WIB, kartu bank, kategori utama, dan transaksi terbaru.
- Kartu bank dapat digeser; bank aktif tersimpan dan dipulihkan setelah masuk ulang.
- Angka kartu tidak dicatat di dokumen publik.

### C. Transaksi dan FR-27 — NOT RUN di perangkat

- Daftar Transaksi Desember 2026 termuat dengan chip bulan, bank, dan sumber `Semua`; label sumber
  `Email Livin` dan chip kategori tampil.
- Filter hari, filter sumber, “Muat lagi”, dan truncation pencarian **belum dijalankan** pada APK
  final. Perilaku ini ditutup unit test dan analisis kontrak di
  [`FR27_CONTRACT_GAP_2026-12-05.md`](FR27_CONTRACT_GAP_2026-12-05.md).
- Gap yang tersisa: filter hari masih lokal; pencarian dibatasi 2.000 baris per halaman; provenance
  detail belum didefinisikan ulang. Keputusan PM diminta di dokumen tersebut.

### D. Analisis — NOT RUN di perangkat

- Hero kini memakai **gross outflow** berlabel “Pengeluaran bulan ini” dan chip
  “x dari y transaksi belum terkategori”; bar kategori tetap memakai subset terkategori.
- Implementasi dan tes ada di `7c27742`; layar belum dibuka pada APK `c504297`.

### E. Status dan kategori — NOT RUN di perangkat

- Status kategori menyimpan rule kegagalan (`category_unavailable`, `permission_required`, dan
  seterusnya), copy dibedakan per scope, dan tombol “Coba kategorisasi lagi” tidak menjalankan sync
  Gmail.
- Log perangkat terredaksi: `pam-auto-category: running pending=0 drained=0` dan
  `scheduled hours=2`; tidak ada baris error kategori di buffer saat diperiksa.
- Diagnosis lengkap dan keputusan retry ada di
  [`CATEGORY_DRAIN_DIAGNOSIS_2026-12-05.md`](CATEGORY_DRAIN_DIAGNOSIS_2026-12-05.md).

### F. Widget dan notifikasi — PARTIAL

- **Widget 4×2.** Terpasang di launcher MIUI sebagai entri picker terpisah; tampil 4 kolom,
  `Jago`/`Desember 2026`, “Keluar” tanpa tanda `+`, dan tap membuka **Bank Jago/Desember 2026**.
  Bukti ini diambil pada `cd24fe7` (APK `13b6e57e…`).
- **Cold tap.** Pada `c504297`, tap widget saat aplikasi berhenti membuka Ringkasan dengan
  `Overview(monthId=null, bank=null)` dan bank Mandiri. Perangkat keluar dari wireless debugging
  sebelum diagnosis selesai. Perbaikan `c504297` (target Overview dikonsumsi saat redirect gate)
  belum terbukti di perangkat; status **PARTIAL**, bukan klaim PASS.
- **Notifikasi.** Kanal “Transaksi baru” dan tap aman ke Transaksi ditutup unit test; FCM runtime
  **NOT RUN** karena konfigurasi Firebase tidak tersedia.

### G. Privasi dan hapus akun — PARTIAL

- Layar Hapus data menjelaskan cakupan, meminta ketik `HAPUS`, dan tombol `Verifikasi & Hapus` tetap
  disabled sampai input benar. Penghapusan tidak dikonfirmasi pada akun pemilik.
- Uji akun baru sampai status `COMPLETED` **NOT RUN** — butuh identitas Google baru. Bila status
  `COMPLETED` memerlukan `POST /v1/internal/sweep` atau SLA, hasilnya akan dicatat sebagai PARTIAL
  dengan bukti 202/PENDING/kuitansi.

## Temuan UAT dan perbaikan

| # | Temuan | Perbaikan | Status |
|---|---|---|---|
| 1 | Atribut Gmail numerik membuat seluruh halaman gagal dibaca. | `586f87f` menerima angka dan nested. | **PASS** |
| 2 | Widget berlabel Mandiri memakai agregat semua bank. | `ff95c70` snapshot per bank, resolusi ID bank, migrasi snapshot. | **PASS** |
| 3 | Copy akun menyebut kata sandi PAM. | Dihapus; UI Google-only. | **PASS** |
| 4 | Status reauth Gmail menampilkan “Akses email dicabut” saat transisi. | `e0eea64` menyembunyikan error pipeline perangkat yang basi saat proyeksi server aktif; kategori tetap terlihat. | **PASS (kode/tes)** |
| 5 | Drain kategori menyimpan “Pembaruan terakhir gagal” tanpa aksi. | `7c27742` mempertahankan rule, copy per scope, dan tombol retry kategori. | **PASS (kode/tes)** |
| 6 | Hero Analisis memakai pengeluaran terkategori. | `7c27742` memakai gross outflow + chip cakupan. | **PASS (kode/tes)** |
| 7 | Widget 4×2 belum terbukti di MIUI. | `e76cd80` provider 4×2 terpisah; UAT menampilkan 4 kolom dan tap Jago. | **PASS (warm)** |
| 8 | Cold widget tap kehilangan bank. | `c504297` mengonsumsi target Overview saat redirect gate dan memakai `scrollToPage`. | **PARTIAL — belum terbukti di perangkat** |

## ID sesi sub-agent

| Lane | ID sesi | Hasil |
|---|---|---|
| Auth/onboarding | `ses_dbba27434ffeXZUQaDKj3hNt1Y` | **completed**; commit `89507ca`; 113 tes terarah + 384 regresi lulus. |
| FR-27/kategori/Analisis | `ses_dbba27434ffdIA6NiQdpVfa68e` | **error free limit**; pekerjaan diambil alih manual; hasil `7c27742`. |
| Widget/FCM/privasi | `ses_dbba27430ffefsZr5gq70hwTXK` | **error free limit**; pekerjaan diambil alih manual; hasil `e76cd80`. |
| QA Xiaomi independen | — | **belum di-spawn**; perangkat offline. |

## Keputusan atau akses pemilik yang masih diperlukan

1. **Firebase.** Sediakan `PAM_FIREBASE_*` privat (application ID, project ID, API key, sender ID)
   dan `google-services.json` untuk build UAT; jangan commit nilainya. Tanpa itu FCM tetap NOT RUN.
2. **Akun Google baru.** Sediakan identitas uji yang benar-benar baru untuk membuktikan Daftar →
   onboarding bank pertama → Gmail skip → Ringkasan, lalu hapus akun sampai status `COMPLETED`.
   Jangan gunakan akun pemilik untuk penghapusan.
3. **Rute kata sandi.** Backend produksi mengembalikan 404 untuk `POST /v1/accounts` dan
   `POST /v1/sessions`, tetapi OpenAPI masih memuatnya. Putuskan pensiun dari kontrak atau nyatakan
   khusus profil development.
4. **FR-27 filter hari.** Pilih `day=YYYY-MM-DD` (rekomendasi) atau `from`/`to` dengan batas 31 hari;
   tentukan juga apakah batas pindai pencarian 2.000 baris diterima dan bagaimana provenance detail
   didefinisikan tanpa melanggar NFR-18.
5. **Retensi dan cadangan.** Konfirmasi masa simpan cadangan setelah penghapusan; aplikasi hanya
   menampilkan SLA data aktif tujuh hari.
6. **Retry kategori.** Putuskan apakah tombol retry boleh memaksa window (`ignoreDue`) atau labelnya
   menjadi “Periksa status”; pertimbangkan endpoint status read-only dan perilaku saat classifier
   dimatikan.
7. **Cold widget tap.** Setelah perangkat tersambung lagi, ulangi tap widget dari keadaan aplikasi
   berhenti. Bila masih membuka bank yang salah, diagnosis `MainActivity` (action/extras) dan
   `applyInitialScope` sebelum merge.

## Batas

- Gate build, tes, lint, dan APK diukur pada `c504297`; UAT auth dan widget hangat diambil pada
  `cd24fe7`, sedangkan cold tap diuji pada `c504297` dan belum selesai.
- UAT perangkat mencakup auth akun terdaftar, Ringkasan, daftar Transaksi, dan widget 4×2. Filter
  FR-27, hero Analisis, status kategori, onboarding akun baru, FCM, dan penghapusan end-to-end belum
  dijalankan pada APK final.
- Emulator hanya dipakai untuk probe terisolasi; bukti acceptance berasal dari Xiaomi.
- Merge ke `main` dan deployment belum diotorisasi.
