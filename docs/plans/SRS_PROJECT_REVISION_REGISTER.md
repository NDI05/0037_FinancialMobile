# Register revisi SRS dan project PAM

30 November 2026 WIB · Bahan revisi pemilik · Acuan SRS v0.7 yang sudah dikumpulkan. Pemeriksaan sumber menggunakan Android `4dfb1b4` dan Go `54618f9`. Status implementasi didasarkan pada kode dan bukti tersimpan.

## Keputusan produk yang sudah dikunci

| Keputusan | Implikasi |
|---|---|
| Google adalah satu-satunya cara masuk dan daftar. | Tampilkan “Lanjutkan dengan Google”. Email boleh ditampilkan sebagai identitas akun. Tidak ada formulir email atau kata sandi PAM dalam alur masuk dan daftar. |
| Pemasukan selalu dicatat manual untuk Mandiri, BRI, dan Jago. | Impor otomatis hanya mencatat pengeluaran dari notifikasi pengeluaran berhasil yang didukung. Pemasukan, refund, atau dana balik yang diterima melalui email tidak membuat baris kredit otomatis. Refund manual tetap mengikuti aturan pengaitan di SRS. |
| Ringkasan punya kartu geser Mandiri, BRI, dan Jago. | Satu kartu per bank. Rekening dalam bank yang sama digabung per periode. Angka utama berupa jumlah transaksi unik tercatat. Tiga bank adalah target produk. Mandiri tahap awal, BRI serta Jago menyusul setelah masing-masing sumber dan format lolos validasi. |
| Widget dan notifikasi menjadi fitur PAM. | Tambahkan persyaratan formal menggunakan CR-010. Detail pengiriman latar dan pengujian menjadi bagian acceptance. |

## A. Revisi SRS

| Referensi | Perubahan yang dibutuhkan | Kriteria penerimaan yang harus tertulis |
|---|---|---|
| §3.1, §3.11, FR-51/53/57/72–74, OI-28 | Tetapkan alur Google Sign-In dan pendaftaran Google. Pensiunkan FR-51 untuk kata sandi sebagai jalur produk, sesuaikan FR-53 untuk pembatasan percobaan pada endpoint Google, dan pertahankan FR-57 untuk sesi PAM. Definisikan pendaftaran akun baru dan migrasi identitas lama. | Pengguna baru dan lama yang sudah tertaut masuk lewat Google. OAuth Gmail adalah persetujuan terpisah dengan pilihan tautkan atau lewati. Putus Gmail menghentikan impor, dan logout PAM mencabut sesi perangkat. |
| FR-73, FR-47, AC09/14 | Pertahankan syarat membuktikan kepemilikan akun lama sebelum penautan. Tetapkan alur migrasi yang diotorisasi pemilik. Penghapusan data memakai verifikasi Google yang baru dan konfirmasi eksplisit. | Identitas lama tetap memakai pemilik dan data yang sama. Akun lama yang belum tertaut punya jalur migrasi/dukungan yang sah. Penghapusan dapat dilakukan oleh pengguna Google-only. |
| FR-11–22, FR-26, FR-75–76, AC15, DR terkait | Tegaskan pemasukan manual untuk ketiga bank. Setiap pengeluaran hasil impor memerlukan pengirim, template, metode, tanggal, nominal, arah, dan status sukses yang sudah diverifikasi. | Satu notifikasi pengeluaran valid membuat maksimal satu baris. Notifikasi masuk, gagal, ambigu, atau belum didukung tercatat sebagai hasil lewati/tinjau sesuai mekanisme audit. Impor email tidak pernah membuat CREDIT. |
| FR-30–33, FR-77–78 | Pertahankan target tiga bank dan jumlah transaksi per kartu. Usulan tampilan “Ringkasan” dan “Rincian bulan” merinci bagaimana metrik wajib bisa diakses. Tentukan cakupan kartu vs metrik gabungan dan atribusi transaksi manual ke bank. | Jumlah kartu sama dengan jumlah pada daftar transaksi bank dan bulan yang sama. Gross masuk/keluar menampilkan kontributor yang tepat. Perbandingan memakai periode, bank, definisi metrik, dan cakupan yang sebanding. |
| OI-25, BR-02/03 | Dokumentasikan batas perlakuan transfer sendiri lintas bank. Usulan interim mengikuti baseline. Gross tetap menghitung transaksi yang tercatat, transfer sendiri yang ditandai keluar dari nilai terklasifikasi, dan refund manual yang ditautkan mengikuti BR-03. | Dua sisi transfer tidak dilink otomatis dari nominal atau merchant. Perlakuan rekening lawan, transfer satu sisi, dan biaya transfer menunggu keputusan pemilik. |
| CR-010 W-01–03 | Tambahkan widget Android. Satu kartu bank per widget. Tampilkan nama bank, bulan WIB dan jumlah transaksi. Dukung state belum login, memuat, kosong, offline dan gagal. | Jumlah cocok dengan kartu Ringkasan untuk bank/periodenya. Tap membawa pengguna ke Ringkasan. Data pemilik lama hilang dari widget saat logout/ganti akun. |
| CR-010 N-01–03 | Tambahkan notifikasi impor baru yang bersifat opt-in. Kelompokkan transaksi per siklus setelah commit server. Notifikasi generik memiliki aksi ke detail atau daftar terkait. | Notifikasi tampil saat aplikasi ditutup normal pada perangkat uji dengan izin aktif. Uji bahwa backfill, replay, duplikat, dan entri manual tidak memicu notifikasi. Tap memeriksa sesi dan kepemilikan. |
| FR-67, NFR-15/23/29/31/32 | Nyatakan batas yang diukur. Riwayat setahun WIB, antrean kategori setelah backfill, pemulihan, benchmark dan pembiayaan pilot. Kondisi aktual dicatat sebagai bukti delivery. | Sukses impor dan backup terlihat dari bukti runtime. Klaim presisi dan biaya memerlukan hasil pengukuran. |
| Appendix A dan keterlacakan | Susun A1 Use Case, A2 ERD, A3 Activity, A4 Kamus Data. Perbarui kebutuhan, glosarium, daftar isi, matriks FR/NFR/AC, dan diagram untuk keputusan yang disahkan. | Gunakan skill Excalidraw proyek untuk sumber editable dan PNG. ERD dan Kamus Data membedakan skema yang sudah ada dari atribut atau entitas yang baru direncanakan. |

## B. Revisi project

| Prioritas | Area dan keadaan sekarang | Pekerjaan |
|---|---|---|
| 1 | Android masih punya form login/daftar. Go masih menerima login/daftar dengan kata sandi. Kode juga menautkan akun lama lewat email terverifikasi yang sama. | Terapkan Google-only pada Android dan backend. Pertahankan identitas yang sudah tertaut dan owner ID. Selesaikan migrasi akun belum tertaut sebelum menutup akses jalur lama. Gunakan verifikasi ulang Google untuk FR-47. |
| 1 | Parser Livin memakai penanda umum dan fallback DEBIT. API belum membawa identitas bank per transaksi. | Validasi template pengeluaran per bank dan metode. Tolak/lewati kredit dan hasil ambigu. Simpan sumber bank, metode, arah dan kategori secara terpisah. Dedupe memakai identitas sumber, lintas retry dan restart. |
| 1 | Kartu Mandiri memakai nominal dan agregat seluruh akun. Klik belum mengirim filter bank. Jago dan BRI masih contoh. | Tampilkan jumlah unik sebagai headline. API menghitung sesuai bank dan bulan, dengan cursor untuk daftar. Rekonsiliasi jumlah antara kartu, widget dan drill-down. Hapus angka contoh dari jalur data nyata. Tambahkan bank sesuai tahap validasi. |
| 2 | Ringkasan sudah memiliki API dan sebagian perhitungan, tetapi UI belum menampilkan seluruh FR-30/31. | Lengkapi gross masuk/keluar, arus kas bersih, perbandingan, kategori, total terklasifikasi, sumber, cakupan, manual dan tanpa kategori. Pastikan setiap metrik terhitung mempunyai drill-down atau rincian kontributor yang setara. |
| 2 | Widget Glance dan notifikasi lokal sudah ada. Bukti widget 2×2 di launcher adalah state belum login, dan notifikasi tunggal/kelompok memakai fixture. | Tambahkan atau lengkapi uji snapshot widget akun aktif, rollover bulan WIB dan logout. Tambahkan pengiriman latar backend, peristiwa tahan retry dan deduplikasi. Gunakan FCM sebagai usulan implementasi. |
| 3 | Gate produksi belum lengkap. | Uji onboarding Gmail dan delta Livin nyata saat aplikasi tertutup. Verifikasi restore dengan data uji yang sesuai, ekspor harian, target RPO/RTO, biaya hosting, aksesibilitas dan benchmark AI. OI-27 tetap perlu pemetaan pedoman asli D.5/D.6/D.9. |

## C. Revisi Markdown

| Berkas | Pembaruan |
|---|---|
| [README](../../README.md) dan [AGENTS](../../AGENTS.md) | Tunjuk SRS v0.7 yang dikumpulkan sebagai baseline sampai revisi disahkan. Ganti arahan aktif Pub/Sub dengan Gmail polling. Perbarui status merge Stitch dan tautan bukti. |
| [Roadmap](../08_ROADMAP.md), [matriks keterlacakan](../01_SCOPE_TRACEABILITY.md), dan prompt pengembangan lama | Tandai Node, IMAP, anggaran, lampiran, dan admin sebagai riwayat. Buat matriks aktif yang menunjukkan status requirement dan bukti terbaru. |
| [CR-009](../changes/CR_009_OPEN_GOOGLE_AUTH.md) | Catat bahwa pendaftaran email/kata sandi digantikan Google-only. Tandai aturan migrasi akun lama yang perlu diputuskan. |
| [CR-010](../changes/CR_010_DRAFT_HOME_WIDGET_TRANSACTION_NOTIFICATIONS.md) | Catat widget dan notifikasi lokal yang sudah dibuat. Pisahkan bukti fixture dari notifikasi latar yang masih terbuka. |
| [Rencana multi-bank](MULTI_BANK_AND_GO_DEPLOYMENT_PLAN.md) dan log delivery | Kunci tiga bank, jumlah unik, pemasukan manual, urutan aktivasi, rancangan bank pada transaksi manual dan status host uji. Catat kapasitas, biaya, operasional dan backup sebagai gate. |
| [Alur diagram SRS](../specifications/SRS_DIAGRAM_WORKFLOW.md) | Terapkan Excalidraw pada salinan revisi dan sertakan Kamus Data yang selaras. Simpan bukti dan tautan baru pada README dan log harian. |

## Fitur, mekanisme, dan informasi target

| Fitur | Mekanisme dan informasi pengguna |
|---|---|
| Akun dan privasi | Masuk/daftar Google, satu peran USER, sesi PAM, keluar, penghapusan data dengan verifikasi ulang. Akses hanya ke data pemilik. |
| Gmail dan status pembaruan | Gmail OAuth baca saja. Pengguna boleh lewati/putuskan. Server mengambil riwayat satu tahun ketika tersambung dan memeriksa perubahan sekitar 15 menit bila layanan hidup. Sheet status berisi progres, hasil, waktu percobaan/sukses, masalah dan tombol sinkronkan. |
| Transaksi | Pemasukan manual. Pengeluaran manual atau hasil impor dari sumber yang tervalidasi. Daftar, pencarian, periode, arah, sumber, kategori, detail, catatan dan koreksi sesuai kontrak. Kurangi risiko duplikat saat retry. |
| Kategori | Kelola kategori, koreksi kategori dan catatan. Saran AI mengikuti consent tersendiri dan pilihan manual tetap menang. Tampilkan status belum berkategori/perlu ditinjau tanpa memberi kepastian palsu. |
| Ringkasan | Bulan WIB, satu kartu geser per bank, jumlah unik, masuk/keluar tercatat, arus kas bersih, rincian kategori, riwayat, cakupan impor, manual dan belum berkategori. Data terbatas tidak mewakili saldo bank. |
| Analisis AI | Opt-in tersendiri, hanya agregat yang diizinkan dikirim. Tampilkan periode, hasil, cakupan, status provisional atau kedaluwarsa dan penanganan saat layanan tidak tersedia. |
| Widget dan notifikasi | Widget snapshot agregat per bank. Notifikasi otomatis untuk pengeluaran impor baru yang sudah tersimpan. Teks generik di layar kunci, aksi membuka data setelah verifikasi sesi. |
| Batas produk | Satu peran USER. Anggaran, lampiran, kamera/OCR, admin, pembayaran dan akses saldo bank berada di luar cakupan. Riwayat mengikuti satu tahun WIB dan pemilih periode menolak masa depan. |

## Tech stack dan batas integrasi

| Lapisan | Pilihan |
|---|---|
| Android | Kotlin, Jetpack Compose Material 3, Navigation Compose, ViewModel/StateFlow, Hilt, DataStore dan Android Keystore sesuai kebutuhan penyimpanan. Android Studio untuk UAT dan Gradle untuk build/lint. |
| Sesi dan identitas | Android Credential Manager untuk Google. Go memverifikasi identitas dan mengelola JWT PAM, refresh dan revokasi. Gmail OAuth terpisah dari sesi PAM. |
| Backend | Go `net/http`, REST JSON dan worker polling/antrean di repo backend terpisah. Jalur Android hanya berbicara ke API PAM untuk data finansial. |
| Penyimpanan | Turso/libSQL sebagai sumber data utama. Agregasi uang memakai integer minor IDR, revisi, owner scope, deduplikasi, dan jendela waktu WIB. Varian assessment tanpa Room/SQLCipher. |
| Impor | Gmail API `gmail.readonly`, backfill ditambah delta `history.list`. Parser khusus penyedia/template. Target awal Mandiri lalu BRI/Jago setelah acceptance sumber. |
| AI | Microsoft Azure Foundry, consent terpisah untuk kategori dan analisis. Batas biaya, request, batch, retry dan cache dari konfigurasi Go. |
| Widget dan notifikasi | Jetpack Glance dan Android Notification Channel. FCM sebagai usulan transport latar. Adapter dan konfigurasi nyata masih perlu implementasi/UAT. |
| Hosting dan verifikasi | Host uji Go terdokumentasi memakai Azure VM, systemd dan Caddy HTTPS. Periksa target biaya sebelum mengunci host rilis. Android Studio, unit test, lint, fixture E2E, HP fisik, restore terisolasi dan bukti per gate. |
| Desain dan dokumentasi | Stitch sebagai acuan visual, Compose untuk runtime, Excalidraw untuk diagram SRS, Word untuk SRS dan Kamus Data, Markdown untuk rencana/keputusan/bukti. |

## Kontrak informasi untuk ERD dan Kamus Data

| Kelompok data | Informasi yang perlu dijelaskan dalam revisi |
|---|---|
| Akun, identitas, sesi | Pemilik PAM, pasangan pengenal Google issuer/subject, status tautan, waktu sesi dan revokasi. Email berfungsi sebagai atribut akun. |
| Gmail dan pekerjaan impor | Koneksi pemilik, referensi mailbox dan grant yang terlindungi, cursor, periode WIB, status, hitungan disimpan/duplikat/dilewati/tinjau, percobaan terakhir dan sukses terakhir. |
| Bank, transaksi, kategori | Identitas sumber bank yang opsional bila belum diketahui, metode yang terverifikasi, waktu kejadian, arah, nominal dalam minor IDR, sumber manual/email, kategori pemilik, identitas deduplikasi, revisi, atribut yang diizinkan, dan soft delete. |
| Ringkasan dan analisis | Pemilik, bulan, cakupan bank, cakupan email, angka agregat, versi/revisi dataset dan hasil analisis yang menunjuk revisi tersebut. Definisikan jika angka dihitung saat diminta atau disimpan. |
| Consent dan penghapusan | Tujuan Gmail/AI, versi pemberitahuan, keputusan, waktu, permintaan penghapusan dan status penyelesaian. Tidak menyamakan izin Google Sign-In dengan izin Gmail. |
| Snapshot, perangkat dan event notifikasi | Snapshot agregat widget yang terikat akun. Jika FCM dipilih, definisikan registrasi perangkat, status opt-in, identitas event, kelompok transaksi, dan deduplikasi. Entitas dan field ini merupakan rancangan sampai kontraknya disahkan. |

## Detail usulan Ringkasan FR-30, FR-31 dan FR-32

[Mockup interaktif](../design/ringkasan-srs/ringkasan.html) · [Pratinjau dua layar](../design/ringkasan-srs/ringkasan-preview.png)

1. **Bagian atas** menunjukkan bulan dan kartu bank geser. Kartu menampilkan nama bank dan jumlah unik. Klik kartu membuka transaksi bank dan bulan tersebut. Memilih bank mempertahankan bulan.
2. **Tiga angka ringkas** membantu membaca bulan itu. Total Masuk dan Keluar adalah arus bruto sesuai catatan. Arus kas bersih adalah selisih masuk dan keluar. Jika biaya/transfer sendiri tampil dalam arus bruto, total terklasifikasi di rincian mengikuti aturan yang berbeda pada FR-29.
3. **Perbandingan** menampilkan selisih rupiah dan persentase untuk periode sebanding. Contoh pengeluaran Rp850.000 dibanding Rp1.000.000 menghasilkan Rp150.000 lebih rendah, atau turun 15%. Kalau bulan pembanding nol, tidak ada, atau cakupannya tidak sebanding, tampilkan “Perbandingan tidak tersedia”.
4. **Rincian bulan** berisi sumber Gmail, cakupan, transaksi manual, belum berkategori, total terklasifikasi dan rincian kategori. Tap angka masuk/keluar membuka transaksi dalam arah yang sesuai. Tap kas bersih membuka rincian komponen masuk/keluar. Jika kategori memiliki refund bersih, rincian kontributor menyertakan debit dan refund yang diperhitungkan.
5. **Periode dan status**. Nol baru ditampilkan setelah sumber mengonfirmasi tidak ada transaksi dalam filter. Tampilkan “Cakupan parsial” bila impor belum lengkap. Saat data gagal dimuat, tampilkan status gagal dan pertahankan hasil lama hanya bila ditandai sebagai data terakhir.

Mockup menggunakan data sintetis. Pemilihan bank mengubah metrik dan daftar per bank dalam bulan yang sama. Untuk menjelaskan dampak filter, contoh menganggap transaksi manual dapat diberi label bank oleh pengguna dan label kosong masuk ke tampilan gabungan. Ini masih usulan untuk review.

## Keputusan tersisa sebelum cakupan dikunci

- [ ] Tetapkan cara migrasi akun PAM lama yang belum tertaut ke Google serta cara verifikasi ulang sebelum penghapusan.
- [ ] Setujui mockup Ringkasan. Tentukan apakah memilih bank juga mengganti semua metrik dan apakah ada tampilan gabungan “Semua bank”.
- [ ] Tentukan apakah entri manual harus, boleh, atau tidak boleh diberi bank. Keputusan ini menentukan apakah pemasukan manual ikut dihitung dalam kartu bank.
- [ ] Putuskan perlakuan transfer sendiri lintas bank dan kasus satu sisi berdasarkan OI-25.
- [ ] Tetapkan kriteria aktivasi per bank/metode dan jalur sumber BRI/Jago berdasarkan contoh email yang disamarkan.
- [ ] Setujui rincian CR-010 serta pengiriman latar yang akan diuji. Putuskan profil hosting rilis dan verifikasi batas biaya.
- [ ] Periksa pedoman akademik asli untuk OI-27, lalu tetapkan versi revisi SRS dan matriks penerimaannya.

## Sumber pembanding

- [SRS v0.7 PDF](../specifications/PAM_SRS_v0.7_Personal_Finance_Draft.pdf), khususnya §3.1, §3.4, §3.6, §3.8, §3.11, §3.12, §6.5 dan Appendix C.
- [Peta implementasi Stitch](../design/STITCH_IMPLEMENTATION_MAP.md) dan [bukti merge/uji](../delivery/MERGE_MAIN_CATEGORY_MODAL_2026-11-27.md).
- Kode pemeriksaan Android berada di `AccountScreen.kt`, `DataDeletionScreen.kt`, `OverviewScreen.kt`, `OverviewViewModel.kt`, `BankCards.kt`, dan `HomeSurfaceCoordinator.kt`. Kode Go berada di `internal/store/google_sso.go`, `internal/httpapi/handlers_data.go`, `internal/gmail/livin.go`, dan `internal/gmail/worker.go`.
