# Draf Revisi SRS Finance Mobile

Acuan saat ini adalah [SRS Lock v0.4](README.md) tanggal 4 Desember 2026. R-01 sampai R-08 menyimpan riwayat persiapan dari v0.3. Keputusan setelah penguncian dicatat di sini tanpa mengubah berkas terbit.

## Daftar perubahan

| ID | Lokasi di SRS | Perubahan | Bahan yang akan dimasukkan | Status |
|---|---|---|---|---|
| R-01 | Lampiran B2 ERD dan B4 Kamus Data | Masukkan ERD produk A2-00 sampai A2-05 yang disetujui. Jelaskan cakupan model, relasi logis, dan posisi `bank_import_sources` pada skema fisik. | [Enam gambar dan sumber Draw.io](#r-01--erd-yang-disetujui). | **Bahan siap.** Enam ERD disetujui dan naskah B2/B4 tersedia. |
| R-02 | §2.6.3 Panduan Penggunaan | Masukkan panduan bergambar dari splash screen sampai keluar. Selaraskan penjelasan Detail Transaksi, widget, dan status penghapusan ruang kerja (FR-48). | [13 bagian dan 16 ilustrasi](#r-02--panduan-penggunaan-finance-mobile-v03). | **Bahan siap.** Panduan berisi 13 bagian dan 16 ilustrasi. |
| R-03 | §2.6.2 Dokumentasi API Swagger dan lampiran API | Masukkan dokumentasi API v0.3 dan bukti rilis UAT. | [Naskah API, Swagger, dan bukti rilis](#r-03--dokumentasi-api-swagger). | **Katalog 61 operasi lengkap.** OpenAPI yang dilengkapi dipublikasikan pada `de2567b`. Bukti UAT merujuk rilis aplikasi `4d025dc`. |
| R-04 | §2.6.1 Dokumentasi README.md | Masukkan README Android dan API bergambar, dengan progres mingguan serta ringkasan sprint. Selaraskan ringkasan backend dengan R-03. | [README Android](https://github.com/NDI05/0037_FinancialMobile/blob/fbf2bbef8aa37afcbf2f675c0f6662835e650336/README.md) dan [README API](https://github.com/NDI05/0037-API-FinancialMobile/blob/de2567b323f636b4eabc69eedb0f77a40564913d/README.md). | **Terpublikasi.** Tautan mengarah ke commit tetap `fbf2bbe` (Android) dan `de2567b` (API). |
| R-05 | §3.1 dan §4.1 Antarmuka, §2.6.3, Lampiran B1 dan B3 | Masukkan UI final Stitch. Tata Use Case dari kiri ke kanan, mulai dari aktor, lapisan Autentikasi, lalu lapisan Fitur sesuai baseline v0.3. Gunakan Activity pecahan A3-01–A3-09 untuk B3. | [Desain dan catatan implementasi](#r-05--desain-ui-final). Detail dan widget dirinci pada R-06 dan R-07. | **Diagram disetujui pemilik, 4 Desember 2026 WIB.** Tata letak Use Case dan pilihan Activity pecahan sudah diterapkan ke master dan gambar Lampiran B. |
| R-06 | §3.6 FR-27/FR-61/AC06, §4.1 Antarmuka, §2.6.3, Lampiran B1 dan B3 | Hapus kartu Asal data, kartu Jejak Audit, dan kolom Tambahan, serta sakelar Transfer antar rekening sendiri dari UI Detail Transaksi. Selaraskan bahasa kebutuhan dan diagram terkait. | [Cakupan dan kriteria penerimaan Detail Transaksi](#r-06--penyederhanaan-detail-transaksi). | **Bahan siap.** Naskah kebutuhan, kriteria uji, dan diagram terkait tersedia. |
| R-07 | §3.10 FR-100/FR-101/FR-102 dan AC10, §4.1 Antarmuka, §2.6.3, Lampiran B1 dan B3 | Tetapkan widget 2×2 hanya menampilkan nama bank dan arus kas bersih dalam kondisi data tersedia. | [Aturan Widget 2×2](#r-07--widget-ringkasan-22). | **Bahan siap.** Naskah kebutuhan widget, kriteria uji, dan diagram terkait tersedia. |
| R-08 | §2.6.3, §3.9 FR-47/FR-48, §4.1, Lampiran B1 dan B3 | Tambahkan layar Status Penghapusan terpisah dengan kuitansi dan pemeriksaan setelah sesi berakhir. | [Naskah dan alur penghapusan](#r-08--status-penghapusan-ruang-kerja). | **Disetujui pemilik, 4 Desember 2026 WIB.** Diagram dan prototipe diperbarui. Integrasi Android mengikuti SRS Lock. |
| R-09 | Sprint 5 | Penyesuaian kontrak dan verifikasi pada perangkat | Lihat rincian R-09 | Status per butir |
| R-11 | FR-27, FR-67–71, FR-79, FR-94 dan widget | Stabilisasi kandidat 1.0.2 | [Uji dan batas penerimaan](../reports/sprints/README.md#kandidat-stabilisasi-v102) | Branch kerja |
| OI-27 | §6.5, FR-61, FR-63, AC06 | Audit pedoman asli | [Matriks D.1–D.10](../architecture/MIGRASI_PEDOMAN.md) | Konfirmasi dosen |

Urutan finalisasi historis: teks Panduan Penggunaan → dokumentasi API setelah backend diterima → desain UI final → masukkan gambar ke panduan → rapikan README kedua repo dan lakukan SRS Lock → pengembangan Mobile. Saat memasukkan ERD, gunakan gambar bersih sesuai template dan letakkan judul serta caption di dokumen. Pertahankan ID diagram dan periksa keterbacaan di hasil Word/PDF sebelum mengunci.

## R-01 · ERD yang disetujui

[Sumber Draw.io, 6 halaman](revisi-assets/erd/finance-mobile-erd.drawio). ERD gabungan mencakup 28 tabel model dan 37 relasi. Relasi lintas domain pada pecahan menggunakan kotak rujukan ke tabel asal. Lengkung kecil pada ERD gabungan menunjukkan persilangan tanpa sambungan.

Untuk lock, nyatakan A2-00 sebagai ERD produk. `gmail_sync_jobs.bank_id` tampil sebagai atribut LK pada A2-00 dan A2-03. Migrasi 035 menetapkan cakupan backfill lewat atribut dan indeks per pemilik, bank, serta bulan. ERD yang disetujui mencatat atribut LK di tabel dan belum menggambar garis khusus ke `user_banks`. Tambahkan `bank_import_sources` sebagai tabel konfigurasi cakupan impor pada B4 Kamus Data, dengan rujukan ke skema fisik 35. Catat bahwa data lama yang tidak memiliki bukti bank asal dapat memiliki `bank_id` kosong.

| ID | Cakupan | Gambar |
|---|---|---|
| A2-00 | Gabungan | [Resolusi penuh](revisi-assets/erd/a2-00.png) |
| A2-01 | Bank dan transaksi | [Resolusi penuh](revisi-assets/erd/a2-01.png) |
| A2-02 | Identitas, sesi, dan privasi | [Resolusi penuh](revisi-assets/erd/a2-02.png) |
| A2-03 | Koneksi Gmail dan impor | [Resolusi penuh](revisi-assets/erd/a2-03.png) |
| A2-04 | Ringkasan, analisis, dan kategori otomatis | [Resolusi penuh](revisi-assets/erd/a2-04.png) |
| A2-05 | Notifikasi Android | [Resolusi penuh](revisi-assets/erd/a2-05.png) |

![ERD gabungan A2-00 Finance Mobile](revisi-assets/erd/a2-00.png)

### Naskah siap sisip untuk B2 dan B4

**B2 Diagram Relasi Entitas.** ERD produk Finance Mobile menunjukkan entitas dan relasi utama yang diperlukan untuk identitas, bank, transaksi, impor Gmail, ringkasan, analisis, dan notifikasi. A2-00 menyatukan lima tampilan per domain. Tanda LK menunjukkan relasi logis. Persilangan bergaris lengkung menunjukkan jalur yang berpotongan. Tabel konfigurasi cakupan impor dijelaskan di B4.

**B4 Kamus Data.** Tambahkan entri berikut pada kelompok Bank dan Impor Gmail.

| Entitas atau atribut | Tipe dan kunci | Arti dan batasan |
|---|---|---|
| `bank_import_sources.id` | TEXT, PK | Pengenal sumber impor. |
| `bank_import_sources.catalog_id` | TEXT, FK ke `bank_catalog.id` | Bank katalog untuk templat impor. |
| `bank_import_sources.method_code` dan `template_version` | TEXT, wajib, bagian UNIQUE bersama `catalog_id` | Metode transaksi dan versi templat yang didukung. |
| `bank_import_sources.sender_domains` | TEXT, JSON array | Daftar domain pengirim yang diterima untuk templat. |
| `bank_import_sources.active` | INTEGER, 0/1 | Status aktivasi sumber. Keaktifan katalog bank dan keaktifan impor merupakan atribut yang berbeda. |
| `bank_import_sources.evidence_ref`, `activated_at` | TEXT, dapat kosong | Rujukan bukti dan waktu aktivasi templat. |
| `bank_import_sources.created_at`, `updated_at` | TEXT | Waktu pembuatan dan pembaruan konfigurasi. |
| `gmail_sync_jobs.bank_id` | TEXT, dapat kosong, relasi logis | Cakupan pekerjaan backfill per bank. Pekerjaan lama seluruh bank menyimpan NULL. Keunikan backfill ditentukan oleh pemilik, bulan, dan cakupan bank. |
| `transactions.bank_id` | TEXT, wajib untuk transaksi manual baru | Bank pemilik transaksi. Catatan lama dapat menyimpan NULL saat bank asal belum bisa diverifikasi. |

Skema 35 mendukung konfigurasi sumber untuk Mandiri QRIS dan BI-FAST, BRI QRIS, transfer dan BI-FAST, serta Jago QRIS dan transfer keluar. Dukungan efektif mengikuti validasi templat, waktu transaksi, nominal, dan arah transaksi.

## R-02 · Panduan Penggunaan Finance Mobile v0.3

Finance Mobile mencatat pemasukan dan pengeluaran serta menampilkan ringkasan per bank. Siapkan akun Google. Jika ingin mengimpor transaksi, siapkan juga Gmail yang menerima notifikasi bank.

Ilustrasi di bawah berasal dari desain Android final yang disetujui, dengan data contoh. Layar izin Google, pemilih widget Android, dan dialog sistem mengikuti tampilan perangkat.

### 1. Daftar dan simpan bank pertama

1. Buka Finance Mobile. Setelah splash screen tampil, pengguna tanpa sesi masuk ke layar autentikasi.
2. Pilih tab **Daftar**, ketuk **Lanjutkan dengan Google**, lalu pilih akun Google Anda.
3. Pada **Pilih bank aktif**, pilih minimal satu bank. Jika bank Anda belum tersedia di katalog, pilih **Bank Lain** dan masukkan namanya. Bank Lain digunakan untuk pencatatan manual.
4. Ketuk **Simpan & Lanjutkan**. Setelah bank tersimpan, tentukan pilihan Gmail pada langkah 3 panduan ini.

<p>
  <img src="revisi-assets/ui/00-splash-screen.png" alt="Splash screen Finance Mobile" width="230">
  <img src="revisi-assets/ui/06-masuk-daftar.png" alt="Tab Daftar dan tombol Lanjutkan dengan Google" width="230">
  <img src="revisi-assets/ui/07-pilih-bank-daftar.png" alt="Pilih bank aktif dan Simpan & Lanjutkan" width="230">
</p>

### 2. Masuk dengan akun terdaftar

1. Pilih tab **Masuk** dan ketuk **Lanjutkan dengan Google**.
2. Pilih akun Google yang telah menyelesaikan pendaftaran. Setelah verifikasi, buka **Ringkasan** dengan bank yang sudah tersimpan.
3. Jika proses dibatalkan atau gagal, coba lagi. Untuk menambah, mengarsipkan, atau memulihkan bank, buka **Pengaturan → Kelola bank**.

<img src="revisi-assets/ui/06-masuk-aktif.png" alt="Tab Masuk aktif dan tombol Lanjutkan dengan Google" width="280">

### 3. Hubungkan atau lewati Gmail

1. Pada layar **Hubungkan Gmail**, ketuk **Hubungkan Gmail** atau pilih **Lewati** untuk melanjutkan dengan pencatatan manual.
2. Jika menghubungkan Gmail, pilih akun yang menerima notifikasi bank, lalu tinjau izin baca di halaman Google. Saat kembali ke aplikasi, periksa status koneksi di **Pengaturan → Akun**.
3. Jika status meminta izin ulang, buka pengaturan akun dan hubungkan kembali Gmail.

Impor mencakup notifikasi **pembayaran QRIS** dan **transfer keluar berhasil** pada bank serta format yang didukung. Pemasukan dicatat manual. Virtual Account, top-up, dana masuk, refund, perpindahan antar-rekening sendiri, dan transaksi gagal atau tertunda berada di luar cakupan impor. Untuk transfer yang memenuhi syarat, pokok dan biaya yang didebit masuk dalam satu nominal pengeluaran.

<img src="revisi-assets/ui/08-hubungkan-gmail.png" alt="Hubungkan Gmail atau Lewati pada akhir pendaftaran" width="280">

### 4. Periksa status sinkronisasi

1. Ketuk ikon status pembaruan, atau buka **Pengaturan → Akun** untuk memeriksa koneksi Gmail.
2. Periksa waktu pembaruan dan pilih **Sinkronkan** jika ingin meminta pembaruan. Anda dapat menutup panel sambil proses berjalan.
3. Buka **Transaksi** dan pilih bank serta periode yang relevan. Jika hasil belum muncul, periksa status sambungan dan periode. Ikuti penautan ulang jika aplikasi meminta izin kembali.

<img src="revisi-assets/ui/11-status-sinkronisasi-bank.png" alt="Akun dan Sinkronisasi dengan tombol Sinkronkan dan Putuskan" width="280">

### 5. Baca Ringkasan per bank

1. Buka **Ringkasan**, pilih bulan melalui panah periode, lalu geser kartu atau gunakan panah pada kartu untuk memilih bank.
2. Baca **Uang keluar**, **Uang masuk**, dan **Arus kas bersih**. Arus kas bersih adalah pemasukan dikurangi pengeluaran. Perbandingan bulan sebelumnya muncul bila datanya sebanding.
3. Periksa **Kategori utama** dan hingga tiga **Transaksi terbaru** di bawah diagram. Ketuk nominal masuk atau keluar untuk membuka daftar dengan filter bank, bulan, dan arah yang sesuai. Ketuk **Lihat semua** untuk membuka daftar transaksi.

<img src="revisi-assets/ui/01-ringkasan.png" alt="Ringkasan berisi kartu bank, diagram kategori, dan tiga transaksi terbaru" width="320">

### 6. Cari dan kelola transaksi

1. Buka **Transaksi**, pilih bank dan periode. Jika ingin meninjau berbagai bank, pilih **Semua bank** pada pemilih bank.
2. Gunakan **Cari transaksi** dan tab **Semua**, **Pengeluaran**, atau **Pemasukan**.
3. Ketuk transaksi untuk melihat nominal, tanggal, dan kategori. Jika tindakan tersedia, ubah kategori atau catatan, lalu ketuk **Simpan**.
4. Untuk menghapus catatan, ketuk **Hapus**, periksa konfirmasi, lalu pilih **Hapus transaksi** atau **Batal**.

<p>
  <img src="revisi-assets/ui/02-transaksi.png" alt="Pencarian, periode, bank, arah, dan daftar transaksi" width="300">
  <img src="revisi-assets/ui/03-detail-transaksi.png" alt="Detail transaksi dengan tindakan edit kategori, Simpan, dan Hapus" width="300">
</p>

### 7. Tambah pemasukan atau pengeluaran manual

1. Dari **Transaksi**, ketuk tombol **+**, lalu pilih **Pemasukan** atau **Pengeluaran**.
2. Pilih bank aktif, isi nominal di atas nol dan tanggal, lalu tambahkan deskripsi bila diperlukan.
3. Ketuk **Simpan transaksi**, lalu periksa catatan pada bank serta bulan yang dipilih.

<img src="revisi-assets/ui/09-tambah-transaksi-manual.png" alt="Formulir transaksi manual dengan pilihan arah, bank, nominal dan tanggal" width="280">

### 8. Kelola kategori

1. Untuk mengganti kategori sebuah transaksi, buka **Detail transaksi**, ketuk ikon edit di baris **Kategori**, pilih kategori, dan simpan jika diminta.
2. Untuk meninjau kategori aplikasi, buka **Pengaturan → Kategori**, lalu buka kategori yang ingin dikelola. Saat menghapus kategori yang sedang dipakai, ikuti pilihan yang ditampilkan sebelum mengonfirmasi.

<img src="revisi-assets/ui/10-kelola-ubah-kategori.png" alt="Daftar kategori dan kategori yang terpilih" width="280">

### 9. Jalankan Analisis AI

1. Buka **Pengaturan**, lalu tinjau izin **Analisis AI**. Izin **Kategorisasi AI** tersedia secara terpisah.
2. Pada tab **Analisis**, pilih bank dan bulan. Ketuk **Jalankan Analisis AI** jika tersedia, lalu tinjau permintaan izin jika muncul.
3. Baca **Insight utama**, **Pengeluaran per kategori**, dan **Temuan ringkas**. Jika hasil bertanda **Kedaluwarsa**, jalankan analisis ulang untuk periode yang masih memiliki data.

<img src="revisi-assets/ui/04-analisis.png" alt="Analisis per bank dan tombol Jalankan Analisis AI" width="280">

### 10. Kelola bank setelah masuk

1. Buka **Pengaturan → Kelola bank**. Tambahkan bank yang diperlukan melalui katalog, atau buat nama kustom melalui **Bank Lain**.
2. Buka bank untuk melihat tindakan yang tersedia. Nama Bank Lain dapat disunting. Sisakan minimal satu bank aktif saat mengarsipkan bank.
3. Gunakan daftar arsip untuk memulihkan bank. Pengarsipan mempertahankan riwayat transaksi.

Layar **Akun & Sinkronisasi** pada bagian 4 memperlihatkan contoh daftar bank dan tindakan **Arsipkan**.

### 11. Atur notifikasi dan widget Android

1. Pada **Pengaturan → Akses Aplikasi**, aktifkan **Notifikasi transaksi baru**. Izinkan notifikasi di Android ketika diminta, atau buka **Pengaturan sistem** dari layar yang sama.
2. Saat notifikasi transaksi baru tampil, ketuk untuk membuka **Transaksi**. Jika sesi berakhir, masuk kembali ketika diminta.
3. Untuk widget, tambahkan widget **Finance Mobile** melalui pemilih widget di layar utama Android, pilih bank, lalu simpan. Pada ukuran **2×2**, widget menampilkan **nama bank** dan **arus kas bersih**. Ketuk widget untuk membuka Ringkasan bank tersebut.

<p>
  <img src="revisi-assets/ui/05-pengaturan.png" alt="Pengaturan notifikasi, izin AI, bank, kategori, widget, privasi, dan Keluar" width="300">
  <img src="revisi-assets/ui/12-widget-ringkasan.png" alt="Contoh widget Ringkasan berukuran 4×2 dan 2×2" width="300">
</p>

### 12. Kelola privasi dan koneksi Gmail

- **Tinjau izin.** Buka **Pengaturan** untuk memeriksa izin AI, notifikasi, dan status Gmail. Status Gmail tersedia pada **Akun & Sinkronisasi**.
- **Putuskan Gmail.** Buka **Akun & Sinkronisasi**, ketuk **Putuskan**, dan konfirmasi. Pembacaan email berikutnya berhenti. Pencatatan manual tetap tersedia.
- **Hapus ruang kerja.** Buka **Pengaturan → Hapus semua data**, tinjau data yang terdampak dan masa simpan cadangan, ketik **HAPUS**, lalu pilih **Verifikasi & Hapus Ruang Kerja**. Gunakan akun Google yang sama saat verifikasi ulang. Setelah permintaan diterima, buka layar **Status Penghapusan**. Simpan kuitansi secara privat. Gunakan **Periksa Status** untuk mengetahui apakah permintaan masih diproses atau sudah selesai, termasuk setelah sesi berakhir.

<p>
  <img src="revisi-assets/ui/13-konfirmasi-hapus-ruang-kerja.png" alt="Konfirmasi Hapus Ruang Kerja dan tombol verifikasi Google" width="280">
  <img src="revisi-assets/ui/14-status-penghapusan.png" alt="Layar Status Penghapusan dan kuitansi untuk memeriksa status" width="280">
</p>

### 13. Keluar dari Finance Mobile

1. Buka **Pengaturan**, gulir ke bawah, lalu ketuk **Keluar**. Jika konfirmasi tampil, pilih **Keluar** untuk mengakhiri sesi perangkat.
2. Saat kembali, pilih **Masuk** dan lanjutkan dengan akun Google yang sama.

Tombol **Keluar** tampak pada ilustrasi Pengaturan di bagian 11. Tampilan setelah sesi berakhir mengacu pada layar autentikasi di bagian 2.


## R-03 · Dokumentasi API Swagger

### Status rilis dan bukti penerimaan

| Pemeriksaan | Hasil |
|---|---|
| Commit bersih di `main` | [`4d025dc`](https://github.com/NDI05/0037-API-FinancialMobile/commit/4d025dcbeb7d4bca082b399b4817322da8200e1b). Memuat perbaikan DELTA `1327d8c` dan koreksi kontrak putus koneksi Gmail. |
| CI rilis | [Backend run 47339143215](https://github.com/NDI05/0037-API-FinancialMobile/actions/runs/47339143215) lulus. |
| Deploy UAT | [Deploy run 47339143111](https://github.com/NDI05/0037-API-FinancialMobile/actions/runs/47339143111) lulus. Build merekam commit rilis dan `vcs.modified=false`. |
| Binary terpasang | SHA-256 `c6739d29…e72b`. Cocok dengan binary hasil build CI deploy. |
| OpenAPI host | SHA-256 `e5ef937b0ddf84a26ed229ac3fadf25cf0b76daf04a7e44d25234d3625df2b34`. Cocok dengan OpenAPI pada commit rilis. |
| Verifikasi pascadeploy | `GET /healthz`, `GET /readyz`, `GET /docs`, dan `GET /openapi.json` merespons HTTP 200. Rilis tidak menambah migrasi. |
| Penerimaan fungsi pada pengujian sebelumnya | DELTA dari email asli dan FCM host lulus verifikasi data/delivery lead dan QA. AC11/FR-106 lulus berdasarkan uji perangkat oleh lead yang ditinjau QA. Uji ulang UI independen belum dijalankan. |

[Kontrak API rilis](https://github.com/NDI05/0037-API-FinancialMobile/blob/4d025dcbeb7d4bca082b399b4817322da8200e1b/docs/specifications/contracts/FINANCE_MOBILE_V03_OPENAPI.md) · [OpenAPI rilis](https://github.com/NDI05/0037-API-FinancialMobile/blob/4d025dcbeb7d4bca082b399b4817322da8200e1b/internal/httpapi/openapi.json) · [Bukti QA penerimaan UAT](https://github.com/NDI05/0037-API-FinancialMobile/blob/4d025dcbeb7d4bca082b399b4817322da8200e1b/docs/reports/evidence/QA_RELEASE_READINESS_2026-12-04.md#142-status-gate)

**Jejak perbaikan.** `1327d8c` memperbaiki pembacaan ID pesan pada riwayat Gmail serta label Jam dalam templat Mandiri Livin. Uji sebelumnya memulihkan tiga transaksi, membuktikan impor email baru tepat sekali dan replay tanpa transaksi tambahan, serta memverifikasi empat delivery FCM. Bukti tersebut berasal dari pengujian operasional yang dicatat QA. Pada deploy commit bersih, pemeriksaan mencakup suite Go, asal binary, checksum, endpoint publik dan hash kontrak.

**Dampak antarmuka.** R-05, R-06, dan R-07 memakai mekanisme sesi, detail transaksi, dan ringkasan per bank yang sudah tersedia. Perubahan desain tersebut tidak menambah endpoint atau migrasi.

### Naskah siap sisip untuk §2.6.2 dan lampiran API

#### Identitas layanan

Finance Mobile v0.3 menggunakan API REST berbasis HTTPS dan JSON. Android memakai API untuk autentikasi Google, konfigurasi bank, transaksi, ringkasan, analisis, izin pengguna, sinkronisasi Gmail, dan notifikasi. Akses ke data pengguna mengikuti identitas pemilik dalam sesi Finance Mobile.

| Item | Nilai |
|---|---|
| Lingkungan rujukan | UAT |
| URL dasar | https://pam-70-153-86-163.sslip.io |
| Swagger UI | [Dokumentasi interaktif UAT](https://pam-70-153-86-163.sslip.io/docs) |
| Spesifikasi mesin | [OpenAPI JSON UAT](https://pam-70-153-86-163.sslip.io/openapi.json), OpenAPI 3.0.3, API 0.3.0 |
| Cakupan OpenAPI | 48 path dan 61 operasi terdokumentasi, termasuk operasi internal dan khusus development. |
| Pemeriksaan layanan | `GET /healthz` untuk liveness dan `GET /readyz` untuk readiness. |

![Swagger UAT Finance Mobile menampilkan versi API dan kelompok endpoint Health](revisi-assets/api/swagger-uat.png)

*Gambar API-01. Swagger UI Finance Mobile v0.3 pada host UAT.*

#### Autentikasi, otorisasi, dan sesi

1. Panggil `GET /v1/auth/google/nonce`. Gunakan nonce bersama permintaan kredensial Google.
2. Kirim ID token Google dan nonce ke `POST /v1/auth/google`. Pakai access token Finance Mobile dari respons pada operasi terlindungi.
3. Jika respons memuat `registrationRequired: true` dan `sessionScope: onboarding`, ambil katalog dan simpan minimal satu bank melalui `POST /v1/onboarding/complete`. Operasi terlindungi di luar cakupan onboarding mengembalikan `403 onboarding_required`.
4. Pakai access token baru dengan cakupan `full` setelah onboarding. Akun yang sudah selesai mendaftar menerima sesi penuh saat masuk. Pilihan Gmail memakai alur otorisasi tersendiri.
5. Kirim `Authorization: Bearer <accessToken>` pada rute terlindungi. Access token berlaku 900 detik secara default. Refresh token berlaku 30 hari secara default dan dirotasi melalui `POST /v1/sessions/refresh`. Akhiri sesi melalui `DELETE /v1/sessions`.

#### Operasi aplikasi

| Area | Metode dan path | Cara penggunaan |
|---|---|---|
| Profil | `GET /v1/me` | Baca status akun dan pendaftaran pengguna yang terautentikasi. |
| Katalog dan bank | `GET /v1/banks/catalog`, `GET/POST /v1/me/banks`, `PATCH /v1/me/banks/{bankId}` | Katalog memakai `catalogId`. Transaksi dan Ringkasan memakai `bankId` milik pemilik. Ubah nama bank kustom, arsipkan, dan pulihkan sesuai aturan. Sisakan satu bank aktif. |
| Onboarding | `GET /v1/onboarding/status`, `POST /v1/onboarding/complete` | Pilih minimal satu bank katalog atau Bank Lain. Pilihan `gmailChoice` merupakan petunjuk alur UI. Izin baca Gmail diperoleh lewat OAuth tersendiri. |
| Transaksi | `GET/POST /v1/transactions`, `GET/PATCH/DELETE /v1/transactions/{id}` | Gunakan bulan `YYYY-MM`, serta filter bank, kategori, arah, sumber, dan pencarian `q` bila diperlukan. Gunakan `limit` dan `cursor` untuk melanjutkan daftar. |
| Kategori | `GET/POST /v1/categories`, `GET/PATCH/DELETE /v1/categories/{id}` | Kelola kategori dalam cakupan pemilik. Ikuti aturan referensi transaksi saat menghapus kategori yang masih dipakai. |
| Ringkasan | `GET /v1/summaries/{monthID}?bankId={bankId}` | Baca nominal masuk, keluar, bersih, pembanding, status cakupan dan revisi data. Widget menggunakan sumber yang sama. Ukuran 2×2 menyajikan nama bank dan nilai bersih. |
| Analisis | `POST /v1/analyses`, `GET /v1/analyses/{monthID}` | Kirim `Idempotency-Key`, `monthId`, `inputRevision`, dan `payload`. Untuk analisis bank tertentu, kirim `bankId`. Pemrosesan memerlukan izin sesuai tujuan. |
| Izin | `GET/POST /v1/consents` | Baca atau catat keputusan izin per tujuan sesuai versi pemberitahuan. |
| Gmail | `POST /v1/gmail/connect/start`, `GET /v1/gmail/connect/callback`, `GET /v1/gmail/status`, `POST /v1/gmail/sync`, `POST /v1/gmail/disconnect` | Buka persetujuan Google melalui browser dengan cakupan `gmail.readonly`. Sinkronisasi mengembalikan `202` saat antrean diterima. Periksa status untuk mengetahui hasil atau kebutuhan izin ulang. |
| Notifikasi | `GET/PUT /v1/me/notification-preferences`, `GET/POST /v1/me/devices`, `DELETE /v1/me/devices/{deviceId}` | Simpan preferensi, daftarkan perangkat, atau cabut perangkat. Android juga memerlukan izin notifikasi sistem. |
| Retensi dan penghapusan | `GET /v1/retention`, `POST /v1/deletion-requests`, `GET /v1/deletion-requests/{id}`, `GET /v1/deletion-receipts/{token}` | Penghapusan membutuhkan autentikasi ulang Google yang sesuai dan konfirmasi eksplisit. `202` menyatakan permintaan diterima. Baca `state` dan waktu selesai untuk mengetahui hasil. |

Operasi internal, contoh payload lengkap, parameter opsional, dan skema respons tersedia di OpenAPI. Endpoint autentikasi email dan kata sandi hanya berlaku pada lingkungan development yang mengaktifkannya.

#### Contoh permintaan Android

Contoh berikut memakai ID sintetis. Gunakan token sesi dan bank aktif milik akun uji serta tanggal transaksi yang valid.

```http
POST /v1/transactions HTTP/1.1
Authorization: Bearer <accessToken>
Idempotency-Key: <kunci-unik-klien>
Content-Type: application/json

{
  "source": "MANUAL",
  "direction": "CREDIT",
  "bankId": "ub_synthetic",
  "amountMinor": 5500000,
  "currency": "IDR",
  "eventAt": "2026-12-02T10:00:00+07:00",
  "description": "Pemasukan contoh"
}
```

`amountMinor: 5500000` setara dengan **Rp55.000**. Simpan pertama mengembalikan `201`. Pengulangan dengan kunci dan payload yang sama mengembalikan `200` dan header `Idempotency-Replayed: true`. Untuk perubahan, gunakan revisi transaksi terkini sesuai kontrak `If-Match`. Pada penghapusan transaksi, `revision` dapat digunakan untuk pemeriksaan konflik. Nominal transfer yang memenuhi syarat mencakup pokok dan biaya yang didebit satu kali.

```http
GET /v1/summaries/2026-12?bankId=ub_synthetic HTTP/1.1
Authorization: Bearer <accessToken>
```

Layar Ringkasan dan daftar transaksi membawa bank serta bulan yang sama. Ketukan nominal juga membawa arah melalui filter `direction` pada daftar.

#### Respons, kesalahan, dan cakupan impor

| Status | Tindakan klien |
|---|---|
| `200`, `201`, `204` | Gunakan respons sesuai operasi dan perbarui keadaan layar setelah berhasil. |
| `202` | Tampilkan permintaan diterima dan baca status pekerjaan atau permintaan sebelum menyatakan proses selesai. |
| `400` | Perbaiki input. Contoh `onboarding_bank_required` dan `bank_required`. |
| `401`, `403` | Pulihkan sesi atau arahkan ke langkah onboarding atau izin yang sesuai dengan kode galat. |
| `404` | Tampilkan keadaan data tidak tersedia. |
| `409` | Periksa konflik revisi, idempotensi, operasi yang sedang berjalan, atau aturan bank aktif terakhir. |
| `429`, `503` | Hormati pembatasan layanan. Tawarkan percobaan ulang jika kontrak dan `retryable` mengizinkan. |

Kesalahan terdokumentasi menggunakan `code`, `message`, `retryable`, dan `correlationId` bila tersedia. Jangan masukkan access token, refresh token, atau data Gmail ke laporan pengguna.

Impor Gmail mencakup QRIS dan transfer keluar berhasil dari templat tervalidasi. Mandiri mencakup QRIS dan BI-FAST. BRI mencakup QRIS, transfer sesama BRI, serta transfer antarbank pada format yang didukung. Jago mencakup QRIS dan transfer keluar pada format yang tervalidasi. Pemasukan dicatat manual. Email dengan waktu atau atribut wajib yang belum bisa dipastikan tetap ditahan. Bukti UAT mencatat 46 QRIS dan 3 transfer Jago yang tertahan. Notifikasi hanya dibuat ketika transaksi DELTA yang memenuhi syarat berhasil disimpan.

### Katalog request dan response per operasi API

Katalog berikut mengikuti [OpenAPI publikasi](https://github.com/NDI05/0037-API-FinancialMobile/blob/de2567b323f636b4eabc69eedb0f77a40564913d/internal/httpapi/openapi.json) yang diverifikasi terhadap handler backend rilis `4d025dc`. Untuk setiap operasi, tabel mencantumkan parameter, header dan body yang dideklarasikan serta seluruh status HTTP di kontrak. Skema bersama dirujuk ke tabel field di bawah. Field tanpa label wajib tidak termasuk dalam daftar `required` OpenAPI. Validasi domain dapat tetap mewajibkannya pada kondisi tertentu (contohnya bank aktif untuk transaksi manual).

Catatan implementasi berasal dari pemeriksaan handler Go pada rilis `4d025dc`. Catatan menjelaskan batas pemakaian dan validasi domain. Status di tabel adalah status terdokumentasi. Middleware atau kegagalan dependensi dapat menambah respons umum.

#### Kesiapan layanan

##### 01. GET `/healthz`

Periksa proses API hidup.

**Akses.** Sesi Bearer Finance Mobile tidak diperlukan. Ikuti parameter atau body operasi.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`status` — teks — contoh `"ok"` |

**Catatan implementasi.** Handler juga mengembalikan uptimeSeconds (bilangan bulat). Nilai saat ini tetap 0 dan bukan pengukuran durasi proses.

##### 02. GET `/readyz`

Periksa kesiapan layanan dan akses database.

**Akses.** Sesi Bearer Finance Mobile tidak diperlukan. Ikuti parameter atau body operasi.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`status` — teks — contoh `"ready"` |
| 503 | Fitur atau penyedia layanan belum tersedia. | `application/json` · [Error](#api-schema-error) |

**Catatan implementasi.** Ketika database gagal dijangkau, handler mengembalikan kode database_unavailable pada HTTP 503.

#### Akun dan sesi

##### 03. POST `/v1/accounts`

Buat akun melalui jalur kata sandi ketika profil development mengizinkannya.

**Akses.** Khusus profil development dengan autentikasi kata sandi diaktifkan.

**Body request wajib.** `application/json` · objek JSON.<br>`email` — teks — format `email`, contoh `"synthetic@example.test"` (wajib)<br>`password` — teks — format `password` (wajib)<br>`displayName` — teks — contoh `"Synthetic User"` (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [AuthSession](#api-schema-authsession) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 404 | Tidak ditemukan jika `AUTH_PASSWORD_ENABLED=false` pada profil rilis. | Body tidak dirinci di OpenAPI. |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

##### 04. POST `/v1/sessions`

Mulai sesi kata sandi pada profil development yang mengizinkannya.

**Akses.** Khusus profil development dengan autentikasi kata sandi diaktifkan.

**Body request wajib.** `application/json` · objek JSON.<br>`email` — teks — format `email` (wajib)<br>`password` — teks — format `password` (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [AuthSession](#api-schema-authsession) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |
| 404 | Tidak ditemukan jika `AUTH_PASSWORD_ENABLED=false` pada profil rilis. | Body tidak dirinci di OpenAPI. |
| 429 | Batas frekuensi atau biaya tercapai. | `application/json` · [Error](#api-schema-error) |

##### 05. DELETE `/v1/sessions`

Cabut sesi pengguna.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 204 | Berhasil tanpa body | Tanpa body. |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |

##### 06. POST `/v1/sessions/refresh`

Rotasi refresh token dan terbitkan access token baru.

**Akses.** Sesi Bearer Finance Mobile tidak diperlukan. Ikuti parameter atau body operasi.

**Body request wajib.** `application/json` · objek JSON.<br>`refreshToken` — teks (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [AuthSession](#api-schema-authsession) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |

##### 07. GET `/v1/auth/google/nonce`

Ambil nonce untuk autentikasi Google.

**Akses.** Sesi Bearer Finance Mobile tidak diperlukan. Ikuti parameter atau body operasi.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`nonce` — teks<br>`expiresAt` — teks — format `date-time`<br>`expiresInSeconds` — bilangan bulat — contoh `600` |
| 503 | Fitur atau penyedia layanan belum tersedia. | `application/json` · [Error](#api-schema-error) |

##### 08. POST `/v1/auth/google`

Tukar kredensial Google dengan sesi Finance Mobile. Respons memuat status pendaftaran dan cakupan sesi.

**Akses.** Sesi Bearer Finance Mobile tidak diperlukan. Ikuti parameter atau body operasi.

**Body request wajib.** `application/json` · objek JSON.<br>`idToken` — teks (wajib)<br>`nonce` — teks (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [AuthSession](#api-schema-authsession) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |
| 403 | Akses ditolak · `account_inactive`, `google_email_unverified` | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik · `google_identity_conflict`, `google_identity_not_linked` | `application/json` · [Error](#api-schema-error) |
| 429 | Batas frekuensi atau biaya tercapai. | `application/json` · [Error](#api-schema-error) |
| 503 | Fitur atau penyedia layanan belum tersedia. | `application/json` · [Error](#api-schema-error) |

##### 09. POST `/v1/auth/google/link`

Tautkan identitas Google ke akun yang sedang aktif, sesuai aturan verifikasi.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · objek JSON.<br>`idToken` — teks (wajib)<br>`nonce` — teks (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`linked` — boolean — contoh `true`<br>`googleLinked` — boolean — contoh `true` |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |
| 403 | Akses ditolak · `account_inactive` | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

##### 10. GET `/v1/me`

Baca profil, cakupan sesi dan status akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Me](#api-schema-me) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |

##### 11. GET `/v1/fingerprint-key`

Ambil versi dan material sidik transaksi untuk klien yang berhak. Nilai kunci tidak dicantumkan sebagai contoh.

**Akses.** Sesi Bearer Finance Mobile.

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [FingerprintKey](#api-schema-fingerprintkey) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |

#### Bank

##### 12. GET `/v1/banks/catalog`

Baca atau cari katalog bank.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `q` | query | Opsional | teks — panjang maksimum `120` |
| `limit` | query | Opsional | bilangan bulat — bawaan `50`, minimum `1`, maksimum `100` |
| `cursor` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [CatalogPage](#api-schema-catalogpage) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |

##### 13. GET `/v1/me/banks`

Baca bank milik akun, termasuk opsi arsip bila diminta.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `includeArchived` | query | Opsional | boolean — bawaan `false` |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [BankPage](#api-schema-bankpage) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |

##### 14. POST `/v1/me/banks`

Simpan bank katalog atau bank dengan nama kustom.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · objek JSON.<br>`catalogId` — teks — contoh `"bank_mandiri"`<br>`customName` — teks — panjang maksimum `80`

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [Bank](#api-schema-bank) |
| 200 | Berhasil | `application/json` · [Bank](#api-schema-bank) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |

##### 15. PATCH `/v1/me/banks/{bankId}`

Ubah nama bank kustom, arsipkan, atau pulihkan bank. Minimal satu bank tetap aktif.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `bankId` | path | Ya | teks |

**Body request wajib.** `application/json` · objek JSON.<br>`customName` — teks<br>`archived` — boolean

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Bank](#api-schema-bank) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

#### Notifikasi dan perangkat

##### 16. GET `/v1/me/notification-preferences`

Baca preferensi notifikasi akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [NotificationPreferences](#api-schema-notificationpreferences) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 17. PUT `/v1/me/notification-preferences`

Simpan keputusan notifikasi akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · objek JSON.<br>`enabled` — boolean (wajib)<br>`noticeVersion` — teks — panjang maksimum `64`

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [NotificationPreferences](#api-schema-notificationpreferences) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 18. GET `/v1/me/devices`

Baca registrasi perangkat akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [DevicePage](#api-schema-devicepage) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 19. POST `/v1/me/devices`

Daftarkan instalasi Android dan token pengiriman milik akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · objek JSON.<br>`installId` — teks — panjang maksimum `128`, contoh `"install-synthetic-1"` (wajib)<br>`platform` — teks — nilai `"ANDROID"` (wajib)<br>`pushToken` — teks — panjang maksimum `4096`

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [Device](#api-schema-device) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 20. DELETE `/v1/me/devices/{deviceId}`

Cabut registrasi perangkat.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `deviceId` | path | Ya | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 204 | Berhasil tanpa body | Tanpa body. |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

#### Pendaftaran awal

##### 21. GET `/v1/onboarding/status`

Baca status pendaftaran dan bank yang sudah tersimpan.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [OnboardingStatus](#api-schema-onboardingstatus) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |

##### 22. POST `/v1/onboarding/complete`

Simpan minimal satu bank dan tingkatkan cakupan sesi menjadi penuh.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · [OnboardingCompleteRequest](#api-schema-onboardingcompleterequest)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [OnboardingCompleteResponse](#api-schema-onboardingcompleteresponse) |
| 400 | Permintaan tidak valid | `application/json` · [Error](#api-schema-error) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

#### Keputusan izin

##### 23. GET `/v1/consents`

Baca catatan keputusan izin akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [ConsentList](#api-schema-consentlist) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 24. POST `/v1/consents`

Catat keputusan izin versi tertentu.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · objek JSON.<br>`purpose` — teks — nilai `"GMAIL_READ"`, `"AI_PROCESSING"`, `"AI_CATEGORIZATION"` (wajib)<br>`decision` — teks — nilai `"GRANTED"`, `"DECLINED"`, `"WITHDRAWN"` (wajib)<br>`noticeVersion` — teks — panjang maksimum `32` (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [Consent](#api-schema-consent) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

#### Kategori

##### 25. GET `/v1/categories`

Baca atau cari kategori akun.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `q` | query | Opsional | teks — panjang maksimum `120` |
| `kind` | query | Opsional | teks — nilai `"INCOME"`, `"EXPENSE"`, `"TRANSFER"`, `"UNCATEGORIZED"` |
| `limit` | query | Opsional | bilangan bulat — bawaan `50`, minimum `1`, maksimum `100` |
| `cursor` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [CategoryPage](#api-schema-categorypage) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 26. POST `/v1/categories`

Buat kategori kustom.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · [CategoryWrite](#api-schema-categorywrite)

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [Category](#api-schema-category) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 27. GET `/v1/categories/{id}`

Baca satu kategori.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Category](#api-schema-category) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

##### 28. PATCH `/v1/categories/{id}`

Perbarui kategori yang dapat disunting.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |
| `If-Match` | header | Opsional | teks |

**Body request wajib.** `application/json` · [CategoryWrite](#api-schema-categorywrite)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Category](#api-schema-category) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

##### 29. DELETE `/v1/categories/{id}`

Hapus kategori sesuai aturan referensi transaksi.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |
| `reassignTo` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 204 | Berhasil tanpa body | Tanpa body. |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

#### Transaksi

##### 30. GET `/v1/transactions`

Baca transaksi per bulan dengan filter dan paginasi.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `month` | query | Ya | teks — pola `^[0-9]{4}-(0[1-9]&#124;1[0-2])$` |
| `bankId` | query | Opsional | teks |
| `categoryId` | query | Opsional | teks |
| `direction` | query | Opsional | teks — nilai `"CREDIT"`, `"DEBIT"` |
| `source` | query | Opsional | teks — nilai `"MANUAL"`, `"EMAIL"` |
| `q` | query | Opsional | teks — panjang maksimum `120` |
| `limit` | query | Opsional | bilangan bulat — bawaan `50`, minimum `1`, maksimum `100` |
| `cursor` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [TransactionPage](#api-schema-transactionpage)<br>Contoh kontrak `{"items":[{"id":"tx_synthetic","bankId":"ub_synthetic","methodCode":"QRIS","direction":"DEBIT","amountMinor":55000,"currency":"IDR","eventAt":"2026-11-10T04:00:00Z","monthId":"2026-11"}],"nextCursor":null,"search":{"scanned":1,"truncated":false}}` |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 31. POST `/v1/transactions`

Simpan transaksi manual dengan bank aktif dan kunci idempotensi.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `Idempotency-Key` | header | Ya | teks — panjang minimum `1`, panjang maksimum `200` |

**Body request wajib.** `application/json` · [TransactionCreate](#api-schema-transactioncreate)<br>Contoh kontrak `{"direction":"DEBIT","amountMinor":55000,"currency":"IDR","eventAt":"2026-11-10T04:00:00Z","bankId":"ub_synthetic","methodCode":"QRIS","description":"Synthetic QRIS"}`

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` · [Transaction](#api-schema-transaction) |
| 200 | Berhasil | `application/json` · [Transaction](#api-schema-transaction) |
| 400 | Permintaan tidak valid · `bank_required`, `invalid_bank_selection`, `invalid_method_code` | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

**Header hasil.** `Idempotency-Replayed` bernilai `true` saat permintaan yang sama digunakan kembali.

##### 32. GET `/v1/transactions/{id}`

Baca detail transaksi sesuai pemilik.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Transaction](#api-schema-transaction) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

##### 33. PATCH `/v1/transactions/{id}`

Ubah atribut yang diizinkan berdasarkan revisi transaksi.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |
| `If-Match` | header | Opsional | teks |

**Body request wajib.** `application/json` · [TransactionPatch](#api-schema-transactionpatch)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Transaction](#api-schema-transaction) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

##### 34. DELETE `/v1/transactions/{id}`

Hapus transaksi dalam cakupan pemilik.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |
| `revision` | query | Opsional | bilangan bulat |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 204 | Berhasil tanpa body | Tanpa body. |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

#### Ringkasan

##### 35. GET `/v1/summaries/{monthID}`

Baca ringkasan bulanan beserta pembanding. Pilih bank dengan bankId.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `monthID` | path | Ya | teks — pola `^[0-9]{4}-(0[1-9]&#124;1[0-2])$` |
| `bankId` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Summary](#api-schema-summary)<br>Contoh kontrak `{"monthId":"2026-11","bankId":"ub_synthetic","inputRevision":3,"coverage":"PARTIAL","grossOutflowMinor":100000,"transactionCount":1,"previousMonth":{"monthId":"2026-10","classifiedExpenseMinor":25000,"transactionCount":1},"freshness":"CURRENT"}` |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |

##### 36. PUT `/v1/summaries/{monthID}`

Simpan muatan ringkasan klien untuk cakupan dan revisi yang sesuai.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `monthID` | path | Ya | teks — pola `^[0-9]{4}-(0[1-9]&#124;1[0-2])$` |
| `bankId` | query | Opsional | teks |

**Body request wajib.** `application/json` · objek JSON.<br>`inputRevision` — bilangan bulat — minimum `0` (wajib)<br>`payload` — objek JSON (wajib)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`monthId` — teks<br>`bankId` — teks — dapat bernilai `null`<br>`inputRevision` — bilangan bulat<br>`coverage` — teks<br>`updatedAt` — teks — format `date-time` |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

#### Pekerjaan impor

##### 37. POST `/v1/import-jobs`

Buat pekerjaan impor pada jalur impor yang sudah ada.

**Akses.** Sesi Bearer Finance Mobile.

**Body request wajib.** `application/json` [ImportJobCreate](#api-schema-importjobcreate).

| HTTP | Makna | Response body |
|---|---|---|
| 201 | Dibuat | `application/json` [ImportJobResult](#api-schema-importjobresult) |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 409 | Konflik keadaan | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Memerlukan izin GMAIL_READ dan bulan dalam batas retensi.

##### 38. GET `/v1/import-jobs/{id}`

Baca keadaan satu pekerjaan impor.

**Akses.** Sesi Bearer Finance Mobile.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [ImportJobResult](#api-schema-importjobresult) |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

##### 39. PATCH `/v1/import-jobs/{id}`

Tutup pekerjaan impor dengan keadaan akhir.

**Akses.** Sesi Bearer Finance Mobile.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request wajib.** `application/json` [ImportJobFinalize](#api-schema-importjobfinalize).

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [ImportJobResult](#api-schema-importjobresult) |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `application/json` [Error](#api-schema-error) |
| 409 | Konflik keadaan | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Gunakan keadaan akhir yang diizinkan pada skema ImportJobFinalize.

##### 40. POST `/v1/import-jobs/{id}/batches`

Kirim sekumpulan kandidat pada pekerjaan impor.

**Akses.** Sesi Bearer Finance Mobile.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request wajib.** `application/json` [ImportBatchRequest](#api-schema-importbatchrequest).

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [ImportBatchResult](#api-schema-importbatchresult) |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `application/json` [Error](#api-schema-error) |
| 409 | Konflik keadaan | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Header respons.** `200` menyertakan header `Idempotency-Replayed` (teks — nilai `true`, `false`).

**Catatan implementasi.** Kandidat PARSED memerlukan arah, nominal, waktu RFC 3339, dan versi parser. Kandidat UNRESOLVED memerlukan kode alasan. Pemutaran ulang batch memakai kembali batchKey dan body yang sama.

#### Pekerjaan kategorisasi

##### 41. POST `/v1/category-jobs`

Jalankan klasifikasi pada transaksi yang memenuhi syarat.

**Akses.** Sesi Bearer Finance Mobile.

**Body request wajib.** `application/json` [CategoryJobsRequest](#api-schema-categoryjobsrequest).

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [CategoryJobsResult](#api-schema-categoryjobsresult) |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `application/json` [Error](#api-schema-error) |
| 429 | Batas frekuensi, biaya atau cooldown tercapai | `application/json` [CategoryJobsBudgetError](#api-schema-categoryjobsbudgeterror) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Periksa izin AI_CATEGORIZATION dan kepemilikan transaksi. Respons tiap job memuat revisi yang menjadi dasar klasifikasi.

##### 42. GET `/v1/category-jobs/{id}`

Baca hasil pekerjaan kategori.

**Akses.** Sesi Bearer Finance Mobile.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [CategoryJobResult](#api-schema-categoryjobresult) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

##### 43. POST `/v1/category-jobs/enqueue`

Masukkan transaksi yang layak ke antrean kategori.

**Akses.** Sesi Bearer Finance Mobile.

**Body request wajib.** `application/json` [CategoryEnqueueRequest](#api-schema-categoryenqueuerequest).

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [CategoryQueueResult](#api-schema-categoryqueueresult) |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Tidak memanggil penyedia langsung. ID berulang diabaikan. Respons menunjukkan jumlah antrean, hasil cache, dan pekerjaan tersisa.

##### 44. POST `/v1/category-jobs/drain`

Proses pekerjaan kategori yang telah jatuh tempo.

**Akses.** Sesi Bearer Finance Mobile.

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [CategoryDrainResult](#api-schema-categorydrainresult) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Respons memuat state, jumlah diproses dan pending. nextDueAt atau jobs hanya ditambahkan ketika tersedia.

#### Analisis

##### 45. POST `/v1/analyses`

Hasilkan analisis dengan idempotensi, izin dan revisi masukan yang sah.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `Idempotency-Key` | header | Ya | teks — panjang minimum `1`, panjang maksimum `200` |

**Body request wajib.** `application/json` · [AnalysisRequest](#api-schema-analysisrequest)

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Analysis](#api-schema-analysis) |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 403 | Sesi masih berada pada cakupan onboarding. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |
| 429 | Batas frekuensi atau biaya tercapai. | `application/json` · [Error](#api-schema-error) |

##### 46. GET `/v1/analyses/{monthID}`

Baca analisis tersimpan pada periode dan cakupan bank yang diminta.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `monthID` | path | Ya | teks — pola `^[0-9]{4}-(0[1-9]&#124;1[0-2])$` |
| `bankId` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [Analysis](#api-schema-analysis) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

#### Penghapusan ruang kerja

##### 47. POST `/v1/deletion-requests`

Ajukan penghapusan setelah konfirmasi eksplisit dan autentikasi ulang.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request wajib.** `application/json` · objek JSON.<br>`confirmation` — teks — nilai `"DELETE_WORKSPACE"` (wajib)<br>`password` — teks — format `password`<br>`googleIdToken` — teks<br>`googleNonce` — teks

| HTTP | Makna | Response body |
|---|---|---|
| 202 | Diterima untuk diproses | `application/json` · [DeletionRequest](#api-schema-deletionrequest) |
| 400 | Permintaan tidak valid · `confirmation_required`, `reauth_required` | `application/json` · [Error](#api-schema-error) |
| 403 | Akses ditolak · `reauth_failed` | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

##### 48. GET `/v1/deletion-requests/{id}`

Baca status permintaan penghapusan milik akun.

**Akses.** `Authorization: Bearer <accessToken>`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `id` | path | Ya | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [DeletionRequest](#api-schema-deletionrequest) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

##### 49. GET `/v1/deletion-receipts/{token}`

Baca kuitansi dari token kuitansi.

**Akses.** Token kuitansi pada path.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `token` | path | Ya | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · [DeletionRequest](#api-schema-deletionrequest) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

#### Gmail

##### 50. POST `/v1/gmail/connect/start`

Buat URL persetujuan Google untuk koneksi Gmail.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request opsional.** `application/json` · objek JSON.<br>`reconnect` — boolean — bawaan `false`<br>`browser` — boolean — bawaan `false`

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`authorization_url` — teks<br>`expires_at` — teks — format `date-time` |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |
| 503 | Fitur atau penyedia layanan belum tersedia. | `application/json` · [Error](#api-schema-error) |

##### 51. GET `/v1/gmail/connect/callback`

Selesaikan OAuth Gmail melalui callback browser.

**Akses.** Sesi Bearer Finance Mobile tidak diperlukan. Ikuti parameter atau body operasi.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `code` | query | Opsional | teks |
| `state` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `text/html` · teks |
| 302 | Pengalihan | Header `Location` untuk pengalihan. |
| 400 | Permintaan tidak valid | `text/html` · teks |

**Catatan implementasi.** Respons 302 mengarahkan browser melalui header `Location`. Mode browser memakai HTML 200 atau 400.

##### 52. GET `/v1/gmail/connect/dev/authorize`

Tampilkan persetujuan Gmail sintetis pada profil pengujian yang mendukungnya.

**Akses.** Tidak memakai sesi Bearer Finance Mobile.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `state` | query | Ya | teks — panjang minimal `1` |

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `text/html` teks |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `text/plain` teks |

**Catatan implementasi.** Hanya memakai provider fixture development. HTTP 404 ketika fixture tidak tersedia.

##### 53. GET `/v1/gmail/connect/dev/approve`

Selesaikan persetujuan sintetis pada profil pengujian.

**Akses.** Tidak memakai sesi Bearer Finance Mobile.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `state` | query | Ya | teks — panjang minimal `1` |

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 302 | Redirect ke callback OAuth fixture | Tanpa body JSON. |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `text/plain` teks |

**Header respons.** `302` menyertakan header `Location` (teks — format `uri`).

**Catatan implementasi.** Hanya untuk provider fixture development. Location mengarah ke callback dengan kode satu kali dan state.

##### 54. GET `/v1/gmail/dev/stats`

Baca penghitung penyedia Gmail sintetis pada profil pengujian.

**Akses.** Sesi Bearer Finance Mobile.

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [GmailFixtureStats](#api-schema-gmailfixturestats) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `text/plain` teks |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Data hitungan tersedia untuk penyedia fixture development.

##### 55. GET `/v1/gmail/status`

Baca status koneksi, kebutuhan izin ulang dan progres impor.

**Akses.** Sesi Bearer Finance Mobile.

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [GmailStatus](#api-schema-gmailstatus) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Akun Gmail disamarkan. Status dan progres yang tidak tersedia dikembalikan sebagai null.

##### 56. POST `/v1/gmail/sync`

Antrikan sinkronisasi Gmail dan laporkan status permintaan.

**Akses.** Sesi Bearer Finance Mobile.

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 202 | Diterima untuk diproses | `application/json` [GmailSyncAccepted](#api-schema-gmailsyncaccepted) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 403 | Akses ditolak | `application/json` [Error](#api-schema-error) |
| 409 | Konflik keadaan | `application/json` [Error](#api-schema-error) |
| 429 | Batas frekuensi, biaya atau cooldown tercapai | `application/json` [GmailSyncCooldown](#api-schema-gmailsynccooldown) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |
| 503 | Layanan tidak tersedia | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Jika perlu izin ulang, tangani 409. Respons 429 memuat retryAfterSeconds.

##### 57. POST `/v1/gmail/disconnect`

Putus koneksi Gmail milik akun.

**Akses.** `Authorization: Bearer <accessToken>`.

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Koneksi Gmail diputus. | `application/json` · objek dengan field `disconnected` bertipe boolean, wajib. Contoh `{"disconnected":true}`. |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

**Catatan implementasi.** Jika koneksi aktif tidak ditemukan, API mengembalikan `409 gmail_not_connected`. Pemutusan menghentikan impor baru. Transaksi yang sudah tercatat mengikuti kebijakan retensi.

##### 58. POST `/v1/internal/gmail/push`

Terima pemberitahuan Pub/Sub pada profil yang mengaktifkan push.

**Akses.** Token OIDC Pub/Sub pada header Authorization.

**Body request wajib.** `application/json` [GmailPubSubPush](#api-schema-gmailpubsubpush).

| HTTP | Makna | Response body |
|---|---|---|
| 204 | Diterima tanpa body | Tanpa body JSON. |
| 400 | Permintaan tidak valid atau di luar cakupan | `application/json` [Error](#api-schema-error) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |
| 404 | Sumber tidak tersedia atau data tidak ditemukan | `application/json` [Error](#api-schema-error) |
| 500 | Kesalahan internal | `application/json` [Error](#api-schema-error) |

**Catatan implementasi.** Rute internal memakai identitas OIDC Pub/Sub dan mencocokkan pemilik dengan koneksi yang tersimpan. Pesan tidak valid, duplikat, atau tanpa koneksi yang cocok dapat diakui dengan 204.

#### Retensi

##### 59. POST `/v1/internal/sweep`

Jalankan pekerjaan pemulihan dan penghapusan pada jalur operasi internal.

**Akses.** Internal. Header `X-Internal-Token`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `X-Internal-Token` | header | Ya | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` · objek JSON.<br>`completed` — bilangan bulat |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |
| 409 | Konflik keadaan, revisi, idempotensi atau penghapusan. | `application/json` · [Error](#api-schema-error) |

##### 60. GET `/v1/retention`

Baca batas periode transaksi yang tersedia.

**Akses.** Sesi Bearer Finance Mobile.

**Body request.** Tanpa body JSON.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | `application/json` [RetentionWindow](#api-schema-retentionwindow) |
| 401 | Autentikasi tidak sah | `application/json` [Error](#api-schema-error) |

##### 61. POST `/v1/internal/retention-sweep`

Jalankan pemeriksaan atau penanganan retensi pada jalur operasi internal.

**Akses.** Internal. Header `X-Internal-Token`.

| Parameter | Letak | Wajib | Tipe dan aturan |
|---|---|---|---|
| `X-Internal-Token` | header | Ya | teks |
| `mode` | query | Opsional | teks — nilai `"report"`, `"delete"`, bawaan `"report"` |
| `confirm` | query | Opsional | teks |

**Body request.** Tidak dideklarasikan.

| HTTP | Makna | Response body |
|---|---|---|
| 200 | Berhasil | Body tidak dirinci di OpenAPI. |
| 400 | Permintaan tidak valid. | `application/json` · [Error](#api-schema-error) |
| 401 | Sesi atau kredensial tidak sah atau kedaluwarsa. | `application/json` · [Error](#api-schema-error) |
| 403 | Operasi ditolak. | `application/json` · [Error](#api-schema-error) |
| 404 | Data tidak ditemukan atau berada di luar cakupan pemilik. | `application/json` · [Error](#api-schema-error) |

**Catatan implementasi.** Respons 200 JSON memuat `id`, `mode`, `deleted`, `windowStart`, `windowEnd`, `counts`, `eligible`, `startedAt`, `completedAt`, dan `retentionWindow`. Tipe operasi juga dinyatakan melalui header `X-Retention-Mode`.

### Rute penerbit dokumentasi

| Operasi | Request | Response |
|---|---|---|
| `GET /docs` | Buka melalui browser. | `200 text/html` menampilkan Swagger UI interaktif. |
| `GET /openapi.json` | Baca spesifikasi HTTP. | `200 application/json` mengembalikan OpenAPI yang ditanam dalam binary. |

Kedua rute penerbit ini berada di luar 61 operasi yang dideskripsikan dalam OpenAPI.

### Skema bersama request dan response

<a id="api-schema-error"></a>
#### Error

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `code` | teks — contoh `"invalid_bank_selection"` | Ya |
| `message` | teks — contoh `"Bank selection is invalid"` | Ya |
| `retryable` | boolean — contoh `false` | Ya |
| `correlationId` | teks — contoh `"req_synthetic"` | Tidak ditetapkan |

<a id="api-schema-authsession"></a>
#### AuthSession

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `accessToken` | teks | Tidak ditetapkan |
| `accessExpiresAt` | teks — format `date-time` | Tidak ditetapkan |
| `expiresAt` | teks — format `date-time` | Tidak ditetapkan |
| `refreshToken` | teks | Tidak ditetapkan |
| `refreshExpiresAt` | teks — format `date-time` | Tidak ditetapkan |
| `displayName` | teks | Tidak ditetapkan |
| `user` | [SessionUser](#api-schema-sessionuser) | Tidak ditetapkan |
| `registrationRequired` | boolean | Tidak ditetapkan |
| `sessionScope` | teks — nilai `"onboarding"`, `"full"` | Tidak ditetapkan |
| `registrationCompletedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `banks` | larik berisi [Bank](#api-schema-bank) | Tidak ditetapkan |
| `googleLinked` | boolean | Tidak ditetapkan |

<a id="api-schema-sessionuser"></a>
#### SessionUser

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `id` | teks | Tidak ditetapkan |
| `ownerId` | teks | Tidak ditetapkan |
| `email` | teks | Tidak ditetapkan |
| `displayName` | teks | Tidak ditetapkan |
| `role` | teks — contoh `"USER"` | Tidak ditetapkan |

<a id="api-schema-me"></a>
#### Me

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `displayName` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `role` | teks — contoh `"USER"` | Tidak ditetapkan |
| `consents` | larik berisi [Consent](#api-schema-consent) | Tidak ditetapkan |
| `status` | objek JSON | Tidak ditetapkan |
| `lastSummaryAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `lastAnalysisAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `deletionInProgress` | boolean | Tidak ditetapkan |
| `googleLinked` | boolean | Tidak ditetapkan |
| `registrationRequired` | boolean | Tidak ditetapkan |
| `registrationCompletedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `sessionScope` | teks | Tidak ditetapkan |
| `bankCount` | bilangan bulat — contoh `1` | Tidak ditetapkan |

<a id="api-schema-bankimportsupport"></a>
#### BankImportSupport

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `manual` | boolean — contoh `true` | Tidak ditetapkan |
| `qris` | boolean | Tidak ditetapkan |
| `transfer` | boolean | Tidak ditetapkan |
| `biFast` | boolean | Tidak ditetapkan |

<a id="api-schema-bank"></a>
#### Bank

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `bankId` | teks — contoh `"ub_synthetic"` | Tidak ditetapkan |
| `catalogId` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `stableCode` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `displayName` | teks — contoh `"Bank Mandiri"` | Tidak ditetapkan |
| `customName` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `labelSnapshot` | teks — contoh `"Bank Mandiri"` | Tidak ditetapkan |
| `selectedAt` | teks — format `date-time` | Tidak ditetapkan |
| `archivedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `isActive` | boolean | Tidak ditetapkan |
| `importSupport` | [BankImportSupport](#api-schema-bankimportsupport) | Tidak ditetapkan |

<a id="api-schema-bankpage"></a>
#### BankPage

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `items` | larik berisi [Bank](#api-schema-bank) | Tidak ditetapkan |

<a id="api-schema-catalogentry"></a>
#### CatalogEntry

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `id` | teks — contoh `"bank_mandiri"` | Tidak ditetapkan |
| `stableCode` | teks — contoh `"MANDIRI"` | Tidak ditetapkan |
| `displayName` | teks | Tidak ditetapkan |
| `aliases` | larik berisi teks | Tidak ditetapkan |
| `catalogRevision` | bilangan bulat | Tidak ditetapkan |
| `active` | boolean | Tidak ditetapkan |
| `importSupport` | [BankImportSupport](#api-schema-bankimportsupport) | Tidak ditetapkan |

<a id="api-schema-catalogpage"></a>
#### CatalogPage

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `items` | larik berisi [CatalogEntry](#api-schema-catalogentry) | Tidak ditetapkan |
| `nextCursor` | teks — dapat bernilai `null` | Tidak ditetapkan |

<a id="api-schema-onboardingstatus"></a>
#### OnboardingStatus

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `registrationRequired` | boolean | Tidak ditetapkan |
| `registrationCompletedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `banks` | larik berisi [Bank](#api-schema-bank) | Tidak ditetapkan |

<a id="api-schema-onboardingcompleterequest"></a>
#### OnboardingCompleteRequest

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `banks` | larik berisi objek JSON — jumlah minimum `1`, jumlah maksimum `20` | Ya |
| `banks[].catalogId` | teks | Tidak ditetapkan |
| `banks[].customName` | teks — panjang maksimum `80` | Tidak ditetapkan |
| `gmailChoice` | teks — nilai `"CONNECT"`, `"SKIP"` | Tidak ditetapkan |

Contoh kontrak `{"banks":[{"catalogId":"bank_mandiri"}],"gmailChoice":"SKIP"}`

<a id="api-schema-onboardingcompleteresponse"></a>
#### OnboardingCompleteResponse

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `registrationCompleted` | boolean | Tidak ditetapkan |
| `registrationCompletedAt` | teks — format `date-time` | Tidak ditetapkan |
| `sessionScope` | teks — contoh `"full"` | Tidak ditetapkan |
| `accessToken` | teks | Tidak ditetapkan |
| `accessExpiresAt` | teks — format `date-time` | Tidak ditetapkan |
| `banks` | larik berisi [Bank](#api-schema-bank) | Tidak ditetapkan |

<a id="api-schema-consent"></a>
#### Consent

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `id` | teks | Tidak ditetapkan |
| `purpose` | teks | Tidak ditetapkan |
| `decision` | teks | Tidak ditetapkan |
| `noticeVersion` | teks | Tidak ditetapkan |
| `decidedAt` | teks — format `date-time` | Tidak ditetapkan |

<a id="api-schema-consentlist"></a>
#### ConsentList

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `consents` | larik berisi [Consent](#api-schema-consent) | Tidak ditetapkan |

<a id="api-schema-category"></a>
#### Category

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `id` | teks | Tidak ditetapkan |
| `code` | teks | Tidak ditetapkan |
| `label` | teks | Tidak ditetapkan |
| `kind` | teks — nilai `"INCOME"`, `"EXPENSE"`, `"TRANSFER"`, `"UNCATEGORIZED"` | Tidak ditetapkan |
| `color` | teks | Tidak ditetapkan |
| `isBuiltin` | boolean | Tidak ditetapkan |
| `attributes` | objek JSON | Tidak ditetapkan |
| `revision` | bilangan bulat | Tidak ditetapkan |

<a id="api-schema-categorywrite"></a>
#### CategoryWrite

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `code` | teks | Tidak ditetapkan |
| `label` | teks | Tidak ditetapkan |
| `kind` | teks | Tidak ditetapkan |
| `color` | teks | Tidak ditetapkan |
| `attributes` | objek JSON | Tidak ditetapkan |
| `revision` | bilangan bulat | Tidak ditetapkan |

<a id="api-schema-categorypage"></a>
#### CategoryPage

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `categories` | larik berisi [Category](#api-schema-category) | Tidak ditetapkan |
| `nextCursor` | teks | Tidak ditetapkan |
| `search` | objek JSON | Tidak ditetapkan |
| `search.scanned` | bilangan bulat | Tidak ditetapkan |
| `search.truncated` | boolean | Tidak ditetapkan |

<a id="api-schema-transaction"></a>
#### Transaction

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `id` | teks — contoh `"tx_synthetic"` | Tidak ditetapkan |
| `categoryId` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `categoryCode` | teks | Tidak ditetapkan |
| `categoryKind` | teks | Tidak ditetapkan |
| `direction` | teks — nilai `"CREDIT"`, `"DEBIT"` | Tidak ditetapkan |
| `source` | teks — nilai `"MANUAL"`, `"EMAIL"` | Tidak ditetapkan |
| `bankId` | teks — dapat bernilai `null`, contoh `"ub_synthetic"` | Tidak ditetapkan |
| `methodCode` | teks — dapat bernilai `null`, nilai `"QRIS"`, `"TRANSFER"`, `"BI_FAST"` | Tidak ditetapkan |
| `amountMinor` | bilangan bulat — format `int64`, contoh `55000` | Tidak ditetapkan |
| `currency` | teks — contoh `"IDR"` | Tidak ditetapkan |
| `eventAt` | teks — format `date-time` | Tidak ditetapkan |
| `monthId` | teks — contoh `"2026-11"` | Tidak ditetapkan |
| `fingerprint` | teks | Tidak ditetapkan |
| `description` | teks | Tidak ditetapkan |
| `merchantLabel` | teks | Tidak ditetapkan |
| `note` | teks | Tidak ditetapkan |
| `attributes` | objek JSON | Tidak ditetapkan |
| `isInternalTransfer` | boolean | Tidak ditetapkan |
| `linkedRefundOf` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `revision` | bilangan bulat | Tidak ditetapkan |
| `createdAt` | teks — format `date-time` | Tidak ditetapkan |
| `updatedAt` | teks — format `date-time` | Tidak ditetapkan |

<a id="api-schema-transactioncreate"></a>
#### TransactionCreate

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `categoryId` | teks | Tidak ditetapkan |
| `direction` | teks — nilai `"CREDIT"`, `"DEBIT"` | Ya |
| `source` | teks — nilai `"MANUAL"`, `"EMAIL"`, bawaan `"MANUAL"` | Tidak ditetapkan |
| `bankId` | teks | Tidak ditetapkan |
| `methodCode` | teks — nilai `"QRIS"`, `"TRANSFER"`, `"BI_FAST"` | Tidak ditetapkan |
| `amountMinor` | bilangan bulat — minimum `1` | Ya |
| `currency` | teks — bawaan `"IDR"` | Tidak ditetapkan |
| `eventAt` | teks — format `date-time` | Ya |
| `fingerprint` | teks — panjang maksimum `32` | Tidak ditetapkan |
| `parserVersion` | teks | Tidak ditetapkan |
| `parserConfidence` | angka | Tidak ditetapkan |
| `categoryOrigin` | teks | Tidak ditetapkan |
| `description` | teks | Tidak ditetapkan |
| `merchantLabel` | teks | Tidak ditetapkan |
| `note` | teks | Tidak ditetapkan |
| `attributes` | objek JSON | Tidak ditetapkan |
| `isInternalTransfer` | boolean | Tidak ditetapkan |
| `linkedRefundOf` | teks | Tidak ditetapkan |

<a id="api-schema-transactionpatch"></a>
#### TransactionPatch

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `categoryId` | teks | Tidak ditetapkan |
| `bankId` | teks | Tidak ditetapkan |
| `methodCode` | teks — nilai `"QRIS"`, `"TRANSFER"`, `"BI_FAST"` | Tidak ditetapkan |
| `description` | teks | Tidak ditetapkan |
| `merchantLabel` | teks | Tidak ditetapkan |
| `expectedFingerprint` | teks | Tidak ditetapkan |
| `sourceRef` | teks | Tidak ditetapkan |
| `note` | teks | Tidak ditetapkan |
| `attributes` | objek JSON | Tidak ditetapkan |
| `isInternalTransfer` | boolean | Tidak ditetapkan |
| `linkedRefundOf` | teks | Tidak ditetapkan |
| `revision` | bilangan bulat | Tidak ditetapkan |

<a id="api-schema-transactionpage"></a>
#### TransactionPage

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `items` | larik berisi [Transaction](#api-schema-transaction) | Tidak ditetapkan |
| `nextCursor` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `search` | objek JSON | Tidak ditetapkan |
| `search.scanned` | bilangan bulat | Tidak ditetapkan |
| `search.truncated` | boolean | Tidak ditetapkan |

<a id="api-schema-previousmonth"></a>
#### PreviousMonth

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `monthId` | teks | Tidak ditetapkan |
| `netMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `classifiedIncomeMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `classifiedExpenseMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `transactionCount` | bilangan bulat | Tidak ditetapkan |

<a id="api-schema-summary"></a>
#### Summary

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `monthId` | teks | Tidak ditetapkan |
| `bankId` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `inputRevision` | bilangan bulat | Tidak ditetapkan |
| `currentRevision` | bilangan bulat | Tidak ditetapkan |
| `coverage` | teks — nilai `"COMPLETE"`, `"PARTIAL"`, `"EMPTY"`, `"FAILED"` | Tidak ditetapkan |
| `freshness` | teks — nilai `"CURRENT"`, `"STALE"`, `"HISTORICAL"` | Tidak ditetapkan |
| `grossInflowMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `grossOutflowMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `netMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `classifiedIncomeMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `classifiedExpenseMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `transactionCount` | bilangan bulat | Tidak ditetapkan |
| `manualEntryCount` | bilangan bulat | Tidak ditetapkan |
| `uncategorizedCount` | bilangan bulat | Tidak ditetapkan |
| `categorizedCount` | bilangan bulat | Tidak ditetapkan |
| `refundMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `refundCount` | bilangan bulat | Tidak ditetapkan |
| `transferInMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `transferOutMinor` | bilangan bulat — format `int64` | Tidak ditetapkan |
| `transferCount` | bilangan bulat | Tidak ditetapkan |
| `categoryTotals` | larik berisi objek JSON | Tidak ditetapkan |
| `previousMonth` | [PreviousMonth](#api-schema-previousmonth) | Tidak ditetapkan |
| `payload` | objek JSON — dapat bernilai `null` | Tidak ditetapkan |
| `storedInputRevision` | bilangan bulat | Tidak ditetapkan |
| `storedCoverage` | teks | Tidak ditetapkan |
| `generatedAt` | teks — format `date-time` | Tidak ditetapkan |
| `emailDerived` | boolean | Tidak ditetapkan |

<a id="api-schema-analysisrequest"></a>
#### AnalysisRequest

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `monthId` | teks — contoh `"2026-11"` | Ya |
| `bankId` | teks | Tidak ditetapkan |
| `inputRevision` | bilangan bulat | Ya |
| `payload` | objek JSON | Ya |

<a id="api-schema-analysis"></a>
#### Analysis

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `monthId` | teks | Tidak ditetapkan |
| `bankId` | teks — dapat bernilai `null` | Tidak ditetapkan |
| `inputRevision` | bilangan bulat | Tidak ditetapkan |
| `currentRevision` | bilangan bulat | Tidak ditetapkan |
| `createdAt` | teks — format `date-time` | Tidak ditetapkan |
| `freshness` | teks — nilai `"CURRENT"`, `"STALE"`, `"HISTORICAL"` | Tidak ditetapkan |
| `status` | teks | Tidak ditetapkan |
| `promptVersion` | teks | Tidak ditetapkan |
| `observations` | larik berisi objek JSON | Tidak ditetapkan |
| `suggestions` | larik berisi objek JSON | Tidak ditetapkan |
| `limitations` | larik berisi teks | Tidak ditetapkan |
| `promptTokens` | bilangan bulat — dapat bernilai `null` | Tidak ditetapkan |
| `completionTokens` | bilangan bulat — dapat bernilai `null` | Tidak ditetapkan |

<a id="api-schema-notificationpreferences"></a>
#### NotificationPreferences

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `enabled` | boolean — contoh `false` | Tidak ditetapkan |
| `noticeVersion` | teks — contoh `""` | Tidak ditetapkan |
| `updatedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |

<a id="api-schema-device"></a>
#### Device

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `deviceId` | teks — contoh `"dev_synthetic"` | Tidak ditetapkan |
| `installId` | teks | Tidak ditetapkan |
| `platform` | teks — nilai `"ANDROID"` | Tidak ditetapkan |
| `hasPushToken` | boolean | Tidak ditetapkan |
| `activeAt` | teks — format `date-time` | Tidak ditetapkan |
| `revokedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |

<a id="api-schema-devicepage"></a>
#### DevicePage

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `items` | larik berisi [Device](#api-schema-device) | Tidak ditetapkan |

<a id="api-schema-deletionrequest"></a>
#### DeletionRequest

| Field | Tipe dan aturan | Wajib menurut OpenAPI |
|---|---|---|
| `id` | teks | Tidak ditetapkan |
| `state` | teks — nilai `"PENDING"`, `"COMPLETED"` | Tidak ditetapkan |
| `slaDays` | bilangan bulat — contoh `7` | Tidak ditetapkan |
| `receiptToken` | teks | Tidak ditetapkan |
| `notice` | teks | Tidak ditetapkan |
| `requestedAt` | teks — format `date-time` | Tidak ditetapkan |
| `completedAt` | teks — format `date-time`, dapat bernilai `null` | Tidak ditetapkan |
| `aggregatesDeleted` | boolean | Tidak ditetapkan |


<a id="api-schema-importjobcreate"></a>
#### ImportJobCreate

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `monthId` | teks — pola `^[0-9]{4}-(0[1-9]\|1[0-2])$` | Ya |
| `templateVersion` | teks — panjang minimal `1` | Ya |

<a id="api-schema-importjobfinalize"></a>
#### ImportJobFinalize

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `state` | teks — nilai `COMPLETE`, `PARTIAL`, `FAILED`, `EMPTY`, `PERMISSION_REQUIRED` | Ya |
| `errorCode` | teks | Opsional |

<a id="api-schema-importcandidate"></a>
#### ImportCandidate

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `fingerprint` | teks — pola `^[a-f0-9]{32}$` | Ya |
| `sourceRef` | teks — Optional opaque source reference. | Opsional |
| `status` | teks — nilai `PARSED`, `UNRESOLVED` | Ya |
| `reason` | teks — panjang maksimal `64`, Required for UNRESOLVED. | Opsional |
| `direction` | teks — nilai `CREDIT`, `DEBIT`, Required for PARSED. Eligibility rules still apply. | Opsional |
| `amountMinor` | bilangan bulat — format `int64`, minimal `1`, maksimal `1000000000000000`, Required for PARSED. | Opsional |
| `eventAt` | teks — format `date-time`, RFC 3339 timestamp, required for PARSED. | Opsional |
| `categoryId` | teks | Opsional |
| `parserVersion` | teks — panjang maksimal `64`, Required for PARSED. | Opsional |
| `confidence` | angka | Opsional |
| `description` | teks | Opsional |
| `merchantLabel` | teks | Opsional |
| `attributes` | objek JSON | Opsional |

<a id="api-schema-importbatchrequest"></a>
#### ImportBatchRequest

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `batchKey` | teks — panjang minimal `1`, panjang maksimal `200` | Ya |
| `pageOrdinal` | bilangan bulat — minimal `0`, bawaan `0` | Opsional |
| `candidates` | larik dari [ImportCandidate](#api-schema-importcandidate) — jumlah minimal `1`, jumlah maksimal `100` | Ya |

<a id="api-schema-importjobresult"></a>
#### ImportJobResult

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `id` | teks | Ya |
| `monthId` | teks — pola `^[0-9]{4}-(0[1-9]\|1[0-2])$` | Ya |
| `state` | teks | Ya |
| `templateVersion` | teks | Ya |
| `pagesProcessed` | bilangan bulat — minimal `0` | Ya |
| `matched` | bilangan bulat — minimal `0` | Ya |
| `imported` | bilangan bulat — minimal `0` | Ya |
| `duplicates` | bilangan bulat — minimal `0` | Ya |
| `skipped` | bilangan bulat — minimal `0` | Ya |
| `unresolved` | bilangan bulat — minimal `0` | Ya |
| `startedAt` | teks — format `date-time` | Ya |
| `finishedAt` | teks — format `date-time`, dapat bernilai null | Ya |
| `errorCode` | teks | Ya |

<a id="api-schema-importbatchresult"></a>
#### ImportBatchResult

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `batchKey` | teks | Ya |
| `monthId` | teks — pola `^[0-9]{4}-(0[1-9]\|1[0-2])$` | Ya |
| `inputRevision` | bilangan bulat — format `int64` | Ya |
| `matched` | bilangan bulat — minimal `0` | Ya |
| `imported` | bilangan bulat — minimal `0` | Ya |
| `duplicates` | bilangan bulat — minimal `0` | Ya |
| `skipped` | bilangan bulat — minimal `0` | Ya |
| `unresolved` | bilangan bulat — minimal `0` | Ya |
| `jobState` | teks | Ya |

<a id="api-schema-categoryjobsrequest"></a>
#### CategoryJobsRequest

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `transactionIds` | larik dari teks — jumlah minimal `1`, jumlah maksimal `5` | Ya |

<a id="api-schema-categoryenqueuerequest"></a>
#### CategoryEnqueueRequest

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `transactionIds` | larik dari teks — jumlah minimal `1`, jumlah maksimal `50` | Ya |

<a id="api-schema-categoryjobresult"></a>
#### CategoryJobResult

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `id` | teks | Ya |
| `transactionId` | teks | Ya |
| `expectedRevision` | bilangan bulat | Ya |
| `state` | teks | Ya |
| `categoryCode` | teks | Opsional |
| `confidence` | angka | Opsional |
| `provider` | teks | Opsional |
| `model` | teks | Opsional |
| `promptVersion` | teks | Opsional |
| `taxonomyVersion` | teks | Opsional |
| `reasonCode` | teks | Opsional |
| `errorCode` | teks | Opsional |

<a id="api-schema-categoryjobsresult"></a>
#### CategoryJobsResult

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `jobs` | larik dari [CategoryJobResult](#api-schema-categoryjobresult) | Ya |

<a id="api-schema-categoryjobsbudgeterror"></a>
#### CategoryJobsBudgetError

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `error` | teks — nilai `budget_exhausted` | Ya |
| `jobs` | larik dari [CategoryJobResult](#api-schema-categoryjobresult) | Ya |

<a id="api-schema-categoryqueueresult"></a>
#### CategoryQueueResult

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `queued` | bilangan bulat — minimal `0` | Ya |
| `cached` | bilangan bulat — minimal `0` | Ya |
| `pending` | bilangan bulat — minimal `0` | Ya |

<a id="api-schema-categorydrainresult"></a>
#### CategoryDrainResult

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `state` | teks | Ya |
| `drained` | bilangan bulat — minimal `0` | Ya |
| `pending` | bilangan bulat — minimal `0` | Ya |
| `nextDueAt` | teks — format `date-time` | Opsional |
| `jobs` | larik dari [CategoryJobResult](#api-schema-categoryjobresult) | Opsional |

<a id="api-schema-gmailpubsubmessage"></a>
#### GmailPubSubMessage

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `data` | teks — format `byte`, Base64 JSON containing emailAddress and historyId. | Ya |
| `messageId` | teks | Opsional |
| `publishTime` | teks | Opsional |

<a id="api-schema-gmailpubsubpush"></a>
#### GmailPubSubPush

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `message` | [GmailPubSubMessage](#api-schema-gmailpubsubmessage) | Ya |

<a id="api-schema-gmailfixturestats"></a>
#### GmailFixtureStats

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `watchCalls` | bilangan bulat — minimal `0` | Ya |
| `stopCalls` | bilangan bulat — minimal `0` | Ya |
| `listCalls` | bilangan bulat — minimal `0` | Ya |
| `getCalls` | bilangan bulat — minimal `0` | Ya |
| `historyCalls` | bilangan bulat — minimal `0` | Ya |
| `refreshCalls` | bilangan bulat — minimal `0` | Ya |
| `categoryCalls` | bilangan bulat — minimal `0` | Ya |
| `exchanges` | bilangan bulat — minimal `0` | Ya |

<a id="api-schema-gmailbackfillprogress"></a>
#### GmailBackfillProgress

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `phase` | teks | Ya |
| `month` | teks | Ya |
| `months_done` | bilangan bulat — minimal `0` | Ya |
| `months_total` | bilangan bulat — minimal `0` | Ya |
| `pages_done` | bilangan bulat — minimal `0` | Ya |

<a id="api-schema-gmailstatus"></a>
#### GmailStatus

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `connected` | boolean | Ya |
| `needs_reauth` | boolean | Ya |
| `account_email_masked` | teks — dapat bernilai null | Ya |
| `scope` | teks — dapat bernilai null | Ya |
| `sync_state` | teks — dapat bernilai null | Ya |
| `last_error_code` | teks — dapat bernilai null | Ya |
| `connected_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `last_sync_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `watch_expires_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `last_attempt_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `last_success_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `next_sync_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `sync_requested_at` | teks — format `date-time`, dapat bernilai null | Ya |
| `progress` | [GmailBackfillProgress](#api-schema-gmailbackfillprogress) | Ya |

<a id="api-schema-gmailsyncaccepted"></a>
#### GmailSyncAccepted

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `queued` | boolean | Ya |
| `coalesced` | boolean | Ya |
| `requested_at` | teks — format `date-time` | Ya |
| `next_allowed_at` | teks — format `date-time` | Ya |

<a id="api-schema-gmailsynccooldown"></a>
#### GmailSyncCooldown

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `code` | teks — nilai `sync_cooldown` | Ya |
| `message` | teks | Ya |
| `retryable` | boolean | Ya |
| `retryAfterSeconds` | bilangan bulat — minimal `1` | Ya |
| `correlationId` | teks | Ya |

<a id="api-schema-retentionwindow"></a>
#### RetentionWindow

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `windowStart` | teks — format `date-time` | Ya |
| `windowEnd` | teks — format `date-time` | Ya |
| `startMonthId` | teks — pola `^[0-9]{4}-(0[1-9]\|1[0-2])$` | Ya |
| `endMonthId` | teks — pola `^[0-9]{4}-(0[1-9]\|1[0-2])$` | Ya |
| `timezone` | teks — nilai `Asia/Jakarta` | Ya |
| `months` | bilangan bulat — nilai `12` | Ya |

<a id="api-schema-fingerprintkey"></a>
#### FingerprintKey

| Field | Tipe dan aturan | Wajib |
|---|---|---|
| `keyVersion` | bilangan bulat | Ya |
| `keyBase64` | teks — format `byte` | Ya |


### Koreksi OpenAPI untuk SRS Lock

Kontrak publikasi [`de2567b`](https://github.com/NDI05/0037-API-FinancialMobile/blob/de2567b323f636b4eabc69eedb0f77a40564913d/internal/httpapi/openapi.json) melengkapi delapan operasi yang sebelumnya dirinci dari handler. Skema respons terkait impor, kategorisasi, dan Gmail juga telah diperinci. Uji Go dan validasi struktur OpenAPI lulus. SHA-256 kontrak publikasi adalah `98ad1b0bead467b7153a7079af54716930188ccfbaf53fcdaa309cf1ecf8adf5`. Swagger UAT merujuk rilis aplikasi `4d025dc`. Komit dokumentasi ini mendeskripsikan handler pada rilis tersebut.

## R-04 · Dokumentasi README

### Naskah siap sisip untuk §2.6.1

Finance Mobile memiliki dua README. README Android menyediakan pratinjau UI final, prasyarat Android Studio dan JDK, langkah menyiapkan koneksi ke API, cara menjalankan aplikasi, dan tautan Panduan Penggunaan. README API menyediakan cara menjalankan server lokal, pemeriksaan kesiapan, contoh Swagger, dan rujukan konfigurasi layanan. Keduanya memuat progres mingguan dan ringkasan sprint. Rincian pengujian dan perkembangan tersedia pada laporan di masing-masing repositori.

| Repositori | Bahan |
|---|---|
| Android | [README Android](https://github.com/NDI05/0037_FinancialMobile/blob/fbf2bbef8aa37afcbf2f675c0f6662835e650336/README.md) · [Repositori Android](https://github.com/NDI05/0037_FinancialMobile) |
| API | [README API](https://github.com/NDI05/0037-API-FinancialMobile/blob/de2567b323f636b4eabc69eedb0f77a40564913d/README.md) · [Repositori API](https://github.com/NDI05/0037-API-FinancialMobile) |

Tautan README mengarah ke commit publikasi masing-masing repositori. Aset gambar ikut tersimpan pada commit tersebut.

## R-05 · Desain UI final

Pemilik menetapkan ekspor `stitch_finance_mobile_ui_design` sebagai acuan visual untuk SE Android pada 4 Desember 2026 WIB. Ekspor berisi 14 layar normal dan 13 halaman keadaan memuat pada ekspor awal. Revisi pemilik menambah layar Status Penghapusan (R-08). Render 15 layar dan satu varian tab Masuk dipakai pada [Panduan Penggunaan R-02](#r-02--panduan-penggunaan-finance-mobile-v03). [Dokumen pendamping Google Stitch](../design/DESIGN.md) menyimpan konteks desain.

- **Autentikasi.** Splash screen mendahului autentikasi. Ekspor menetapkan dua tab, **Daftar** dan **Masuk**, serta satu tombol bersama **Lanjutkan dengan Google**. Daftar mewajibkan penyimpanan bank pertama. Masuk memakai bank yang sudah tersimpan. Pengguna tanpa sesi menuju layar autentikasi. Ekspor HTML memperlihatkan splash screen dengan indikator progres dan tautan prototipe. Penanganan sesi saat pembukaan aplikasi mengikuti SRS dan perlu diverifikasi saat implementasi.
- **Ringkasan.** Pertahankan satu kartu bank, diagram batang kategori dengan ikon, dan hingga tiga transaksi terbaru di bawah diagram. Bank dan bulan yang dipilih mengikat seluruh konten serta filter transaksi.
- **Detail dan Pengaturan.** Rincian Detail dipindahkan ke [R-06](#r-06--penyederhanaan-detail-transaksi). Pengaturan meniadakan Riwayat Persetujuan. Kontrol izin, kategori, dan pencatatan audit backend mengikuti SRS.
- **Koreksi data contoh saat implementasi.** Pemilih bank memakai katalog dan cakupan impor aktual. Ekspor memberi label impor pada contoh BCA. Fixture Transaksi memuat data per bank dan filter arah; hasil Android harus mengikuti bank, bulan, dan arah yang dipilih. Ringkasan memilih satu keadaan perbandingan sesuai data. Selaraskan pesan penghapusan dengan retensi dan konfirmasi yang ditetapkan dalam SRS.
- **Diagram.** B1 mengikuti tata letak lanskap Lampiran B1 SRS v0.3. Aktor di kiri, lapisan Autentikasi pertama, dan lapisan Fitur di kanan. A1-12 memakai satu aktor User. Daftar dan Masuk tetap dua skenario autentikasi, dengan status identitas dan pendaftaran menentukan rute. B3 memakai diagram pecahan A3-01–A3-09 dengan format tabel swimlane, satu Mulai, dan satu Selesai per diagram. A3-01 memuat splash screen, pemeriksaan sesi, jalur tanpa sesi, pendaftaran yang belum selesai, sesi sah, dan percobaan ulang autentikasi. Splash screen adalah aktivitas otomatis di A3-01.

### Naskah siap sisip untuk §3.1, §4.1, dan AC01

**§3.1.1–3.1.2.** Saat aplikasi dibuka, Android menampilkan splash screen sambil menentukan status sesi. Sesi penuh yang sah membuka Ringkasan dengan bank yang tersimpan. Sesi pendaftaran yang sah membuka penyiapan bank. Tanpa sesi yang sah, aplikasi menampilkan layar autentikasi. Pengguna memilih tab Daftar atau Masuk dan menekan tombol bersama Lanjutkan dengan Google. API memverifikasi identitas dan menentukan status pendaftaran. Identitas baru atau pendaftaran yang belum lengkap melanjutkan penyiapan minimal satu bank. Akun terdaftar membuka Ringkasan. Jika Google dibatalkan atau verifikasi gagal, tampilkan pesan yang sesuai dan izinkan percobaan ulang. Setelah bank awal berhasil disimpan, pengguna dapat menghubungkan Gmail atau melewati langkah tersebut.

**§4.1.** Layar pembuka menampilkan splash screen. Layar autentikasi menampilkan dua tab, Daftar dan Masuk, dengan satu tombol Lanjutkan dengan Google. Ringkasan menampilkan satu kartu bank, diagram kategori dengan ikon, dan hingga tiga transaksi terbaru untuk bank serta bulan yang dipilih. Mengetuk nominal membawa bank, bulan, dan arah ke Transaksi. Pengaturan menampilkan kontrol izin aktif, pengelolaan bank, preferensi notifikasi, serta privasi. Riwayat Persetujuan dihapus dari navigasi. Rincian layar Detail dan widget mengikuti R-06 dan R-07.

**AC01.** Uji splash screen dengan sesi penuh, sesi pendaftaran, tanpa sesi, dan sesi kedaluwarsa. Uji kedua tab dengan akun baru dan akun terdaftar untuk memastikan rute ditentukan oleh status backend. Uji pembatalan Google, kegagalan verifikasi, penolakan pemilihan bank kosong, dan masuk ulang setelah bank awal tersimpan.

### Paket Diagram Lampiran B

[Master Draw.io v0.3](diagrams/finance-mobile-v0.3/Finance_Mobile_Model_Analisis_v0.3.drawio) memuat B1, B2 dan B3. B2 memuat salinan identik dari [sumber ERD yang disetujui](revisi-assets/erd/finance-mobile-erd.drawio). Gambar siap sisip memakai judul dan keterangan gambar pada dokumen SRS.

| Bagian | Gambar siap sisip |
|---|---|
| B1 Use Case pecahan | [A1-01](revisi-assets/model/a1-01.png) · [A1-02](revisi-assets/model/a1-02.png) · [A1-03](revisi-assets/model/a1-03.png) · [A1-04](revisi-assets/model/a1-04.png) · [A1-05](revisi-assets/model/a1-05.png) · [A1-06](revisi-assets/model/a1-06.png) · [A1-07](revisi-assets/model/a1-07.png) · [A1-08](revisi-assets/model/a1-08.png) · [A1-09](revisi-assets/model/a1-09.png) · [A1-10](revisi-assets/model/a1-10.png) · [A1-11](revisi-assets/model/a1-11.png) |
| B1 Use Case gabungan | [A1-12](revisi-assets/model/a1-12.png) |
| B2 ERD | [A2-00 sampai A2-05](#r-01--erd-yang-disetujui) |
| B3 Activity pecahan | [A3-01](revisi-assets/model/a3-01.png) · [A3-02](revisi-assets/model/a3-02.png) · [A3-03](revisi-assets/model/a3-03.png) · [A3-04](revisi-assets/model/a3-04.png) · [A3-05](revisi-assets/model/a3-05.png) · [A3-06](revisi-assets/model/a3-06.png) · [A3-07](revisi-assets/model/a3-07.png) · [A3-08](revisi-assets/model/a3-08.png) · [A3-09](revisi-assets/model/a3-09.png) |

**Keterangan gambar yang direvisi.** A1-01–A1-12 menempatkan skenario Daftar dan Masuk di lapisan Autentikasi, dengan tujuan pengguna di lapisan Fitur. A3-01 menelusuri splash screen, pemeriksaan sesi, Daftar, Masuk, dan pengelolaan bank. A3-05 menelusuri penyajian Ringkasan, filter Transaksi dan kedua ukuran widget.

### Tindak lanjut audit diagram

**Verifikasi 4 Desember 2026 WIB.** Lima temuan audit pada B1 dan B3 diperiksa terhadap baseline SRS, OpenAPI rilis `4d025dc`, dan prototipe Stitch.

| Diagram | Hasil verifikasi |
|---|---|
| A3-08 | Konfirmasi HAPUS mendahului verifikasi Google. Respons HTTP 202 membuka Status Penghapusan dan memberikan kuitansi untuk pemeriksaan setelah sesi berakhir. Layar konfirmasi memisahkan tenggat data aktif dari penjelasan masa simpan cadangan. Lihat R-08. |
| A3-01, A3-03, dan B1 per fitur | Pengelolaan bank dari Pengaturan dicakup A3-01 dan A1-02. Sinkronisasi dirinci di A3-03, sedangkan akses pengguna ke status dan progres dicakup A1-07. A1-05, A1-06, A1-08, dan A1-10 memuat tindakan Pengaturan untuk kategori, Gmail, izin AI, dan notifikasi. |
| A1-01–A1-12 | Tata letak mengikuti SRS v0.3, Lampiran B1, dengan aktor di kiri, Autentikasi sebagai lapisan pertama dan Fitur di kanannya. Garis solid tanpa panah menyatakan partisipasi aktor. Daftar menyertakan penyiapan dan penyimpanan bank pertama. Kelola bank dari Pengaturan memakai sesi penuh. Status Penghapusan dapat dibaca dengan kuitansi setelah sesi berakhir. Garis `«include»` mengarah ke perilaku wajib, `«extend»` ke use case dasar untuk kondisi tambahan, dan generalisasi ke use case umum. |
| A3-01 | Kegagalan atau pembatalan Google menawarkan kembali ke autentikasi atau mengakhiri alur. Respons backend menentukan apakah bank pertama perlu disiapkan atau sesi penuh dapat dibuka. |
| A3-04 | Backend mencatat delivery `SENT` setelah FCM menerima pengiriman. Ketukan memeriksa sesi dan pemilik, lalu membuka Transaksi akun aktif. Target yang sudah berubah memakai daftar umum yang aman. |

Pemilik menyetujui tata letak 12 Use Case dan sembilan Activity pecahan A3-01–A3-09 pada 4 Desember 2026 WIB. Draw.io merender 12 Use Case lanskap tanpa teks terpotong dan tanpa garis menembus oval lain. Uji keterbacaan pada template Word/PDF dilakukan pada tahap SRS Lock.

### Pemeriksaan interaksi ekspor HTML

Audit awal pada 4 Desember 2026 memeriksa aksi representatif pada 14 layar utama dan 13 halaman skeleton. Uji ulang setelah keputusan R-06 dan R-08 mencakup Detail Transaksi, Pengaturan, konfirmasi penghapusan, dan layar Status Penghapusan baru. Hasil ini menjadi catatan handoff SE Android.

- **Daftar dan Masuk.** Mengetuk tab mengubah indikator aktif dan tujuan tombol. Teks tombol bersama tetap **Lanjutkan dengan Google**. Daftar mengarah ke pemilihan bank dan Masuk menuju Ringkasan dalam alur prototipe.
- **Navigasi ekspor.** Audit awal menemukan 67 tautan relatif memakai nama folder dan file lama, termasuk tujuan splash screen. Uji ulang memverifikasi navigasi dari Pengaturan ke konfirmasi penghapusan, pembatalan, layar status, dan kembali ke layar masuk. Rute aplikasi mengikuti SRS dan kontrak.
- **Cakupan dan validasi.** Pergantian bank atau bulan di Ringkasan memperbarui kartu, tetapi tautan nominal hasil interaksi kehilangan parameter bulan. Tab arah dan filter bank di Transaksi menyaring data contoh. Pencarian dan panah bulan di Transaksi serta panah bulan Analisis belum mengubah hasil. Pemilihan bank kosong masih dapat dilanjutkan di prototipe. Uji ulang mengonfirmasi bahwa tombol verifikasi penghapusan terkunci untuk input kosong atau belum lengkap dan aktif setelah pengguna mengetik HAPUS.
- **Simulasi lokal.** Tombol simpan Detail, dialog hapus dan batal, tiga sakelar Pengaturan, pilihan arah transaksi manual, perubahan badge Analisis, serta status sinkronisasi merespons di browser. Simpan, izin, Gmail, analisis, dan penghapusan memerlukan integrasi sesuai kontrak saat implementasi. Pada ekspor, **Hubungkan Gmail** dan **Lewati** sama-sama menunjuk Ringkasan.


## R-06 · Penyederhanaan Detail Transaksi

**Keputusan pemilik, 4 Desember 2026 WIB.** Hapus kartu **Asal data**, kartu **Jejak Audit**, kolom **Tambahan**, dan sakelar **Transfer antar rekening sendiri** dari Detail Transaksi. Gunakan ilustrasi Detail dalam R-02 sebagai acuan. Banner saran AI yang belum dikonfirmasi dan banner Mode server telah dicakup oleh keputusan UI sebelumnya.

- **§3.6 dan §4.1.** Ubah FR-27 agar informasi sumber dapat dipakai untuk menyaring daftar, sementara Detail menampilkan informasi inti dan tindakan yang tersedia untuk transaksi tersebut. Selaraskan FR-61 dan AC06 agar Detail tidak diwajibkan menampilkan atau menyunting kolom Tambahan. Penyimpanan atribut yang telah didukung, provenance impor, dan jejak audit tetap mengikuti kontrak backend. Ketentuan transfer antar-rekening sendiri tetap mengikuti FR-93.
- **§2.6.3.** Panduan mengarahkan pengguna ke nominal, tanggal, kategori, catatan, serta tindakan ubah dan hapus yang tersedia. Uji bahwa keempat komponen yang dihapus tidak muncul dan bahwa edit kategori serta konfirmasi hapus masih dapat dilalui sesuai hak pengguna.
- **Lampiran B1 dan B3.** Pertahankan UC04.1 (lihat daftar/detail) dan UC04.6 (ubah transaksi atau koreksi anotasi) pada A1-04 dan A1-12. Gunakan deskripsi yang membatasi tindakan Detail pada aksi yang dapat dilakukan pengguna. A3-02 memodelkan pencatatan transaksi manual.
- **API.** Gunakan GET/PATCH transaksi yang ada. Keputusan ini membatasi UI Detail dan tidak memerlukan penghapusan field kontrak atau migrasi.

### Naskah siap sisip untuk §3.6 dan §4.1

**FR-27.** Daftar Transaksi mendukung pencarian deskripsi serta filter bulan atau tanggal, bank, kategori, arah dan sumber dalam satu rentang paling lama 31 hari. Pencarian memakai kursor stabil dan menunjukkan saat hasil dapat dilanjutkan. Detail menyajikan nominal, tanggal, kategori, dan catatan yang tersedia serta tindakan yang diizinkan. Rincian asal data, jejak audit, kolom Tambahan, dan sakelar Transfer antar rekening sendiri dikeluarkan dari layar Detail.

**FR-61.** Transaksi dan Kategori dapat menyimpan atribut dinamis sesuai kontrak. Detail Transaksi menggunakan informasi inti dan tindakan yang diizinkan. Atribut tambahan yang tersimpan dipertahankan saat perubahan pada Detail tidak menyertakannya. Bank tetap relasi bertipe dan wajib divalidasi sesuai cakupan pemilik.

**AC06.** Uji pencatatan manual dengan bank aktif, pencarian dan penyaringan, perubahan kategori atau catatan, konfirmasi hapus, konflik revisi, dan isolasi pemilik. Periksa bahwa kartu Asal data, kartu Jejak Audit, kolom Tambahan, serta sakelar Transfer antar rekening sendiri tidak tampil. Periksa bahwa menyimpan perubahan melalui Detail mempertahankan data asal, audit, dan atribut yang sudah disimpan.

**§4.1.** Detail Transaksi menampilkan informasi inti, tindakan ubah yang diizinkan, serta konfirmasi hapus. Daftar Transaksi menyediakan filter sumber. Pengaturan menyediakan pengelolaan izin aktif, bank dan privasi.

## R-07 · Widget Ringkasan 2×2

**Keputusan pemilik, 4 Desember 2026 WIB.** Saat data tersedia, widget **2×2** hanya menampilkan **nama bank dan arus kas bersih**. Tampilan **4×2** mengikuti kebutuhan kartu ringkasan yang berlaku.

- **§3.10 dan §4.1.** Perjelas FR-100 dan AC10 per ukuran. Untuk 2×2, verifikasi nama bank dan nilai bersih bertanda. FR-101 dan FR-102 tetap mengatur kesesuaian bank, bulan WIB, revisi dan status aman, serta tujuan ketukan. Bulan tetap digunakan untuk perhitungan dan pembukaan Ringkasan.
- **§2.6.3.** Panduan menjelaskan isi widget 2×2 dan ketukan menuju Ringkasan bank yang dipilih. Pertahankan gambar yang sudah menunjukkan kedua ukuran.
- **Lampiran B1 dan B3.** A1-09 dan A1-12 mempertahankan use case pasang, pilih bank, lihat, dan buka Ringkasan dari widget. Cantumkan aturan isi per ukuran pada deskripsi UC09.3. A3-05 menurunkan tampilan 2×2 dari hasil ringkasan yang sama dan mencakup tujuan ketukan serta verifikasi sesi sesuai FR-101.
- **API.** Gunakan ringkasan per bank serta nama bank dari pilihan pengguna. Android memilih dua nilai yang ditampilkan tanpa endpoint atau skema baru.


### Naskah siap sisip untuk §3.10 dan §4.1

**FR-100.** Pengguna dapat memasang satu atau lebih widget, masing-masing tertaut ke satu bank. Dalam keadaan data tersedia, widget 2×2 menampilkan nama bank dan arus kas bersih bertanda. Widget 4×2 menampilkan nama bank, bulan dalam WIB, pengeluaran bruto, pemasukan bruto, arus kas bersih bertanda, serta perbandingan periode bila tersedia dan sebanding.

**FR-101.** Setiap widget menggunakan perhitungan dan revisi yang sama dengan Ringkasan untuk pemilik, bank, dan bulan WIB yang sama. Ketukan membuka Ringkasan bank dan bulan terkait setelah sesi serta pemilik diverifikasi.

**FR-102.** Widget menampilkan keadaan yang sesuai saat pengguna belum masuk, data sedang dimuat, data kosong, hasil usang atau luring, atau terjadi kegagalan. Setelah keluar, pergantian pemilik, atau penghapusan ruang kerja, salinan data pemilik sebelumnya dibersihkan.

**AC10.** Uji widget 2×2 dengan arus kas positif, nol, dan negatif. Cocokkan nama bank dan nilai bersih dengan Ringkasan. Uji widget 4×2 terhadap nilai bulan, pengeluaran, pemasukan, arus kas bersih dan pembanding. Verifikasi pergantian bulan WIB, status luring atau usang, ketukan setelah sesi diverifikasi, beberapa widget, dan pembersihan data saat pemilik berganti atau keluar.

**§4.1.** Pengguna memilih satu bank untuk setiap widget. Ukuran 2×2 menyajikan nama bank dan arus kas bersih. Ukuran 4×2 menyajikan ringkasan yang lebih lengkap sesuai FR-100.

## R-08 · Status Penghapusan Ruang Kerja

**§3.9 dan FR-47.** Layar konfirmasi menjelaskan data yang terdampak, tenggat penghapusan, dan masa simpan cadangan sesuai kebijakan. Pengguna mengetik HAPUS, lalu memilih tindakan verifikasi dan penghapusan. Android meminta autentikasi ulang menggunakan identitas Google yang sama. Permintaan dikirim setelah konfirmasi eksplisit dan verifikasi berhasil. Pembatalan atau kegagalan tidak memulai penghapusan.

**FR-48 dan §4.1.** Respons HTTP 202 membuka layar terpisah **Status Penghapusan** dan menampilkan **Permintaan diterima**. Status API `PENDING` ditampilkan sebagai **Sedang diproses** dan `COMPLETED` sebagai **Penghapusan selesai**. Sesi, data lokal pemilik, dan tautan perangkat dibersihkan sesuai kebijakan. Kuitansi disimpan secara privat agar pengguna dapat memeriksa status saat sesi sudah berakhir. Jika pembacaan status gagal, tampilkan pesan dan tindakan coba lagi.

**API.** `POST /v1/deletion-requests` mengembalikan status awal serta kuitansi. `GET /v1/deletion-receipts/{token}` membaca status berdasarkan kuitansi. Kode konfirmasi UI HAPUS menghasilkan nilai konfirmasi API yang ditetapkan dalam kontrak. Rujuk [R-03](#r-03--dokumentasi-api-swagger) untuk payload.

**SLA penghapusan data aktif.** Kode rilis `4d025dc` menetapkan `DeletionSLADays = 7` dan mengembalikan `slaDays: 7` saat menerima permintaan baru. Pencabutan sesi dilakukan saat permintaan diterima. Proses internal `POST /v1/internal/sweep` dapat langsung menyelesaikan permintaan `PENDING` saat dijalankan. Verifikasi operasional SLA memerlukan bukti jadwal eksekusi yang aktif dan penyelesaian sebelum tenggat pada host rujukan.

**Masa simpan cadangan.** Baseline SRS dan OpenAPI rilis menetapkan pengungkapan masa simpan cadangan tanpa mencantumkan durasinya. Prototipe menampilkan tenggat maksimal 7 hari untuk data aktif dan menerangkan kedaluwarsa cadangan dalam bagian tersendiri. Saat implementasi, tampilkan masa simpan dari kebijakan operasional yang disetujui sebelum konfirmasi.

**Penerimaan.** Uji tombol terkunci sebelum input HAPUS, pembatalan, salah akun Google, respons 202 yang membuka layar status, pemeriksaan dengan kuitansi setelah sesi dicabut, status proses dan selesai, serta kegagalan sementara saat membaca status. Gunakan prototipe dan gambar pada §2.6.3 hanya untuk tinjauan tampilan.

**Diagram.** A3-08 memodelkan konfirmasi, verifikasi, permintaan diterima, serta status melalui kuitansi. UC11.6 pada A1-11 dan A1-12 menunjukkan pemantauan tersebut.

## R-09 · Usulan revisi dari verifikasi Sprint 5, 6–8 Desember 2026

**Status: sebagian diputuskan Lead dan diimplementasikan di branch kerja; penerapan ke SRS Lock
tetap menunggu persetujuan pemilik/PM.** Catatan ini merangkum temuan verifikasi pada kode
`3a4bf82`, APK `2f049613`, dan backend rujukan `4d025dc`, lalu diperbarui dengan remediasi
Android `d1f918b` (pemilih tanggal `99ef67e`, pembersihan hari `c5b7003`), backend
`work/sprint5-r08` `6df8929`, `work/sprint5-api` `dea2c35`, dan integrasi
`work/sprint5-integration` `bafb011` (`2222abd`, `e484bd1`, `7b9a336`). Verifikasi 8 Desember 2026
menambahkan integrasi `33962f9` (release pair + privacy + Gmail recovery), APK `02c699bd…`, dan
bukti perangkat FR-27 `672eac3`. Verifikasi 9 Desember 2026 menambahkan Android `012ad6c` (kuitansi
`CANCELLED`, APK `25323359…`), backend kode `7a574f6` (rilis tiga binary, harness 18/133), docs
`821cb3d`/`73bc085`, dan QA independen yang memverifikasi hash binary, tes privacy/migrasi 036,
serta perangkat Xiaomi. Penutupan malam 9 Desember 2026 menambahkan Android `ddd9908`+`89bba97`
(kartu Settings per-owner dan akses ulang CANCELLED di Xiaomi; 857 tes/0; APK `17a6ceb3…`), QA
final independen yang memverifikasi `89bba97`/APK final, docs backend `8e5a0b5`, verifikasi live
schema 36/checksum/sweep, `cancel --apply` yang sudah dijalankan (request `CANCELLED`,
`pending=0`, satu audit), recovery 26 transaksi pasca-4 Des
(7 + 19), dan tiga email bank alami baru dengan event/delivery `SENT`. Deploy kandidat 9 Desember
2026 dijalankan setelah persetujuan pemilik (run `48252147904`, release
`73bc085…-48252147904-1`); tidak ada sweep host atau perubahan data nyata selain migrasi yang
dipicu deploy. Tampilan visual/tap notifikasi FCM dan uji `COMPLETED` dengan akun uji kosong tetap
terbuka.

### R-09a · FR-27 filter hari

- **Lokasi:** SRS Lock halaman FR-27 dan AC06; `GET /v1/transactions` pada
  `internal/httpapi/openapi.json` dan `internal/httpapi/handlers_data.go`.
- **Temuan:** SRS meminta filter “bulan atau tanggal”. API aktif hanya menerima `month`; Android
  memfilter `dayIso` secara lokal di atas halaman yang sudah dimuat dan tidak punya entry point
  tanggal. Hasil satu hari karena itu belum tentu lengkap.
- **Usulan bahan:** tambah `day=YYYY-MM-DD` (atau `from`/`to` inklusif) yang wajib berada di dalam
  `month` dan jendela retensi; masukkan ke `cursorScope`; tambah pemilih hari di UI. Alternatif:
  pertahankan filter bulan dan hapus klaim filter tanggal dari acceptance.
- **Keputusan:** pilih `day` server-side (rekomendasi) atau terima filter bulan. Jika `day`
  dipilih, perubahan menyentuh backend, OpenAPI, cursor, UI, dan tes.
- **Status 6 Desember 2026 — diputuskan Lead dan diimplementasikan.** `day` opsional,
  `YYYY-MM-DD` WIB, satu hari penuh `[00:00, 24:00)`, wajib di dalam `month` dan retensi,
  `400 invalid_request` bila tidak valid, masuk `cursorScope`, dan difilter server sebelum
  pagination. Backend `dea2c35`, Android `99ef67e` + `c5b7003` + `d1f918b`, tes store/handler/Android
  PASS. Gate live **PASS** pada 6 Desember 2026: host menyajikan `day` sebagai `$ref`
  `#/components/parameters/Day` (pemeriksaan nama inline sebelumnya keliru), dan APK `d1f918b`
  membuktikan 4 Des → 6 baris, 3 Des → 2 baris, serta hapus chip memulihkan daftar bulanan.
  Penerapan ke SRS menunggu persetujuan pemilik.
- **Status 8 Desember 2026 — verifikasi ulang PASS pada perangkat.** APK `02c699bd…` (identik dengan
  baseline) dipasang di Xiaomi `21061119AG`; filter hari dikirim ke server sebelum pagination,
  menghapus chip memulihkan daftar, dan detail serta pagination berjalan. Suite 838 tes lulus dan
  lint 0 error. Bukti: `docs/reports/evidence/ANDROID_FR27_SECURITY_2026-12-08.md` (`672eac3`).
  Catatan residual: membuka detail lalu kembali menghapus chip hari; ini di luar tiga acceptance
  FR-27 dan dicatat sebagai temuan UX, belum diubah.

### R-09b · Duplikat tampilan 13 November

- **Lokasi:** pipeline impor Gmail dan dedupe `source_ref`/fingerprint di backend; daftar Transaksi
  Android.
- **Temuan:** dua baris 13 Nov memiliki signature tampilan identik dan dipisahkan satu baris.
  Klien sudah membuang ID yang sama saat pagination, jadi ini bukan duplikat halaman; kemungkinan
  dua record impor berbeda. DB aplikasi terenkripsi sehingga record-level belum terbukti.
- **Usulan bahan:** audit `source_ref`/fingerprint dan, bila terbukti duplikat, perbaiki dedupe
  impor di backend. Jangan menambah dedupe konten di klien karena dapat menyembunyikan transaksi
  sah. Acceptance FR-27 “tanpa duplikat” harus dipersempit sampai audit selesai.
- **Status 6 Desember 2026 — audit read-only selesai, belum terbukti defect backend.** Hasil ada di
  `docs/operations/DUPLICATE_IMPORT_AUDIT.md` (`work/sprint5-api`). Tes sintetis menunjukkan replay
  identitas yang sama tidak menghasilkan dua baris; kandidat penyebab adalah `sourceRef` yang tidak
  dikirim pada impor EMAIL. Koreksi baris historis dan audit record-level memerlukan akses DB
  terenkripsi dan persetujuan pemilik. Tidak ada dedupe tampilan di Android.
- **Status 8 Desember 2026 — belum terbukti duplikat backend; audit record-level BLOCKED.** Akses
  DB host belum tersedia, jadi `source_ref`, fingerprint, dan riwayat impor dua baris 13 November
  belum dapat dibaca. Bukti yang ada menyebut kedua baris sebagai entri `MANUAL` `UAT-nav-C` tanpa
  identitas Gmail, sehingga dedupe impor tidak berlaku. Tidak ada koreksi data yang dilakukan;
  koreksi nyata memerlukan persetujuan terpisah.
- **Status 9 Desember 2026 — audit live selesai; bukan duplikasi impor.** Database host UAT
  (schema 36) menyimpan 8 baris `EMAIL` pada 13 November dan 0 baris `MANUAL`; pasangan manual
  historis tidak lagi ada. Satu kelompok duplikat menit yang tersisa berisi dua baris `EMAIL`
  dengan dua fingerprint dan dua `source_ref_hash` berbeda, keduanya dibuat pada batch yang sama.
  Tidak ada bukti replay; tidak ada baris yang dikoreksi atau dihapus. Hasil lengkap ada di
  `docs/operations/DUPLICATE_IMPORT_AUDIT.md` repo backend. Keputusan wajib-`sourceRef` untuk klien
  lama tetap menunggu Lead.

### R-09c · Semantik retry kategori

- **Lokasi:** FR-67/FR-79; `POST /v1/category-jobs`, `POST /v1/category-jobs/drain`; tombol status
  dan FAB “Kategorikan dengan AI”.
- **Temuan:** tombol “Coba kategorisasi lagi” tidak memulihkan error setelah 2 dan 10 detik; tidak
  ada state progres yang terlihat. Jalur status memakai `runIfConnected` (enqueue + drain),
  sedangkan FAB memakai `classifyAll` yang me-reset job `FAILED`. Retry status tidak memicu sync
  Gmail (benar), tetapi hasil klasifikasi belum terbukti.
- **Usulan bahan:** satukan semantik retry status dan FAB; putuskan apakah retry boleh memaksa
  window (`ignoreDue`) atau labelnya “Periksa status” dengan `nextDue`. Dokumentasikan
  `POST /v1/category-jobs` di OpenAPI.
- **Status 6 Desember 2026 — label jujur dipilih sementara.** Tombol status menjadi “Periksa status
  kategori” dengan penjelasan bahwa tindakan membaca/mengantrekan ulang, bukan memaksa provider
  atau sync Gmail. `drain` tetap dipanggil; tes membuktikan tidak ada panggilan Gmail. Kebijakan
  biaya/cooldown/idempotensi/consent tidak berubah. `d1f918b` memetakan job `FAILED` ke
  `NEEDS_ATTENTION`, membaca `cached`, dan memparse body budget `{error,jobs}`; saat antrean kosong
  panel tidak merender tombol retry (perilaku benar). Apakah tombol harus memaksa retry (jalur FAB)
  tetap keputusan pemilik.
- **Status 8 Desember 2026 — PASS pada perangkat.** Tombol memanggil `POST /v1/category-jobs/enqueue`
  lalu `drain` dan membaca state job dari server; tes membuktikan 0 panggilan Gmail sync/status dan
  tidak ada perubahan cooldown maupun batas biaya. Keputusan retry paksa tetap milik pemilik.

- **Stabilisasi 1 Januari 2027 WIB.** Jalur pemeriksaan kategori memakai kelompok maksimal 50 ID,
  memindai jendela retensi kalender termasuk bulan batas, dan meneruskan kegagalan pemindaian
  ke status perlu perhatian. Percobaan ulang mengandalkan deduplikasi server. Penerimaan
  perangkat dan QA independen masih menunggu verifikasi. Semantik retry paksa tetap terbuka.

### R-09d · R-08 kelengkapan penghapusan, sweep, dan cadangan

- **Lokasi:** FR-47/FR-48/FR-54; `internal/store/deletion_sweep.go`,
  `internal/store/gmail.go`, `internal/store/notifications.go`.
- **Temuan kritis:** sweep `COMPLETED` menghapus transaksi, kategori, job, dan analisis, tetapi
  tidak menghapus `gmail_connections`, `gmail_sync_jobs`, `notification_events`,
  `notification_deliveries`, `device_registrations`, `user_banks`, atau `bank_import_sources`.
  Setelah guard deletion berhenti, worker Gmail masih dapat memilih koneksi `ACTIVE` dan
  mengimpor ulang atau mengirim notifikasi untuk owner `DELETED`. Ini melanggar FR-48/FR-54.
- **Temuan operasional:** `COMPLETED` hanya tercapai lewat `POST /v1/internal/sweep`; tidak ada
  scheduler in-repo dan bukti jadwal host belum tersedia.
- **Temuan kebijakan:** SRS menuntut pengungkapan masa simpan cadangan, tetapi belum ada durasi
  yang disetujui. Copy aplikasi menyebut 24 bulan, sedangkan NFR-15 menyebut 12 bulan.
- **Usulan bahan:** hapus/invalidasi seluruh material terkait saat sweep, atau blokir worker untuk
  owner `DELETED`; sediakan sweep terjadwal dan bukti `COMPLETED`; tetapkan durasi cadangan dan
  samakan copy. Ini blocker deploy backend, bukan perubahan Android.
- **Status 6 Desember 2026 — diperbaiki di branch kerja; live BLOCKED.** `work/sprint5-r08`
  `6df8929` menghapus seluruh tabel owner-bound dalam satu transaksi, mencabut sesi/refresh token,
  mempertahankan `users` `DELETED`, `deletion_requests`, receipt, consent, dan agregat `scope='*'`,
  serta mempertahankan `bank_catalog`/`bank_import_sources`. Guard ditambahkan pada klaim Gmail,
  sebelum provider, saat simpan, due notification, dan `NotifyImported`. `2222abd` menutup batas
  `202`: bearer lama `401`, login kata sandi/Google/link `403 deletion_pending`, refresh `401`, dan
  klaim kategori/Gmail berhenti. `cmd/sweep --dry-run|--once` dan worker terjadwal tersedia; tick
  pertama hanya melaporkan agregat. `7b9a336`/`bafb011` membangun dan memasang `pam-sweep` bersama
  `pam-api`, serta mendokumentasikan residual: email `admin_invitations`, pseudonim
  `login_attempts`, metadata `admin_audit`, grant OAuth/watch Google, concurrency libSQL, dan
  `--once` yang memproses semua `PENDING`. Tes dua pemilik, job queued/claimed, replay, rollback,
  concurrent, dan last-admin PASS; integrasi `bafb011`. Bukti live `COMPLETED` dan aktivasi sweep
  host tetap **BLOCKED** sampai ada akun uji kosong, preflight `PENDING` agregat, dan otorisasi
  pemilik. Durasi cadangan belum ditetapkan. Teks `deletion_retention` Android diselaraskan dari
  klaim “24 bulan” menjadi “jendela setahun bergulir” sesuai NFR-15; copy status `COMPLETED` tetap
  menyatakan cadangan mengikuti masa simpan yang berlaku tanpa menyebut angka, sehingga kebijakan
  cadangan tidak dikarang.
- **Status 8 Desember 2026 — prosedur pembatalan tersedia; sweep tetap OFF.** Pemilik memutuskan
  mempertahankan akun, sehingga lane privacy menyiapkan migrasi `036` (state `CANCELLED` serta
  `cancelled_at`/`cancel_reason`/`cancelled_by`), command `pam-privacy` dengan CAS
  `id + owner_id + state='PENDING'`, dan satu baris `admin_audit` dalam transaksi yang sama. Tes
  isolasi membuktikan replay idempoten, owner lain tetap `PENDING`, transaksi/Gmail utuh, dan guard
  Gmail terbuka kembali. UAT execution **AWAITING OWNER APPROVAL**; preflight antrean `PENDING`
  agregat dan `COMPLETED` live tetap **BLOCKED** tanpa host. Durasi cadangan belum ditetapkan.
- **Status 9 Desember 2026 — verifikasi independen PASS; eksekusi UAT tetap menunggu.** QA independen
  mengulang tes targeted privacy (4 CLI + 3 store), membuktikan `schemaReady=false/true` pada schema
  35/36, dry-run tidak menulis, apply sintetis menghasilkan satu `CANCELLED` + satu `admin_audit`,
  replay idempoten, dan migrasi 036 menyalin tiga baris lama verbatim termasuk `completed_at`.
  Temuan rendah dicatat di `PRIVACY_CANCEL_2026-12-08.md` §7.1. Deploy + migrasi 036 sudah
  dijalankan 9 Des (run `48252147904`); verifikasi schema 36 eksplisit dan `audit`/`cancel --dry-run`
  menunggu operator, sedangkan `cancel --apply` akun utama tetap **AWAITING OWNER**. Sweep OFF;
  tidak ada data nyata berubah selain migrasi yang dipicu deploy.
- **Status 9 Desember 2026 malam — pembatalan live PASS; akses ulang kuitansi PASS perangkat.**
  `pam-privacy schema --require 36` mengembalikan `schemaVersion=36`, `migration036Applied=true`;
  `audit` menunjukkan owner `ACTIVE`, `pendingRequestCount=0`, satu request `CANCELLED`
  (`cancelledAt` 15.45.41 WIB, `completedAt=null`), satu audit `deletion.request.cancel`. Tiga
  checksum binary host cocok dan sweep tetap OFF. Android `ddd9908` menambahkan kartu baca-saja
  **Status penghapusan** di Settings; `89bba97` menutup fallback lintas-owner sehingga route yang
  menyebut owner tidak pernah membuka kuitansi akun lain. Di Xiaomi, kartu tampil, layar
  **Penghapusan dibatalkan** terbuka, **Periksa Status** tetap CANCELLED, dan kembali mengarah ke
  Settings; hash kuitansi tidak berubah dan DB tetap satu request tanpa permintaan baru. Jalur
  signed-out murni masih memakai `readLast()` tanpa pintu UI; copy tombol kembali perlu
  diselaraskan. Uji `COMPLETED` live tetap **BLOCKED** (akun uji kosong, DB terisolasi, preflight,
  otorisasi sweep).

### R-09e · Rute kata sandi dan schema OpenAPI

- **Lokasi:** AC01/FR-51; `POST /v1/accounts`, `POST /v1/sessions`, schema `DeletionRequest`.
- **Temuan:** kedua rute tetap ada di OpenAPI sebagai dev-only dan 404 di produksi; AC01 dapat
  dibaca sebagai larangan total. Handler 201 register mengembalikan objek akun, sedangkan OpenAPI
  menjanjikan `AuthSession`. `aggregatesDeleted` adalah integer di handler tetapi boolean di
  schema.
- **Usulan bahan:** putuskan apakah rute dev-only dipertahankan dengan pengecualian AC01 atau
  dikeluarkan dari OpenAPI rilis; perbaiki schema 201 register dan tipe `aggregatesDeleted`.
  Tidak perlu menambah forgot/reset/change password.
- **Status 6 Desember 2026 — schema diperbaiki; rute dev-only dipertahankan sementara.** `dea2c35`
  mengubah `201 POST /v1/accounts` menjadi `AccountCreated`, `aggregatesDeleted` menjadi integer,
  mendokumentasikan endpoint kategori dan `day`, dan menambah tes kontrak terhadap respons aktual.
  `e484bd1` menyelaraskan `Transaction` (parser/provenance/`deletedAt`) dan `Category`
  (atribut JSON, `createdAt`/`updatedAt`) serta menambah `TestOpenAPIResourcesCoverEveryHandlerField`.
  Rute kata sandi tetap terdokumentasi sebagai dev-only; tes profil rilis memastikan `404` dan
  rilis Android tetap Google-only. Keputusan menghapus rute dari artefak rilis menunggu pemilik.
- **Status 8 Desember 2026 — kontrak rilis dipisahkan dari OpenAPI host.** Indeks spesifikasi kini
  menautkan dua sumber terpisah: kontrak rilis `de2567b`/handler `4d025dc` dan OpenAPI host UAT
  `273344b`. Verifikasi: host dan kandidat `10fca93` sama-sama menyajikan 48 path; 17 operasi
  berbeda dari publikasi `de2567b` pada detail dokumentasi/handler, dan 1 operasi
  (`/v1/category-jobs`) berbeda live→kandidat. Tidak ada klaim bahwa host sama dengan kontrak rilis.

### R-09f · Pemulihan impor Gmail setelah 4 Desember

- **Lokasi:** worker DELTA/recovery Gmail, checkpoint, jendela retensi, dan notifikasi FCM.
- **Temuan:** sinkronisasi sukses terakhir 4 Desember 2026 22.28 WIB; job DELTA berikutnya gagal
  `history_expired` sebelum request hapus dibuat. Database belum memiliki transaksi impor setelah
  4 Desember. Audit Gmail menemukan 13 kandidat Mandiri dan 1 Jago sejak 5 Desember, tetapi jumlah
  kandidat bukan bukti kelayakan parser.
- **Usulan bahan:** bedakan 404 `history.list` dari 404 satu pesan; pulihkan dari timestamp sukses
  terakhir yang benar-benar berhasil; lewati pesan hilang dengan kode; replay tanpa duplikat;
  pertahankan batas retensi, filter bank aktif, dan semantik FCM recovery.
- **Status 8 Desember 2026 — perbaikan kode dan tes PASS; live BLOCKED.** Root cause: semua 404
  dipetakan sebagai kursor kedaluwarsa, sehingga 404 satu pesan menghentikan halaman dan checkpoint
  tidak maju; status juga sempat menstempel sukses untuk pekerjaan yang tidak memverifikasi kursor.
  Perbaikan memisahkan `history.list`/`messages.get`/`users.stop`, mencatat skip `message_missing`,
  dan memakai penyelesaian DELTA bersih minus satu detik (atau `connected_at`) sebagai anchor.
  Lima belas tes recovery, `go vet`, seluruh tes Go, dan race subset PASS. Live import tetap
  **BLOCKED** oleh request `PENDING`, persetujuan tindakan data, dan akses host. Kandidat read-only
  `[2026-12-05, 2026-12-09)`: Mandiri 10 pada halaman (`has_more=true`, batas bawah) dan Jago 4;
  angka ini bukan total dan bukan bukti kelayakan parser. Tidak ada email/data yang diubah.
- **Status 9 Desember 2026 — verifikasi ulang PASS; live tetap BLOCKED.** Worktree `75204de`
  (merge `33962f9`): 15/15 tes recovery, `internal/gmail` 133 PASS/0 FAIL/1 skip, `-race` paket
  gmail PASS, `gofmt`/`vet` bersih. Enam perilaku inti terverifikasi. Koreksi dokumen: jalur gagal
  menulis `last_sync_at` (hanya `last_success_at` yang dijamin tidak maju), baseline `historyId`
  disimpan sebelum replay (hanya kursor maju yang menunggu), dan "satu delivery" berarti per device
  aktif. Risiko live: query `after:<epoch>` belum divalidasi ke Gmail nyata; bila `seen=0` padahal
  kandidat ada, run harus dihentikan, bukan dianggap sukses. Residual kode: replay untuk bulan di
  luar retensi dapat menahan job. Binary sudah ter-deploy 9 Des (run `48252147904`), tetapi live
  tetap **BLOCKED** oleh request `PENDING`, persetujuan tindakan data, dan akses host.
- **Status 9 Desember 2026 malam — recovery live PASS; FCM tampilan BLOCKED.** Setelah request
  `CANCELLED` dan guard Gmail terbuka, job DELTA panjang menyelesaikan `seen=261`, `imported=17`,
  `duplicate=0`, `skipped=244`, `attempts=2579`; backfill 13 bulan menambahkan 43 baris. Ledger
  pasca-4 Des menjadi 7 baris pada 4 Des + 16 baris pada 5–9 Des, lalu bertambah tiga email bank
  alami baru (19.19/19.37/20.30 WIB) sehingga total 26 (7 + 19: 3/3/2/6/5). Cursor maju, 0 job
  terbuka, 0 kelompok fingerprint duplikat, dan alasan skip tercatat. Server FCM membentuk 13
  event/13 delivery `SENT`; 26/26 transaksi tepat satu event. Service FCM perangkat berjalan
  20.44.23 dan notifikasi tercatat dibuat, tetapi APK final dipasang 20.46.56 sehingga notifikasi
  terhapus sebelum screenshot/tap. Karena itu gate tampilan visual dan tap notifikasi tetap
  **BLOCKED**; yang terbukti adalah rantai server sampai service perangkat.

### Dampak pada keputusan yang sudah final

- **R-06 tetap berlaku:** kartu “Asal Data” dan “Jejak Audit” tidak ditampilkan; chip sumber tetap.
  Provenance bukan lagi celah FR-27.
- **R-08 tetap berlaku:** alur 202 → Status Penghapusan → `PENDING`/`COMPLETED`, kuitansi, dan
  pencabutan sesi. Yang baru adalah kewajiban membersihkan material terkait dan menyediakan sweep
  terjadwal.

## Pemetaan penerapan SRS Lock

| Tujuan | Bahan yang diterapkan |
|---|---|
| §2.6.1 README | Naskah dan tautan pada R-04. |
| §2.6.2 Swagger | Naskah R-03, OpenAPI yang dipatok dan bukti penerimaan yang sesuai. |
| §2.6.3 Panduan Penggunaan | Salin R-02 beserta gambar dan keterangan. |
| §3.1 dan AC01 | Gunakan naskah R-05. |
| §3.6 dan AC06 | Gunakan naskah R-06. |
| §3.9 dan FR-47/FR-48 | Gunakan naskah R-08. |
| §3.10 dan AC10 | Gunakan naskah R-07. |
| §4.1 Antarmuka | Terapkan naskah R-05 sampai R-08 pada baris layar yang terkait. |
| B1, B2, B3 dan B4 | Sisipkan gambar Draw.io R-01/R-05 dan entri Kamus Data R-01. |
| Daftar isi dan keterlacakan | Perbarui nomor halaman, judul gambar, rujukan FR/AC dan daftar perubahan dari template SRS. |

**Pemeriksaan kesiapan, 4 Desember 2026 WIB.** Naskah R-01 sampai R-08 tersedia. Pemeriksaan memuat 27 gambar diagram, 16 ilustrasi panduan, satu gambar Swagger, serta gambar pada kedua README. Daftar 61 operasi pada R-03 cocok dengan OpenAPI publikasi `de2567b` yang dilengkapi dari handler rilis `4d025dc`. Kedua tautan README sudah dipatok ke commit yang terpublikasi.

**Ketentuan operasional.** Masa simpan cadangan mengikuti kebijakan operasional yang disetujui untuk R-08. Gunakan identitas rilis dan batas bukti uji perangkat pada R-03.

**Artefak SRS Lock, 4 Desember 2026 WIB.** [SRS LOCK PDF](../../../output/documents/SRS%20LOCK.pdf) dibuat dari template SRS v0.3. Hasil 134 halaman memuat 59 entri daftar isi, 27 diagram, 16 ilustrasi panduan dan 61 operasi API. Tautan README dan OpenAPI memakai commit publikasi yang diverifikasi. Masa simpan cadangan dan verifikasi jadwal pembersihan pada host tetap dicatat sebagai ketentuan operasional.

## R-11 · Stabilisasi v1.0.2

- **Lokasi:** FR-67/79, FR-94, FR-69/71, NFR-11/15/23/29/30, BR-03 dan AC08.
- **Perubahan kandidat:** batas antrean kategori, pemindaian retensi, pelaporan kegagalan,
  refund lintas periode dan bank, serta asal kategori pada perubahan nonkategori.
  Backend menyiapkan alat snapshot SQLite terenkripsi dan evaluator T12 luring.
- **Batas:** tidak menambah fitur. Pembelajaran personal R-10 tetap menjadi rencana terpisah.
  Evaluasi T12 berlabel manusia, retensi cadangan operasional, penerimaan Xiaomi,
  dan verifikasi QA independen memerlukan bukti tersendiri.
- **Status 1 Januari 2027 WIB:** implementasi dalam branch
  `fix/finance-mobile-stability`. Hasil pengujian dicatat pada indeks sprint.
  SRS Lock tetap menjadi baseline.

### Keputusan pemilik dan materi revisi 1 Januari 2027

- **FR-27, Detail dan panduan.** Daftar, Ringkasan, dan Detail memakai nama bank asal email bila teridentifikasi. Gunakan “Email Mandiri”, “Email Jago” atau “Email BRI”. Bila identitas tidak tersedia, gunakan “Email”. Transaksi manual tetap berlabel “Manual”.
- **FR-67–71, FR-79 dan AC08.** Transfer keluar yang teridentifikasi dicatat sebagai pengeluaran Transfer. Penerima pribadi tidak dikirim sebagai merchant ke AI. Untuk pengeluaran email yang memenuhi syarat tetapi ambigu, gunakan “Pengeluaran lain (sementara)” yang dapat dikoreksi. Bedakan keputusan lokal `RULE / provisional_other` dari hasil `LLM` dan konfirmasi `USER`. Hasil sementara tidak dihitung sebagai akurasi AI. Gangguan layanan, izin dan anggaran tetap dilaporkan. Satu pesan hasil menggantikan tumpukan alasan, menghilang otomatis dan dapat ditutup tanpa menggeser daftar.
- **FR-100–102 dan AC10.** Varian penilaian merender tampilan widget yang sama tanpa memulai WorkManager. Tidak ada perubahan isi atau navigasi widget yang diminta.

<a id="oi-27"></a>

## OI-27 · Kepatuhan akademik

**Keputusan pemilik 1 Januari 2027 WIB.** Pertahankan cakupan SRS. Dilarang menambah fitur untuk menutup selisih pedoman. Pada §6.5 ganti keterangan bahwa pedoman asli belum tersedia dengan hasil [audit enam halaman](../architecture/MIGRASI_PEDOMAN.md). FR-61, FR-63 dan AC06 tetap berlaku. Tidak ada perubahan diagram, entitas atau endpoint untuk mengejar rubrik.

**Naskah usulan §6.5.** Pedoman mewajibkan empat entitas terkait dengan field dinamis serta lima fitur yang masing-masing mendukung buat, baca, ubah, hapus dan cari. Finance Mobile memiliki relasi akun, bank pengguna, transaksi dan kategori. Kontrak atribut dinamis mencakup dua entitas. Dua fitur mendukung kelima operasi. Interpretasi D.5, selisih tiga fitur pada D.6, cakupan pemeriksaan Room pada D.8, dan penerimaan berkas privat untuk D.9 perlu dibahas dengan pengajar. Selisih ini tetap terbuka hingga ada keputusan akademik.
