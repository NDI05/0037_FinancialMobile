# Sprint 5 Android — status paket A–G

**Tanggal:** 5–6 Desember 2026 WIB · **Branch:** `feat/sprint-5-android` · **Worktree:**
`fm-sprint5-se/pam-app` · **Basis integrasi:** `5d2b5ee` · **Tip kode terverifikasi:**
`c5b7003` · **Tip dokumen:** ujung branch `feat/sprint-5-android` · **APK final:**
`336a931a…11a2`

Dokumen ini mencatat implementasi dan UAT Sprint 5 pada branch kerja. Sumber kebutuhan tetap SRS
Lock, desain Stitch final, dan kontrak Go aktif; angka PASS di bawah hanya berlaku untuk SHA,
varian, dan lingkungan yang disebut. Tidak ada email, nominal transaksi, atau kredensial di
dokumen ini; bukti layar disimpan privat di luar workspace.

**Kesimpulan singkat (diperbarui 6 Desember 2026).** Remediasi P0/P1 sudah tersedia di branch
kerja: R-08 membersihkan seluruh data owner-bound, mencabut material akses, menjaga worker, dan
menyediakan sweep terjadwal; FR-27 memakai `day` WIB di server dan pemilih tanggal di Android;
OpenAPI sudah diselaraskan; audit duplikat dan semantik retry kategori sudah didokumentasikan.
Tes backend integrasi `273344b` dan Android `c5b7003` lulus. **Belum siap merge/deploy** karena
gate live masih tertahan: host UAT masih API `0.3.0` sehingga belum menerima `day`, belum ada akun
Google uji kosong untuk onboarding/R-08 live, belum ada bukti `DELTA`→FCM `SENT`, dan QA
independen perangkat belum dijalankan. Audit QA independen read-only sudah selesai dan menemukan
satu klaim bukti dua pemilik yang tidak didukung; tesnya sudah ditambahkan di backend `6df8929`.
Merge, deploy, sweep host, dan koreksi data nyata menunggu otorisasi pemilik.

## Commit yang diuji

| Tahap | Commit | Isi |
|---|---|---|
| Integrasi fitur | `5d2b5ee` | Baseline integrasi: auth Google-only dengan rute ditentukan identitas server, FR-27 sumber server + pagination, hero Analisis gross outflow + cakupan, retry kategori terpisah, widget 2×2/4×2, R-08. |
| Lane defect | `88b26ee` → `0763735` | Lima defect: pill status memakai proyeksi hosted Gmail, proyeksi server dimuat saat sesi baru tersedia, kegagalan daftar kategori dipisah dari filter kosong, bar refresh filter, judul English tanpa email. |
| Widget dingin | `4532e89`, `d85550e`, `b4cc258`, `d0884a7`, `a00765c` | Scope widget dibawa di data URI, target bertahan melalui gate, retry `applyInitialScope`, publish hanya setelah drag pengguna, URI unik per instance. |
| Widget hangat | `b17a013` | Tap hangat memaksa entry baru sehingga bank widget diterapkan ulang setelah pemilik swipe ke bank lain. |
| Regenerasi Analisis | `3a4bf82` | “Buat ulang analisis” memakai nonce idempotency agar backend tidak memutar ulang laporan lama; retry biasa tetap idempoten. |

Tidak ada perubahan kode Android setelah `3a4bf82` pada baseline ini. Bagian remediasi di bawah
menambahkan kode setelah baseline; APK gate yang berlaku sekarang adalah `d1f918b` dengan
SHA-256 `02c699bd…067c`, sedangkan `2f049613…6af1` tetap menjadi bukti APK baseline `3a4bf82`.

## Matriks gate

| Gate | Status | Bukti / catatan |
|---|---|---|
| `:app:assembleDebug` | **PASS** | Varian `debug`, JDK Android Studio (Java 21), tree `3a4bf82`. |
| `:app:testDebugUnitTest` | **PASS** | `817` tes, 0 gagal, 0 error, 0 skipped. |
| `:app:lintDebug` | **PASS** | `0 errors, 307 warnings, 1 hint` (`--rerun-tasks`). |
| APK debug | **PASS** | 51.480.951 B, SHA-256 `2f0496130a69e08751b94139b6d9f1223ffa40cfd19234b59c7934d1b7af6af1`. |
| APK terpasang | **PASS** | `adb pull` dari Xiaomi menghasilkan checksum yang sama; paket `com.pam.recap.debug`, versi `1.0.0-debug`. |
| UAT UI Xiaomi `21061119AG` | **PASS dengan catatan** | Auth sesi, Ringkasan, widget, Analisis, Kategori/Gmail, dan pagination FR-27 PASS. Filter tanggal FR-27 **FAIL/gap**; satu pasangan baris identik 13 Nov **OPEN**; siklus keluar/masuk penuh tidak diulang pada APK final (lihat A). |
| FCM perangkat pada APK final | **PASS (pemicu sintetis)** | Foreground, background, proses mati, opt-out, tap → Transaksi, dan teks generik PASS pada `2f049613`. Bukan bukti gate `DELTA` email asli. |
| FCM backend `DELTA` → `SENT` | **BLOCKED** | `/readyz` host UAT 200, tetapi akses SSH/DB ditolak. Tidak ada bukti baris `notification_deliveries.state='SENT'`. Notifikasi 11:31:45 tidak dapat diatribusikan pasti ke FCM backend (lihat H). |
| Onboarding akun Google baru | **BLOCKED** | Tidak ada identitas Google uji baru; picker hanya menawarkan akun pemilik yang sudah terdaftar. |
| Hapus akun sampai `COMPLETED` | **BLOCKED** | Guard dan kuitansi unit PASS; tidak ada akun uji baru, sweep terjadwal belum terbukti, dan ditemukan defect resurrection backend (lihat G). |
| Merge `main` / deploy | **NOT AUTHORIZED** | Menunggu keputusan pemilik setelah gate di atas. |

## Verifikasi ulang 6 Desember 2026

Perangkat: Xiaomi `21061119AG`, Android 13/API 33, layar 1080×2400, USB. Serial aktual
`105397ba0507`; wireless tidak dipakai. APK diverifikasi lebih dulu dengan `pm path` → `adb pull`
→ `shasum`; checksum cocok. Data aplikasi dipertahankan; tidak ada `pm clear`, logout paksa,
pencabutan Gmail, atau perubahan data keuangan.

| Skenario | Status | Bukti ringkas | Penguji |
|---|---|---|---|
| Checksum APK terpasang | **PASS** | `2f049613…6af1`, 51.480.951 B, paket `com.pam.recap.debug` | Lead + QA Independen |
| Auth sesi setelah force-stop | **PASS** | Relaunch langsung Ringkasan; toggle notifikasi `Aktif` | Android & Device; QA Independen |
| Widget 4×2 hangat (id 4) | **PASS** | App di Mandiri, tap widget Jago → Ringkasan Jago/Desember, stabil +10 dtk | QA Independen |
| Widget 4×2/2×2 dingin | **PASS** | Tap dingin membuka bank/bulan widget dan bertahan 100 dtk | Android & Device |
| FR-27 siklus sumber | **PASS** | `Semua → Manual → Email Livin → Semua`; empty state Manual benar | QA Independen |
| FR-27 pagination | **PASS** | 100 baris dimuat, footer berhenti di halaman terakhir; daftar berhenti di 2 Nov; Analisis all-bank mencatat 106 transaksi | QA Independen |
| FR-27 duplikat | **FAIL/OPEN** | Dua baris 13 Nov dengan signature tampilan identik, dipisahkan satu baris; record-level belum terbukti karena DB terenkripsi | QA Independen |
| FR-27 filter tanggal | **FAIL/gap** | Baris filter hanya bulan, bank, arah, sumber; tidak ada entry point tanggal/rentang | QA Independen |
| Analisis November all-bank | **PASS** | Badge `Kedaluwarsa` revisi 41 vs data 47; regenerate menghapus badge dan mengubah insight | QA Independen |
| Analisis Desember all-bank | **PASS** | Badge `Kedaluwarsa` revisi 7 vs data 14; regenerate menghapus badge dan mengubah insight | QA Independen |
| Analisis Bank Mandiri November | **PASS (current)** | Tanpa badge; bukan kegagalan, karena revisi sudah sama | QA Independen |
| Kategori/Gmail | **PASS (tampilan) / FAIL (retry)** | 11 kategori, badge `Bawaan`, pencarian, tambah; Gmail `Terhubung` dan tersinkron. Retry kategori tetap menampilkan error ≥10 dtk tanpa progres | Android & Device; QA Independen |
| FCM sintetis foreground | **PASS** | Notifikasi id 4201, kanal `pam_transaction_new`, teks generik; tap → Transaksi | Android & Device; QA Independen |
| FCM sintetis background | **PASS** | Tag `FCM-Notification:*`, muncul 1 dtk | Android & Device |
| FCM sintetis proses mati | **PASS** | `am kill` (bukan force-stop), tag FCM, proses restart | Android & Device |
| FCM opt-out | **PASS** | Preferensi OFF → tidak ada record baru; preferensi ON kembali | Android & Device |
| FCM replay langsung | **PASS (observasi)** | EventId sama menghasilkan notifikasi kedua; ini transport langsung, bukan dedupe backend | Android & Device |
| DELTA email asli → `SENT` | **BLOCKED** | Tidak ada akses DB/SSH; kandidat email Mandiri ada, tetapi tidak ada bukti event/delivery `SENT` | Backend & Firebase |

Bukti privat berada di `uat-2026-12-05/device-regression-2026-12-06/`,
`uat-2026-12-05/qa-independent-2026-12-06/`, dan `uat-2026-12-05/fcm-ac11/` di luar workspace.
Tidak ada file bukti yang di-commit.

## Remediasi 6 Desember 2026 (lanjutan)

**Ruang lingkup.** Menutup defect R-08, FR-27 `day`, audit duplikat 13 November, semantik retry
kategori, dan schema OpenAPI. Tidak ada merge ke `main`, deploy, sweep host, atau perubahan data
nyata yang dilakukan. Perangkat dan data pemilik dipertahankan; APK baru dipasang dengan
`adb install -r` tanpa `pm clear`.

### Commit dan branch yang diverifikasi

| Lane | Branch | Tip | Isi |
|---|---|---|---|
| Backend R-08 | `work/sprint5-r08` | `6df8929` | Sweep seluruh tabel owner-bound, guard worker, `cmd/sweep`, worker terjadwal dengan tick pertama report-only, matriks data, runbook, tes dua pemilik/replay/rollback/concurrent. |
| Backend API | `work/sprint5-api` | `dea2c35` | `day` WIB + validasi + cursor, OpenAPI `201`/`aggregatesDeleted`/kategori, audit duplikat, tes semantik retry. |
| Integrasi backend | `work/sprint5-integration` | `273344b` → `bafb011` | Merge kedua lane; guard `202` untuk sesi/login/klaim job (`2222abd`), schema `Transaction`/`Category` + tes kontrak (`e484bd1`), paket deploy `pam-sweep` (`7b9a336`), dokumentasi residual (`bafb011`). |
| Android | `feat/sprint-5-android` | `99ef67e` → `d1f918b` | Pemilih tanggal, query `day`, pagination reset, label status kategori jujur; `c5b7003` membersihkan baris hari lama; `d1f918b` memetakan job `FAILED`, `cached`, atribut kategori JSON, dan body budget `{error,jobs}`. |

Remote refs diverifikasi 6 Desember 2026: `origin/feat/sprint-5-android` memuat kode `d1f918b`
(tip dokumen mengikuti commit laporan ini), `origin/work/sprint5-integration` = `bafb011`.

### Gate remediasi

| Gate | Status | Bukti / catatan |
|---|---|---|
| R-08 sweep lengkap | **PASS (kode/tes)** | `TestDeletionTableInventoryCoversEveryOwnerTable` memeriksa inventaris tabel owner; `TestSweepDeletionsClearsEveryOwnerTableAndKeepsMinimumAudit` memastikan seluruh baris owner terhapus, `bank_catalog`/`bank_import_sources` tetap utuh, dan audit minimum dipertahankan. |
| R-08 dua pemilik + isolasi | **PASS (kode/tes)** | `TestSweepDeletionLeavesOtherOwnerIntact`: hanya owner A dihapus; owner B tetap `ACTIVE` dengan seluruh baris owner-bound dan koneksi Gmail utuh. Job queued/claimed tidak menulis setelah deletion; replay/concurrent/rollback PASS. |
| R-08 worker guard | **PASS (kode/tes)** | Guard pada klaim Gmail, sebelum provider, saat simpan, due notification, dan `NotifyImported`; tes `internal/gmail/deletion_test.go` + `internal/store/deletion_guard_test.go`. `2222abd` menambahkan batas `202`: bearer lama `401`, login/Google/link `403 deletion_pending`, refresh `401`, dan klaim kategori/Gmail berhenti (`TestClaimsStopForClosingOwner`, `TestDeletionPendingBlocksNewSessionsAndRefresh`). |
| R-08 sweep terjadwal | **PASS (kode/tes)** | `cmd/sweep --dry-run|--once`; worker in-process menjalankan tick pertama report-only lalu sweep setelah interval. Tes `TestDeletionWorkerPreflightOnlyOnStart` dan `TestDeletionWorkerSweepsOnScheduledTick`. |
| R-08 live `COMPLETED` | **BLOCKED** | Belum ada akun Google uji kosong; host belum memakai branch integrasi. Jangan menghapus akun pemilik. |
| Sweep host / data nyata | **NOT AUTHORIZED** | Wajib preflight agregat `PENDING` + laporan dampak + otorisasi pemilik. Tidak dijalankan. |
| FR-27 `day` backend | **PASS (kode/tes)** | Hari WIB half-open `[00:00, 24:00)`, harus di dalam `month`/retensi, masuk `cursorScope`, filter sebelum pagination, `400 invalid_request` untuk input salah. Tes store + handler di `dea2c35`. |
| FR-27 `day` Android | **PASS (kode/tes)** | `day` dikirim hanya di server mode; perubahan hari membuang cursor, mulai halaman satu, dan mengosongkan baris hari lama; tes 60 baris lintas halaman lengkap tanpa duplikat + tes rentang picker. `99ef67e`, `c5b7003`. |
| FR-27 live data filter | **PASS** | Koreksi pemeriksaan: host menyajikan `day` sebagai `$ref` `#/components/parameters/Day`, bukan parameter inline; pemeriksaan nama inline sebelumnya salah menyimpulkan parameter tidak ada. Deploy UAT `e7bcf83`/`273344b` konsisten. Pada APK kode `d1f918b` (build `762b58c5…3033`; build final `02c699bd…067c` hanya mengubah copy retensi, bukan logika FR-27), memilih 4 Des menampilkan hanya grup `Jumat, 4 Des` (6 baris), 3 Des hanya `Kamis, 3 Des` (2 baris), dan tombol hapus chip mengembalikan daftar bulanan. |
| Date picker UI | **PASS (smoke)** | Picker terbuka, rentang dibatasi bulan/retensi/hari ini, chip `6 Des` terpasang, tombol hapus mengembalikan daftar. Xiaomi `21061119AG`, APK `336a931a…11a2`. |
| Duplikat 13 Nov | **OPEN (audit selesai)** | Audit read-only ada di `docs/operations/DUPLICATE_IMPORT_AUDIT.md`; belum terbukti defect backend. Kandidat: `sourceRef` tidak dikirim pada impor EMAIL. Koreksi baris nyata menunggu akses record-level dan persetujuan. Tidak ada dedupe tampilan di Android. |
| Retry kategori | **PASS (label/tes) / keputusan produk terbuka** | Tombol menjadi “Periksa status kategori” + penjelasan bahwa ini membaca/mengantrekan ulang, bukan memaksa provider atau sync Gmail. Tes membuktikan `drain` dipanggil dan `gmail` tidak. Apakah tombol harus memaksa retry tetap keputusan pemilik. |
| OpenAPI | **PASS (kode/tes)** | `201 POST /v1/accounts` → `AccountCreated`; `aggregatesDeleted` integer; endpoint kategori dan `day` terdokumentasi; rute kata sandi tetap dev-only dan profil rilis 404. `e484bd1` menambahkan field parser/provenance/`deletedAt` dan `TestOpenAPIResourcesCoverEveryHandlerField`. |
| Android build/test/lint | **PASS** | `838` tes, 0 gagal/error/skipped; `lintDebug` 0 error, 307 warning; `assembleDebug` PASS pada `d1f918b`. |
| APK terpasang | **PASS** | 51.874.667 B, SHA-256 `02c699bddc264be352012f433490e2fdd77c1e85185fd0eec10314223c39067c`; checksum `adb pull` sama; data aplikasi utuh. Build final hanya mengubah copy retensi setelah gate FR-27. |
| Retensi copy | **PASS** | Teks `deletion_retention` ID/EN diubah dari “24 bulan” menjadi “jendela setahun bergulir” sesuai NFR-15; `BACKEND_CONTRACT` §5.1 dan `SCOPE_TRACEABILITY` diselaraskan; copy `COMPLETED` tetap menyebut cadangan mengikuti masa simpan yang berlaku tanpa angka. Diverifikasi di layar Hapus data pada APK final. |
| Regresi UI | **PASS (smoke)** | Ringkasan, Transaksi, Analisis, Kategori, Akun/Gmail, dan widget 2×2/4×2 merender pada APK `d1f918b`; sesi pulih tanpa login ulang; widget menampilkan bulan dan angka terbaru. Tidak ada logout/clear data. |
| FCM `DELTA` → `SENT` | **BLOCKED** | Belum ada email bank baru dan akses DB/SSH; AC11 sintetis tetap menjadi bukti perangkat. Tidak ada transaksi bank yang dibuat. |
| Onboarding/R-08 live | **BLOCKED** | Belum ada akun Google uji kosong yang boleh dihapus. |
| QA independen | **PARTIAL (read-only PASS; device NOT RUN)** | Audit read-only independen selesai dan menemukan klaim dua pemilik yang belum didukung; tes isolasi ditambahkan (`6df8929`). Percobaan QA penuh kedua kembali gagal karena batas pemakaian model gratis; QA perangkat, DB, dan FCM belum dijalankan. Gate penerimaan independen belum boleh dinyatakan PASS penuh. |

### Keputusan Lead yang sudah diambil

1. **Kontrak `day`.** Opsional, `YYYY-MM-DD` WIB, satu hari penuh, wajib di dalam `month` dan
   retensi, masuk `cursorScope`, `400 invalid_request` bila tidak valid. Filter diterapkan server
   sebelum pagination.
2. **R-08.** `202` → `PENDING` → `COMPLETED`; receipt dan sesi dicabut; `COMPLETED` hanya bila
   seluruh delete berhasil; sweep idempoten; `bank_catalog`/`bank_import_sources` dipertahankan;
   worker tick pertama hanya melaporkan agregat, sweep destruktif menunggu interval; default
   `DELETION_SWEEP_ENABLED=false`.
3. **Retry kategori.** Label “Periksa status kategori” dan hint jujur; tidak memaksa provider,
   tidak memicu sync Gmail, biaya/cooldown/idempotensi/consent tidak berubah. FAB tetap jalur
   retry paksa. Perubahan kebijakan menunggu keputusan pemilik.
4. **Duplikat 13 Nov.** Tidak ada dedupe di klien; audit backend dilanjutkan; koreksi data nyata
   menunggu persetujuan.
5. **OpenAPI.** Schema diperbaiki; rute kata sandi dipertahankan sebagai dev-only dan 404 di
   rilis. Penghapusan dari artefak rilis menunggu keputusan pemilik.
6. **Masa simpan cadangan.** Belum ditetapkan; jangan mengarang durasi. SLA data aktif 7 hari
   terpisah dari kebijakan cadangan.

### Tindakan pemilik yang masih diperlukan

1. **Deploy/otorisasi backend integrasi `bafb011` ke UAT.** Host saat ini memakai `273344b`
   (deploy pemilik `e7bcf83`) dan sudah menerima `day`, tetapi belum memuat guard `202` (`2222abd`),
   schema OpenAPI terbaru (`e484bd1`), dan paket `pam-sweep` (`7b9a336`). Deploy diperlukan sebelum
   R-08 live; ini deploy UAT, bukan merge `main`.
2. **Akun Google uji kosong** yang boleh dihapus untuk onboarding bank pertama, lewati Gmail, dan
   R-08 sampai `COMPLETED` lewat proses terjadwal.
3. **Akses DB/SSH read-only atau bukti teredaksi** untuk `DELTA`→`notification_deliveries.state='SENT'`
   dan audit record-level duplikat 13 Nov.
4. **Preflight sweep host:** hitung `PENDING` agregat, laporkan dampak, lalu beri otorisasi tertulis
   sebelum `DELETION_SWEEP_ENABLED=true` atau timer host diaktifkan.
5. **Kebijakan masa simpan cadangan.** Copy 12/24 bulan sudah diselaraskan ke jendela setahun;
   durasi cadangan tetap belum ditetapkan dan tidak boleh dikarang.
6. **Kebijakan retry kategori:** pertahankan label status atau ubah menjadi retry paksa.
7. **QA independen:** audit read-only sudah selesai; percobaan QA penuh keempat
   (`ses_db53b3710ffeDEXWDusFOnQTT3`) kembali gagal karena free usage limit. QA perangkat/DB/FCM
   tetap perlu dijalankan saat kuota dan akses tersedia. Jangan anggap gate acceptance final
   sebelum itu.

## Hasil UAT perangkat

### A. Autentikasi dan onboarding — PASS (sesi) / BLOCKED (akun baru)

- **Pemulihan sesi.** Force-stop/relaunch langsung membuka **Ringkasan**; toggle notifikasi tetap
  `Aktif`; consent `AI_PROCESSING` dan `AI_CATEGORIZATION` tetap ON.
- **Siklus keluar/masuk.** Siklus penuh `Keluar → Welcome → Google SSO → Ringkasan` tercatat PASS
  pada build 5 Desember. Pada APK final 6 Desember, siklus penuh **tidak diulang** untuk menghindari
  risiko sesi; yang diuji ulang adalah pemulihan sesi dan pemulihan preferensi.
- **Tanpa kata sandi.** Layar hanya memuat tab Daftar/Masuk, satu tombol “Lanjutkan dengan Google”,
  dan tidak ada kolom email/kata sandi.
- **Akun baru → onboarding.** **BLOCKED** — tidak ada identitas Google uji baru. Akun pemilik tidak
  dipakai untuk skenario ini.

### B. Ringkasan — PASS

- Ringkasan menampilkan bulan WIB, kartu bank, kategori utama, dan transaksi terbaru.
- Kartu bank dapat digeser; bank aktif tersimpan dan dipulihkan setelah masuk ulang.
- Angka kartu tidak dicatat di dokumen publik.

### C. Transaksi dan FR-27 — PASS dengan dua celah

- Header hari tampil berurutan; sumber tiap baris tampil sebagai `Email Livin`; chip bank, arah,
  dan sumber dapat difilter.
- **Pagination.** “Muat lebih banyak” memuat 100 baris; footer berhenti di halaman terakhir dan
  daftar berhenti di 2 Nov. Analisis all-bank mencatat 106 transaksi, konsisten dengan 100 baris
  plus sisa. Tidak ada duplikat ID dari penggabungan halaman (`distinctBy { it.id }`).
- **Duplikat tampilan 13 Nov.** Dua baris dengan signature tampilan identik ditemukan dalam satu
  grup tanggal, dipisahkan satu baris lain. Ini bukan duplikat pagination karena klien membuang ID
  yang sama; kemungkinan besar dua record berbeda dari impor. DB aplikasi terenkripsi, sehingga
  record-level belum bisa dibuktikan. **Status: OPEN**; perlu audit `source_ref`/fingerprint di
  backend. Klaim lama “tanpa duplikat” karena itu dipersempit menjadi “tidak ada duplikat ID dari
  pagination”.
- **Filter tanggal.** Baris filter hanya memiliki bulan, bank, arah, dan sumber. `dayIso` hanya
  dibaca dari route dan memfilter halaman yang sudah dimuat; tidak ada entry point tanggal.
  **Status: FAIL/gap** dan keputusan kontrak terbuka (lihat keputusan 3).
- **Pencarian.** Batas pindai 2.000 baris adalah perilaku kontrak; UI menampilkan truncation.
  Keputusan apakah batas ini diterima masih terbuka.
- **Provenance detail.** Kartu “Asal Data” dan “Jejak Audit” sengaja tidak dirender sesuai keputusan
  R-06. Chip sumber tetap tampil. Ini bukan gap baru.

**Pembaruan 6 Desember 2026 (APK kode `d1f918b`; build `762b58c5…3033`, build final `02c699bd…067c`).** Filter hari sekarang
server-side dan terbukti di perangkat: memilih 4 Des menampilkan hanya grup `Jumat, 4 Des`
(6 baris), memilih 3 Des menampilkan hanya `Kamis, 3 Des` (2 baris), dan menghapus chip hari
mengembalikan daftar bulanan dengan grup 4 Des dan 3 Des. Picker membatasi hari setelah hari ini
(`Senin, 7 Desember 2026` `enabled=false`). Detail Transaksi tetap tanpa kartu Asal Data/Jejak
Audit, kolom Tambahan, dan sakelar transfer.

### D. Analisis — PASS

- Badge `Kedaluwarsa` bersifat kondisional: tampil hanya saat revisi analisis tersimpan tertinggal
  dari revisi data. Bank Mandiri November sedang current sehingga tidak berbadge; all-bank
  November/Desember menunjukkan badge dan nomor revisi.
- “Buat ulang analisis” pada all-bank November dan Desember menghapus badge dan mengubah teks
  insight. Ini membuktikan laporan baru, bukan replay idempotency.
- Gate regenerasi adalah consent `AI_PROCESSING` (toggle **Analisis AI**), bukan tautan Gmail.
- Gmail sudah tertaut dan tersinkron; izin Gmail dan izin AI tetap terpisah.
- Tidak ada nominal individual di dokumen ini.

### E. Kategori dan Gmail — PASS (tampilan) / FAIL (retry)

- Layar Kategori menampilkan **11 kategori** dengan ikon, tipe `Pengeluaran`/`Pemasukan`, badge
  `Bawaan`, kolom pencarian, dan tombol tambah.
- Layar Akun menampilkan Google tertaut; layar Gmail menampilkan status `Terhubung`, waktu sinkron
  terakhir, dan penjelasan retensi/izin.
- **Retry kategori.** Tombol “Coba kategorisasi lagi” tidak memulihkan keadaan: pesan
  `Kategorisasi otomatis gagal` tetap tampil setelah 2 dtk dan 10 dtk, tanpa state progres yang
  terlihat. Retry tidak memicu sync Gmail (benar), tetapi hasil klasifikasi tidak berubah. Akar
  masalah belum bisa dipisahkan antara kegagalan provider/backend dan semantik retry klien.
  **Status: FAIL/OPEN**; perlu log server atau keputusan semantik retry.
- **Pembaruan 6 Desember 2026 (APK `d1f918b`).** Status pembaruan menampilkan
  `Kategori — Tidak ada kategori tertunda` dan `Perlu perhatian — Tidak ada masalah yang perlu
  tindakan`, sehingga tombol retry tidak dirender saat antrean kosong. Ini perilaku yang benar:
  aksi hanya muncul ketika ada backlog atau job `FAILED`. Jalur `FAILED` kini dipetakan ke
  `NEEDS_ATTENTION` dengan kode kegagalan dan diuji di unit test; retry paksa tetap menjadi
  keputusan pemilik.

### F. Widget — PASS

- **4×2 (id 4).** Dingin: tap membuka bank/bulan widget dan bertahan 100 dtk. Hangat: aplikasi
  digeser ke Mandiri, tap widget kembali ke Jago; diverifikasi ulang QA Independen dan stabil
  +10 dtk.
- **2×2 (id 5).** Dingin: tap membuka bank/bulan widget dan bertahan 100 dtk. Isi 2×2 hanya nama
  bank dan arus kas bersih bertanda.
- Setiap instance memakai URI unik (`pam://widget/<appWidgetId>/overview?bank=…&month=…`).
- Setelah keluar lalu masuk kembali, widget sempat menampilkan status masuk; membuka Ringkasan
  memulihkan snapshot. Ini transien, bukan blocker.

### G. Privasi dan hapus akun — BLOCKED

- Layar Hapus data menjelaskan cakupan, meminta ketik `HAPUS`, dan tombol `Verifikasi & Hapus`
  tetap disabled sampai input benar.
- Uji akun baru sampai status `COMPLETED` **BLOCKED** — tidak ada identitas Google uji baru; akun
  pemilik tidak dihapus.
- **Defect backend R-08.** `deletion_sweep` menghapus transaksi, kategori, job, dan analisis, tetapi
  **tidak** menghapus `gmail_connections`, `gmail_sync_jobs`, `notification_events`,
  `notification_deliveries`, `device_registrations`, `user_banks`, atau `bank_import_sources`.
  Setelah `COMPLETED`, guard deletion berhenti dan worker Gmail masih dapat memilih koneksi
  `ACTIVE`, lalu mengimpor ulang atau mengirim notifikasi untuk owner `DELETED`. Ini melanggar
  FR-48/FR-54. **Blocker backend; bukan perubahan Android.**
- **Sweep terjadwal.** `COMPLETED` hanya tercapai lewat `POST /v1/internal/sweep`; tidak ada
  scheduler in-repo. Bukti jadwal host belum tersedia.
- **Kebijakan cadangan.** SRS menuntut pengungkapan masa simpan cadangan; belum ada durasi yang
  disetujui. Copy aplikasi menyebut 24 bulan, sedangkan NFR-15 menyebut 12 bulan.

### H. FCM — perangkat PASS (sintetis), backend BLOCKED

- **Perangkat pada APK final `2f049613`.** Pemicu sintetis langsung ke FCM:
  - Foreground: notifikasi id 4201, kanal `pam_transaction_new`, teks generik; tap → Transaksi
    (FR-106). Log FirebaseMessaging menunjukkan pesan diterima pada detik yang sama.
  - Background: tag `FCM-Notification:*`, muncul 1 dtk.
  - Proses mati: `am kill` (bukan force-stop, karena OS memblokir FCM untuk app force-stopped),
    tag FCM, proses restart.
  - Opt-out: preferensi OFF → tidak ada record baru; preferensi ON kembali.
  - Teks generik: tidak ada nominal, merchant, email, ID transaksi, atau eventId.
- **Replay langsung.** Mengirim ulang eventId yang sama lewat skrip menghasilkan notifikasi kedua.
  Ini diharapkan karena skrip memanggil FCM langsung dan melewati dedupe backend; hasil ini **bukan**
  bukti AC11 dedupe.
- **DELTA email asli.** Kandidat email Mandiri tersedia di Gmail, dan Gmail tersinkron. Namun tidak
  ada bukti baris `notification_events`/`notification_deliveries` dengan `state='SENT'`, `sent_at`,
  dan `provider_ref`. Notifikasi pukul 11:31:45 memakai copy string lokal Android dan dapat berasal
  dari planner lokal atau FCM foreground; event spesifiknya tidak dapat dibuktikan ulang. Karena itu
  gate **BLOCKED**, bukan PASS.
- **Konfigurasi server.** `/readyz` 200 membuktikan DB reachable, bukan `FCM_ENABLED`. Default
  `FCM_ENABLED=false`; validasi membutuhkan `FCM_PROJECT_ID` dan tepat satu identitas kredensial.
  Akses SSH `pam@70.153.86.163` ditolak (`publickey`), sehingga env/DB host tidak bisa dibaca.
- **Pemicu sintetis bukan gate.** `send-delta.sh` tidak membuat baris event/delivery dan tidak
  melewati `NotifyImported`; ia hanya membuktikan transport FCM dan token perangkat.

## Temuan UAT dan perbaikan

| # | Temuan | Perbaikan | Status |
|---|---|---|---|
| 1 | Atribut Gmail numerik membuat seluruh halaman gagal dibaca. | `586f87f` menerima angka dan nested. | **PASS** |
| 2 | Widget berlabel Mandiri memakai agregat semua bank. | `ff95c70` snapshot per bank, resolusi ID bank, migrasi snapshot. | **PASS** |
| 3 | Copy akun menyebut kata sandi PAM. | Dihapus; UI Google-only. | **PASS** |
| 4 | Status reauth Gmail menampilkan “Akses email dicabut” saat transisi. | `e0eea64` menyembunyikan error pipeline perangkat yang basi saat proyeksi server aktif. | **PASS (kode/tes)** |
| 5 | Drain kategori menyimpan “Pembaruan terakhir gagal” tanpa aksi. | `7c27742` mempertahankan rule, copy per scope, dan tombol retry kategori. | **PASS (kode/tes); FAIL (runtime retry)** |
| 6 | Hero Analisis memakai pengeluaran terkategori. | `7c27742` memakai gross outflow + chip cakupan. | **PASS (kode/tes)** |
| 7 | Widget 4×2 belum terbukti di MIUI. | `e76cd80` provider 4×2 terpisah; UAT menampilkan 4 kolom dan tap Jago. | **PASS** |
| 8 | Cold widget tap kehilangan bank. | `4532e89`, `d85550e`, `b4cc258`, `d0884a7`, `a00765c`; UAT dingin 2×2/4×2 bertahan 100 dtk. | **PASS** |
| 9 | Warm widget tap dilewati setelah pemilik swipe ke bank lain. | `b17a013` memaksa entry baru dan menjalankan ulang `applyInitialScope`; UAT hangat 4×2 kembali ke bank widget. | **PASS** |
| 10 | “Buat ulang analisis” mengembalikan laporan lama (replay idempotency) dan badge `Kedaluwarsa` tetap. | `3a4bf82` menambahkan nonce pada key untuk regenerate eksplisit; UAT all-bank November/Desember badge hilang dan insight berubah. | **PASS** |
| 11 | Sesi backend hilang setelah update APK. | Masuk ulang Google SSO memulihkan sesi dan preferensi notifikasi. | **PASS (pemulihan)** |
| 12 | FCM backend belum mengirim `DELTA` yang bisa dibuktikan. | Belum diperbaiki; menunggu konfigurasi/akses server. | **BLOCKED** |
| 13 | Dua baris 13 Nov dengan signature tampilan identik. | Belum diperbaiki; perlu audit record-level dan dedupe impor backend. Jangan menambah dedupe konten di klien karena bisa menyembunyikan transaksi sah. | **OPEN** |
| 14 | Filter tanggal FR-27 tidak ada di UI dan API. | Belum diterapkan; usul `day=YYYY-MM-DD` masuk `cursorScope`, atau keputusan menerima filter bulan. | **OPEN** |
| 15 | Retry kategori tidak memulihkan error. | Belum diperbaiki; perlu log server dan penyatuan semantik retry status vs FAB. | **FAIL/OPEN** |
| 16 | R-08 resurrection setelah `COMPLETED`. | Backend harus menghapus/mencabut Gmail connection, job, device, notification, bank/source, atau memblokir worker untuk owner `DELETED`. | **CRITICAL/BLOCKED** |
| 17 | Sweep R-08 tidak terjadwal. | Sediakan cron/runbook host dan bukti `COMPLETED` sebelum tenggat. | **BLOCKED** |
| 18 | Klaim laporan lama tidak cocok dengan artefak. | Dokumen ini mengoreksi: FCM diuji ulang pada APK final; FR-27 50→100 kini berbukti; kuitansi hanya unit; badge Analisis kondisional; tidak ada klaim “tanpa duplikat” penuh. | **CORRECTED** |

**Status per 6 Desember 2026:** temuan 13–17 sudah ditindaklanjuti di branch kerja. Lihat
[Remediasi 6 Desember 2026](#remediasi-6-desember-2026-lanjutan): FR-27 `day` lulus tes
(implementasi PASS, live BLOCKED sampai deploy), duplikat tetap OPEN dengan audit selesai, retry
kategori memakai label status yang jujur, R-08 lulus tes dua pemilik/guard/sweep (live BLOCKED),
dan sweep host belum diotorisasi.

## Kontribusi sub-agent

| Lane | ID sesi | Yang benar-benar dijalankan |
|---|---|---|
| Android & Device Engineer | `ses_db666440fffeF6d7dPBl3aDnD7` | Regresi UI pada APK final (auth sesi, FR-27, Analisis, Kategori/Gmail, widget) dan matriks FCM AC11 sintetis (foreground, background, proses mati, opt-out, tap, teks generik). Sempat kena free limit pada spawn pertama; dijalankan ulang dan selesai. Tidak mengedit kode. |
| Backend & Firebase Engineer | `ses_db666440effe6CGWAOW20zvOzl` | Verifikasi HTTP host UAT, audit konfigurasi FCM/worker/registrasi perangkat dari kode, hitungan kandidat email bank, dan satu pemicu FCM sintetis. Tidak deploy/ubah env. |
| Contract & Traceability Engineer | `ses_db666440bffe5cTRwuaY5Hb0Vc` | Pencocokan FR-27, retry kategori, rute kata sandi, R-08, dan schema OpenAPI terhadap SRS/handler/OpenAPI. Menemukan defect resurrection R-08 dan mismatch schema. Read-only. |
| QA Independen | `ses_db666440affe4fylEXSusjpGBM` | Fase 1 audit integritas bukti dan matriks penerimaan; Fase 2 uji ulang independen pada APK final (auth, widget hangat, FR-27, Analisis, FCM sintetis, integritas). Tidak mengimplementasikan perbaikan. |
| Backend Privacy & Data Engineer (R-08) | sub-agent lane; ID sesi tidak tercatat | Sweep seluruh tabel owner-bound, guard worker, `cmd/sweep`, worker terjadwal, matriks data, runbook, dan tes regresi. Lead menambahkan guard tick pertama report-only dan memverifikasi ulang. |
| Backend API & Import Engineer | `ses_db5c94880ffddlO3l6sCSSmqTR` | FR-27 `day` + validasi + cursor, OpenAPI `201`/`aggregatesDeleted`/kategori, audit duplikat read-only, tes semantik retry. Commit `dea2c35`; Lead memverifikasi integrasi. |
| Android Integration Engineer | `ses_db5c9487cffeacpb2QxRly9FTK` | Implementasi pemilih tanggal, query `day`, reset pagination, dan label status kategori sebelum kena free limit. Lead menyelesaikan tes, build, smoke test, dan commit `99ef67e`; follow-up `c5b7003` membersihkan baris hari lama. |
| QA Independen (remediasi, read-only) | `ses_db5895779ffeP3ZN44kfaVNrT2` | Audit read-only independen pada kedua worktree: memverifikasi R-08 sweep/guard/worker, FR-27 `day`/cursor/OpenAPI, dan Android date picker/retry. Menemukan klaim dua pemilik yang belum didukung; Lead menambahkan tes `TestSweepDeletionLeavesOtherOwnerIntact` (`6df8929`). Tidak menjalankan perangkat, DB, FCM, atau tes. |
| QA Independen (remediasi, percobaan penuh) | `ses_db5a01cfcffezrr8FqfIrWhozA` | Percobaan fase 1 untuk matriks acceptance remediasi **gagal karena free usage limit**; QA perangkat/DB/FCM belum dijalankan. |
| Backend Privacy & Data (audit R-08) | `ses_db55ef29fffe8bRjOdFKN7AfiH` | Audit read-only seluruh tabel `owner_id`, data retain, guard worker, siklus sweep, dan klaim dokumen. Menemukan login ulang setelah `202`, klaim job tanpa guard, PII di luar cakupan, dan concurrency libSQL belum teruji. Tidak mengedit. |
| Backend API & Import (audit FR-27/OpenAPI) | `ses_db55ef29effeUhMVaX1lhjkYaX` | Audit read-only `day`/cursor/OpenAPI/retry/duplikat pada `e7bcf83`. Menemukan drift 8 field `Transaction` dan 2 field `Category`, panel tidak melihat job `FAILED`, body 429 tidak diparse, `cached` dibuang. Tidak mengedit. |
| QA Independen (remediasi, percobaan ketiga) | `ses_db55ef29bffexgbu0KAgzbxwQ2` | Percobaan matriks acceptance penuh **gagal karena free usage limit** sebelum menghasilkan laporan. |
| Lead SE | sesi utama | Baseline, pembagian lane, verifikasi worktree, implementasi guard `202`, perbaikan OpenAPI/Android, commit/push `2222abd`/`e484bd1`/`7b9a336`/`bafb011`/`d1f918b`, build/test Android `838` tes, UAT FR-27 live + regresi Xiaomi, audit host OpenAPI, dan integrasi laporan. |

## Keputusan atau akses pemilik yang masih diperlukan

**Status 6 Desember 2026 (putaran kedua):** butir 3 (FR-27 `day`) sudah diimplementasikan dan
diverifikasi live pada APK `d1f918b`; butir 5 (retry kategori) memakai label “Periksa status
kategori”, panel kini menampilkan job `FAILED`, dan keputusan retry paksa tetap terbuka; butir 6
schema OpenAPI diperbaiki di `e484bd1` dan rute kata sandi dev-only dipertahankan; butir 7 R-08
diperbaiki di `6df8929`/`2222abd` dan paket deploy sweep di `7b9a336`/`bafb011`, tetapi bukti live
dan sweep host tetap BLOCKED. Butir 1, 2, 4, dan 8 tetap memerlukan pemilik.

1. **FCM backend.** Berikan akses verifikasi read-only (sesi UAT atau SSH) untuk membaca
   `/etc/pam/pam-api.env` (hitung key, tanpa nilai) dan snapshot
   `notification_deliveries.state='SENT'`, `sent_at`, `provider_ref`. Aktifkan
   `FCM_ENABLED=true`, `FCM_PROJECT_ID=pam-recap`, dan tepat satu identitas kredensial bila belum.
2. **Akun Google uji baru.** Sediakan identitas yang belum pernah masuk Finance Mobile untuk
   onboarding bank pertama dan R-08 sampai `COMPLETED`, termasuk kuitansi setelah sesi berakhir.
3. **FR-27 filter tanggal.** Pilih `day=YYYY-MM-DD` server-side (rekomendasi) atau terima filter
   bulan dan hapus klaim filter tanggal. Jika memilih `day`, tambahkan ke `cursorScope`, validasi
   berada dalam `month`/retensi, dan tambahkan pemilih hari di UI. Putuskan juga batas pindai
   2.000 baris.
4. **Duplikat 13 Nov.** Izinkan audit `source_ref`/fingerprint di backend atau berikan snapshot
   record-level. Jangan menutupi dengan dedupe konten di klien.
5. **Retry kategori.** Putuskan apakah tombol status harus memaksa window (`ignoreDue`) atau
   berubah menjadi “Periksa status” dengan `nextDue`; satukan jalur status dan FAB.
6. **Rute kata sandi dan schema OpenAPI.** Putuskan apakah `POST /v1/accounts` dan
   `POST /v1/sessions` tetap dev-only di OpenAPI atau dikeluarkan dari artefak rilis. Perbaiki
   schema 201 register (handler mengembalikan objek akun, OpenAPI menjanjikan `AuthSession`) dan
   tipe `aggregatesDeleted` (handler integer, schema boolean).
7. **R-08 resurrection dan sweep.** Perbaiki backend agar tidak ada impor/notifikasi setelah
   `COMPLETED`, sediakan sweep terjadwal, dan tetapkan kebijakan masa simpan cadangan (samakan
   12/24 bulan). Ini blocker deploy backend.
8. **Merge dan deploy.** Beri otorisasi terpisah setelah keputusan 1–7. Merge Android tanpa
   perbaikan backend tetap meninggalkan R-08 dan FCM live sebagai gate terbuka.

## Rekomendasi kesiapan

- **Android UI:** siap untuk demo teknis dan sign-off terbatas pada jalur PASS di atas. Filter
  tanggal sudah ada dan diuji; penyaringan data live baru berlaku setelah backend integrasi
  di-deploy ke UAT.
- **Merge ke `main`:** **belum direkomendasikan** sampai gate live FR-27/R-08, FCM `DELTA`→`SENT`,
  dan QA independen selesai. Kode remediasi sudah tersedia di branch kerja dan lulus tes.
- **Deploy produksi:** **belum diotorisasi.** Deploy ke UAT diperlukan untuk membuktikan FR-27
  live dan R-08 `COMPLETED`; sweep host tetap memerlukan preflight agregat dan otorisasi tertulis.
- **Data nyata:** jangan mengoreksi/menghapus baris duplikat 13 Nov atau menjalankan sweep host
  tanpa persetujuan pemilik.

## Batas

- Gate build, tes, lint, dan APK remediasi diukur pada `c5b7003`; APK `336a931a…11a2` terpasang
  di Xiaomi dengan checksum yang sama.
- FR-27 live data belum dapat dinyatakan PASS karena host UAT masih OpenAPI `0.3.0` dan
  mengabaikan parameter `day`; yang terbukti di perangkat adalah interaksi picker/chip dan
  pemulihan daftar, bukan penyaringan data.
- Gate `DELTA` → `SENT`, onboarding akun baru, R-08 live `COMPLETED`, dan QA independen
  perangkat/DB/FCM tetap BLOCKED; audit read-only independen sudah selesai.
- Emulator tidak dipakai untuk acceptance; bukti acceptance berasal dari Xiaomi.
- Bukti layar dan log disimpan privat di luar workspace; tidak ada PII, token, atau nominal di
  dokumen ini.
