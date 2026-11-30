# Register revisi SRS dan project PAM

30 November 2026 WIB · Bahan revisi pemilik · Acuan SRS v0.7 yang sudah dikumpulkan. Pemeriksaan sumber menggunakan Android `4dfb1b4` dan Go `54618f9`. Status implementasi didasarkan pada kode dan bukti tersimpan.

Keputusan di register ini menjadi masukan bagi [kandidat SRS v0.8](../specifications/README.md).
Status implementasi dan acceptance tercatat di [indeks sprint](../reports/sprints/README.md).

## Keputusan produk yang sudah dikunci

| Keputusan | Implikasi |
|---|---|
| Google adalah satu-satunya cara masuk dan daftar. | Tampilkan “Lanjutkan dengan Google”. Email boleh ditampilkan sebagai identitas akun. Tidak ada formulir email atau kata sandi PAM dalam alur masuk dan daftar. |
| Pemasukan selalu dicatat manual untuk Mandiri, BRI, dan Jago. | Impor otomatis hanya mencatat pengeluaran dari notifikasi pengeluaran berhasil yang didukung. Pemasukan, refund, atau dana balik yang diterima melalui email tidak membuat baris kredit otomatis. Refund manual tetap mengikuti aturan pengaitan di SRS. |
| Ringkasan punya kartu geser Mandiri, BRI, dan Jago. | Satu kartu per bank. Rekening dalam bank yang sama digabung per periode. Kartu menonjolkan nominal uang keluar. Uang masuk, arus kas bersih, dan perbandingan bulan sebelumnya tampil di kartu yang sama. Tiga bank adalah target produk. Mandiri tahap awal, BRI serta Jago menyusul setelah masing-masing sumber dan format lolos validasi. |
| Desain Home satu kartu utama disetujui pemilik pada 30 November 2026 WIB. | Kartu bank memakai hierarki nominal, perataan, warna arus kas, dan posisi persentase sesuai mockup yang disetujui di bawah. |
| Widget dan notifikasi menjadi fitur PAM. | Tambahkan persyaratan formal menggunakan CR-010. Detail pengiriman latar dan pengujian menjadi bagian acceptance. |
| Bank Lain memakai pencatatan manual penuh. | Pemasukan dan pengeluaran hanya dibuat oleh pengguna. PAM tidak mengimpor atau menyinkronkan transaksi otomatis untuk bank tersebut dan tidak mengirim notifikasi hasil impor untuknya. |

## Pemilihan bank saat daftar dan mencatat transaksi

- Setelah masuk dengan Google untuk pertama kali, pengguna wajib menambahkan minimal satu bank. Dropdown dapat dicari dan menerima beberapa pilihan. Opsi **Bank lain** memungkinkan pengguna mengetik nama jika banknya tidak ditemukan. Pengguna dapat menambah atau mengelola pilihannya dari Pengaturan.
- Setiap pemasukan dan pengeluaran manual harus terhubung ke salah satu bank yang dipilih pengguna. Jika hanya satu bank, formulir boleh memilihnya otomatis dan tetap memperlihatkan pilihan tersebut. Pengguna dengan bank selain Mandiri, BRI, dan Jago tetap dapat memakai PAM melalui pencatatan manual.
- Pilihan bank di katalog dan dukungan impor adalah dua hal terpisah. Mandiri, BRI, dan Jago menerima impor pengeluaran hanya setelah konektor dan template masing-masing tervalidasi. Bank lain dari katalog dan nama bank khusus hanya mendukung input manual untuk pemasukan dan pengeluaran. Pengguna yang hanya memiliki Bank Lain dapat melanjutkan tanpa penautan Gmail untuk impor. Pada akun dengan beberapa bank, otomasi impor hanya berjalan untuk bank yang sudah didukung dan dipilih.
- Kandidat katalog adalah [data-bank-indonesia](https://github.com/riobahtiar/data-bank-indonesia) yang menyatakan lisensi MIT. Cocokkan nama aktif dan alias dengan [Daftar Peserta BI-FAST Bank Indonesia](https://www.bi.go.id/id/fungsi-utama/sistem-pembayaran/ritel/infrastruktur/Documents/List-Peserta-BI-FAST.pdf). Daftar BI-FAST adalah daftar peserta, sehingga perlu menyaring lembaga nonbank dan menyediakan pilihan Bank lain. Usulan teknis: simpan snapshot JSON yang ditinjau dan sajikan dari API Go PAM. GitHub berfungsi sebagai sumber data, sedangkan dropdown memakai katalog PAM.
- Usulan untuk peninjauan: jika bank sudah dipakai transaksi, arsipkan dari pilihan baru dan pertahankan identitasnya di riwayat. Pastikan pengguna tetap punya minimal satu pilihan aktif.

## A. Revisi SRS

| Referensi | Perubahan yang dibutuhkan | Kriteria penerimaan yang harus tertulis |
|---|---|---|
| §3.1, §3.11, FR-51/53/57/72–74, OI-28 | Tetapkan alur Google Sign-In dan pendaftaran Google. Pensiunkan FR-51 untuk kata sandi sebagai jalur produk, sesuaikan FR-53 untuk pembatasan percobaan pada endpoint Google, dan pertahankan FR-57 untuk sesi PAM. Definisikan pendaftaran akun baru serta transisi data uji dev/staging. | Pengguna baru dan lama yang sudah tertaut masuk lewat Google. OAuth Gmail adalah persetujuan terpisah dengan pilihan tautkan atau lewati. Putus Gmail menghentikan impor, dan logout PAM mencabut sesi perangkat. |
| FR-73, FR-47, AC09/14 | Akun lama yang belum tertaut dan hanya berisi data uji dev/staging tidak membutuhkan fitur migrasi. Reset data uji dijadwalkan kemudian. Penghapusan data oleh pengguna Google-only memakai verifikasi Google terbaru untuk identitas yang sama dan konfirmasi eksplisit. | Akun tertaut dapat kembali memakai identitas Google yang sama selama datanya tersedia. Backend memverifikasi ulang identitas yang tertaut sebelum menerima penghapusan. |
| FR-11–22, FR-26, FR-75–76, AC15, DR terkait | Tegaskan pemasukan manual untuk ketiga bank. Setiap pengeluaran hasil impor memerlukan pengirim, template, metode, tanggal, nominal, arah, dan status sukses yang sudah diverifikasi. | Satu notifikasi pengeluaran valid membuat maksimal satu baris. Notifikasi masuk, gagal, ambigu, atau belum didukung tercatat sebagai hasil lewati/tinjau sesuai mekanisme audit. Impor email tidak pernah membuat CREDIT. Uji bahwa Bank Lain tidak menerima transaksi dari sinkronisasi, termasuk ketika bank yang didukung berada di akun yang sama. |
| FR-30–33, FR-77–78 | Pertahankan target tiga bank. Revisi FR-77 untuk mengganti headline jumlah transaksi dengan nominal uang keluar. Gunakan tata letak satu kartu utama yang sudah disetujui. Gunakan halaman Transaksi yang sudah ada untuk daftar pembentuk angka, rincian, dan cakupan Semua bank. Setiap transaksi manual wajib memakai bank pilihan pengguna. | Nilai kartu dan daftar transaksi memakai bank serta bulan yang sama. Gross masuk/keluar menampilkan kontributor yang tepat. Perbandingan memakai periode, bank, definisi metrik, dan cakupan yang sebanding. |
| OI-25, BR-02/03 | Keluarkan perpindahan dana antar rekening sendiri dari pencatatan baru. Pisahkan transaksi pembayaran ke pihak lain yang memakai metode transfer. Tinjau perlakuan data historis dan biaya yang muncul sebagai debit terpisah. | Tidak ada entri pasangan transfer sendiri atau pencocokan otomatis dari nominal. Notifikasi yang ambigu tidak otomatis menjadi pengeluaran. |
| CR-010 W-01–03 | Widget mengikuti kartu Home untuk satu bank per widget. Tampilkan nama bank, bulan WIB, uang keluar, uang masuk, arus kas bersih, dan pembanding saat tersedia. Sesuaikan proporsi dengan ruang launcher. | Angka dan tanda sama dengan Home pada bank/periode yang sama. Tap membuka Ringkasan. Snapshot pemilik lama dibersihkan setelah logout/ganti akun. |
| CR-010 N-01–03 | Tambahkan notifikasi impor baru yang bersifat opt-in. Kelompokkan transaksi per siklus setelah commit server. Notifikasi generik memiliki aksi ke detail atau daftar terkait. | Notifikasi tampil saat aplikasi ditutup normal pada perangkat uji dengan izin aktif. Uji bahwa backfill, replay, duplikat, dan entri manual tidak memicu notifikasi. Tap memeriksa sesi dan kepemilikan. |
| FR-67, NFR-15/23/29/31/32 | Nyatakan batas yang diukur. Riwayat setahun WIB, antrean kategori setelah backfill, pemulihan, benchmark dan pembiayaan pilot. Kondisi aktual dicatat sebagai bukti delivery. | Sukses impor dan backup terlihat dari bukti runtime. Klaim presisi dan biaya memerlukan hasil pengukuran. |
| Appendix A dan keterlacakan | Susun A1 Use Case, A2 ERD, A3 Activity, A4 Kamus Data. Perbarui kebutuhan, glosarium, daftar isi, matriks FR/NFR/AC, dan diagram untuk keputusan yang disahkan. | Gunakan skill Excalidraw proyek untuk sumber editable dan PNG. ERD dan Kamus Data membedakan skema yang sudah ada dari atribut atau entitas yang baru direncanakan. |

## B. Revisi project

| Prioritas | Area dan keadaan sekarang | Pekerjaan |
|---|---|---|
| 1 | Android masih punya form login/daftar. Go masih menerima login/daftar dengan kata sandi. Kode juga menautkan akun lama lewat email terverifikasi yang sama. | Terapkan Google-only pada Android dan backend. Pertahankan identitas yang sudah tertaut dan owner ID. Gunakan akun Google baru atau sudah tertaut pada dev/staging. Reset data uji lama dicatat sebagai pekerjaan tersendiri setelah penjadwalan. Gunakan verifikasi ulang Google untuk FR-47. |
| 1 | Parser Livin memakai penanda umum dan fallback DEBIT. API belum membawa identitas bank per transaksi. | Validasi template pengeluaran per bank dan metode. Tolak/lewati kredit dan hasil ambigu. Simpan sumber bank, metode, arah dan kategori secara terpisah. Dedupe memakai identitas sumber, lintas retry dan restart. |
| 1 | Kartu Mandiri memakai nominal dari agregat seluruh akun. Jago dan BRI masih contoh. | Gunakan nominal keluar sebagai headline, masuk di kanan, dan arus kas bersih dengan perbandingan di bawahnya. Hitung nilai untuk bank dan bulan aktif. Pertahankan cakupan saat pengguna membuka transaksi dari jalur yang didukung. Tambahkan bank sesuai tahap validasi. |
| 2 | Ringkasan sudah memiliki API dan sebagian perhitungan, tetapi UI belum menampilkan seluruh FR-30/31. | Lengkapi gross masuk/keluar, arus kas bersih, perbandingan, kategori, total terklasifikasi, sumber, cakupan, manual dan tanpa kategori. Gunakan halaman Transaksi yang sama untuk drill-down dan rincian. Lengkapi filter bank end-to-end. Cakupan Semua bank berarti filter bank tidak diterapkan. |
| 2 | Widget Glance dan notifikasi lokal sudah ada. Bukti widget 2×2 di launcher adalah state belum login, dan notifikasi tunggal/kelompok memakai fixture. | Tambahkan atau lengkapi uji snapshot widget akun aktif, rollover bulan WIB dan logout. Tambahkan pengiriman latar backend, peristiwa tahan retry dan deduplikasi. Gunakan FCM sebagai usulan implementasi. |
| 3 | Gate produksi belum lengkap. | Uji onboarding Gmail dan delta Livin nyata saat aplikasi tertutup. Verifikasi restore dengan data uji yang sesuai, ekspor harian, target RPO/RTO, biaya hosting, aksesibilitas dan benchmark AI. OI-27 tetap perlu pemetaan pedoman asli D.5/D.6/D.9. |

## C. Revisi Markdown

| Berkas | Pembaruan |
|---|---|
| [README](../../README.md) dan [AGENTS](../../AGENTS.md) | Tunjuk SRS v0.7 yang dikumpulkan sebagai baseline sampai revisi disahkan. Ganti arahan aktif Pub/Sub dengan Gmail polling. Perbarui status merge Stitch dan tautan bukti. |
| [Roadmap](ROADMAP.md), [matriks keterlacakan](SCOPE_TRACEABILITY.md), dan prompt pengembangan lama | Tandai Node, IMAP, anggaran, lampiran, dan admin sebagai riwayat. Buat matriks aktif yang menunjukkan status requirement dan bukti terbaru. |
| [CR-009](changes/CR_009_OPEN_GOOGLE_AUTH.md) | Catat bahwa pendaftaran email/kata sandi digantikan Google-only. Tandai aturan migrasi akun lama yang perlu diputuskan. |
| [CR-010](changes/CR_010_DRAFT_HOME_WIDGET_TRANSACTION_NOTIFICATIONS.md) | Catat widget dan notifikasi lokal yang sudah dibuat. Pisahkan bukti fixture dari notifikasi latar yang masih terbuka. |
| [Rencana multi-bank](plans/MULTI_BANK_AND_GO_DEPLOYMENT_PLAN.md) dan log delivery | Kunci tiga bank, jumlah unik, pemasukan manual, urutan aktivasi, rancangan bank pada transaksi manual dan status host uji. Catat kapasitas, biaya, operasional dan backup sebagai gate. |
| [Alur diagram SRS](../specifications/SRS_DIAGRAM_WORKFLOW.md) | Terapkan Excalidraw pada salinan revisi dan sertakan Kamus Data yang selaras. Simpan bukti dan tautan baru pada README dan log harian. |

## Fitur, mekanisme, dan informasi target

| Fitur | Mekanisme dan informasi pengguna |
|---|---|
| Akun dan privasi | Masuk/daftar Google, satu peran USER, sesi PAM, keluar, penghapusan data dengan verifikasi ulang. Akses hanya ke data pemilik. |
| Gmail dan status pembaruan | Gmail OAuth baca saja. Pengguna boleh lewati/putuskan. Server mengambil riwayat satu tahun ketika tersambung dan memeriksa perubahan sekitar 15 menit bila layanan hidup. Sheet status berisi progres, hasil, waktu percobaan/sukses, masalah dan tombol sinkronkan. |
| Transaksi | Pemasukan manual. Pengeluaran manual atau hasil impor dari sumber yang tervalidasi. Daftar, pencarian, periode, arah, sumber, kategori, detail, catatan dan koreksi sesuai kontrak. Kurangi risiko duplikat saat retry. |
| Kategori | Kelola kategori, koreksi kategori dan catatan. Saran AI mengikuti consent tersendiri dan pilihan manual tetap menang. Tampilkan status belum berkategori/perlu ditinjau tanpa memberi kepastian palsu. |
| Ringkasan | Bulan WIB dan satu kartu geser yang memuat keluar, masuk, arus kas bersih, dan perbandingan. Lokasi metrik tambahan FR-30 seperti rincian kategori dan cakupan impor menunggu review desain. Data terbatas tidak mewakili saldo bank. |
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

## Desain Home Ringkasan yang disetujui

[Mockup interaktif](../design/ringkasan-srs/ringkasan.html) · [Pratinjau Home](../design/ringkasan-srs/ringkasan-preview.png) · [BRI sebelum dan sesudah](../design/ringkasan-srs/ringkasan-sebelum-sesudah.png) · [Arus kas positif dan negatif](../design/ringkasan-srs/ringkasan-arus-kas.png)

1. **Kontrol layar**. Judul Ringkasan, ikon status pembaruan, pemilih bulan dan navigasi utama.
2. **Kartu geser bank**. Satu kartu terlihat pada satu waktu. Nama bank di atas. Nominal keluar paling besar di kiri dan nominal masuk dari catatan manual lebih kecil dengan hijau lembut di kanan. Kedua nominal sejajar pada garis dasar angka. Arus kas bersih positif tampil hijau dengan tanda plus, negatif merah dengan tanda minus, dan nol netral. Jika tersedia, persentase pembanding ditampilkan kecil tepat di atas nominal arus kas. Warna persentase mengikuti arah perubahan terhadap bulan sebelumnya, terpisah dari tanda arus kas bulan berjalan.
3. **Contoh Mandiri**. Uang masuk Rp1.450.000 dikurangi uang keluar Rp850.000 menghasilkan arus kas bersih Rp600.000. Arus kas bersih Oktober Rp450.000. Selisih November +Rp150.000 atau +33,3%.
4. **Perbandingan**. Persentase mengikuti basis bulan sebelumnya yang sebanding dan positif pada mockup. Jika angka bulan sebelumnya hilang atau periodenya tidak sebanding, tampilkan status pembanding belum tersedia. Jika basis nol atau negatif, gunakan selisih rupiah untuk menghindari persentase yang menyesatkan.
5. **Arah revisi**. FR-77 versi v0.7 menyebut jumlah transaksi sebagai headline. Desain terbaru memindahkan fokus ke nominal keluar. Gunakan halaman Transaksi untuk rincian dan cakupan Semua bank. Ketuk Uang masuk atau Uang keluar untuk membuka daftar dengan bank, bulan, dan arah terkait. Pertahankan satu kartu per bank di Home.

Mockup menggunakan data sintetis. Seluruh nilai kartu mengikuti bank yang sedang terlihat. Pemasukan pada contoh dianggap sudah diberi bank oleh pengguna. Sesuai keputusan pemilik, transaksi manual wajib memakai bank yang dipilih saat pendaftaran atau ditambahkan lewat Pengaturan.

## Keputusan tersisa sebelum cakupan dikunci

- [x] Akun lama yang belum tertaut dan hanya berisi data uji dev/staging tidak memerlukan fitur migrasi. Reset tidak dilakukan pada tahap perencanaan. Penghapusan oleh pengguna Google-only dirancang memakai verifikasi Google yang baru dan konfirmasi.
- [x] Desain Home satu kartu utama disetujui, termasuk perataan dan warna nominal serta posisi persentase pembanding.
- [x] Rincian dan cakupan Semua bank berada di halaman Transaksi. Home tetap satu kartu bank per tampilan. Dukungan filter bank spesifik masih perlu kontrak dan implementasi.
- [x] Wajib menetapkan minimal satu bank saat pendaftaran dan memilih bank pada setiap transaksi manual. Daftar bank dapat dikelola dari Pengaturan.
- [x] Perpindahan dana antar rekening sendiri berada di luar cakupan pencatatan.
- [ ] Tentukan perlakuan biaya transfer yang muncul sebagai debit terpisah dan data transfer historis.
- [ ] Tetapkan kriteria aktivasi per bank/metode dan jalur sumber BRI/Jago berdasarkan contoh email yang disamarkan.
- [x] Widget mengikuti tampilan dan metrik kartu Home.
- [ ] Tetapkan kriteria dan bukti pengiriman notifikasi saat aplikasi ditutup normal. Putuskan profil hosting rilis dan verifikasi batas biaya.
- [ ] Periksa pedoman akademik asli untuk OI-27, lalu tetapkan versi revisi SRS dan matriks penerimaannya.

## Sumber pembanding

- [SRS v0.7 PDF](../specifications/PAM_SRS_v0.7_Personal_Finance_Draft.pdf), khususnya §3.1, §3.4, §3.6, §3.8, §3.11, §3.12, §6.5 dan Appendix C.
- [Peta implementasi Stitch](../design/STITCH_IMPLEMENTATION_MAP.md) dan [bukti merge/uji](../reports/delivery/MERGE_MAIN_CATEGORY_MODAL_2026-11-27.md).
- Kode pemeriksaan Android berada di `AccountScreen.kt`, `DataDeletionScreen.kt`, `OverviewScreen.kt`, `OverviewViewModel.kt`, `BankCards.kt`, dan `HomeSurfaceCoordinator.kt`. Kode Go berada di `internal/store/google_sso.go`, `internal/httpapi/handlers_data.go`, `internal/gmail/livin.go`, dan `internal/gmail/worker.go`.
