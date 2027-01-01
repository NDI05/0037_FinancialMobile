# Finance Mobile — Android

Finance Mobile merangkum pengeluaran dari notifikasi bank yang didukung dan transaksi yang
dicatat pengguna. Android memakai Kotlin dan Jetpack Compose. Backend Go dan
dukungan penyimpanan SQLite dan Turso/libSQL dikelola di [repositori API](https://github.com/NDI05/0037-API-FinancialMobile).

| Dokumen | Keterangan |
|---|---|
| [SRS Lock v0.4](docs/specifications/README.md) · [Log revisi](docs/specifications/DRAF_REVISI_SRS_FINANCE_MOBILE.md) | Acuan 4 Desember 2026 dan keputusan sesudahnya |
| [Pedoman proyek akhir](docs/architecture/MIGRASI_PEDOMAN.md) | Audit penilaian dan pertanyaan untuk dosen |
| [Status sprint](docs/reports/sprints/README.md) · [Progres harian](docs/reports/progress/PROGRESS_DAILY.md) | Status pekerjaan dan bukti per tanggal WIB |
| [Peta dokumentasi](docs/README.md) · [Panduan kerja agent](AGENTS.md) | Peran, verifikasi, dan aturan serah terima |

## Daftar isi

1. [Ringkasan dan batas produk](#1-ringkasan-dan-batas-produk)
2. [Status sprint dan fitur](#2-status-sprint-dan-fitur)
3. [Progres mingguan (Weekly Progress)](#3-progres-mingguan-weekly-progress)
4. [Progres harian](#4-progres-harian)
5. [Arsitektur dan struktur repository](#5-arsitektur-dan-struktur-repository)
6. [Menjalankan proyek lokal](#6-menjalankan-proyek-lokal)
7. [Pengujian dan bukti](#7-pengujian-dan-bukti)
8. [Konfigurasi, data, dan biaya](#8-konfigurasi-data-dan-biaya)
9. [Dokumentasi dan cara berkontribusi](#9-dokumentasi-dan-cara-berkontribusi)

## 1. Ringkasan dan batas produk

| Area | Cakupan Finance Mobile |
|---|---|
| Akses | Masuk dengan Google. Pengguna memilih setidaknya satu bank saat onboarding dan mengaturnya kembali melalui Pengaturan. |
| Pencatatan | Pemasukan selalu manual. Pengeluaran dapat dicatat manual atau diimpor dari notifikasi QRIS dan transfer keluar yang didukung untuk Mandiri, Jago dan BRI. |
| Ringkasan | Satu kartu geser per bank. Uang keluar menjadi angka utama, uang masuk di kanan, serta arus kas bersih dan perbandingan bulanan. |
| Transaksi | Satu tab dengan filter bank, bulan, dan arah; tersedia filter **Semua bank**. |
| AI | Kategori dan Analisis memakai Azure dengan persetujuan terpisah. Koreksi pengguna dipertahankan. |
| Widget dan notifikasi | Widget mengikuti metrik kartu untuk satu bank. Notifikasi berizin mengikuti pengeluaran baru dari sinkronisasi. |
| Retensi | Satu tahun bergulir sejak pukul 00.00 WIB pada tanggal yang sama tahun lalu hingga saat ini. |

Finance Mobile mencatat arus kas. Rekap didasarkan pada transaksi yang berhasil dicatat
atau diimpor, dengan status cakupan tersedia pada sheet pembaruan.

## 2. Status sprint dan fitur

**Sprint 5 ditutup pada 10 Desember 2026 WIB.** Akses kuitansi dari layar masuk dan ketukan notifikasi FCM lulus pada APK kandidat yang sama di Xiaomi. [Bukti penutupan](docs/reports/evidence/QA_SPRINT5_2026-12-09.md#penutupan-10-desember-2026)

**Kandidat v1.0.2 · 1 Januari 2027.** APK bertanda tangan diuji di emulator dengan backend produksi. Login Google dan pembacaan transaksi Mandiri lulus. Penerimaan Xiaomi masih terbuka. [Hasil pengujian](docs/reports/sprints/README.md#kandidat-stabilisasi-v102) memisahkan bukti lokal, emulator dan perangkat fisik.

| Area | Status |
|---|---|
| Akun dan bank | Daftar dan Masuk memakai Google. Bank pertama wajib untuk akun baru. Pengguna dapat mengelola bank dari Pengaturan. |
| Transaksi dan Kategori | Buat, baca, ubah, hapus dan cari tersedia. Filter transaksi mencakup bank, bulan, tanggal, arah dan sumber. |
| Gmail | Label sumber mengikuti bank asal. Baris lama tanpa bukti bank memakai label umum. |
| Kategorisasi | Satu pesan sementara di atas daftar. Hasil sementara memerlukan [backend pasangan](https://github.com/NDI05/0037-API-FinancialMobile/commit/22f845ac33ad4be92378bfbcea98ab50317ccdc6). |
| Ringkasan, analisis dan widget | Ringkasan dan analisis mendukung cakupan bank. Widget 2×2 dan 4×2 memakai pilihan bank per instans. |
| Penilaian | Gunakan varian `assessment` tanpa Room. Selisih D.5 dan D.6 tetap terbuka sesuai keputusan pemilik. |

## 3. Progres mingguan (Weekly Progress)

> **Direkonstruksi dari riwayat Git** — minggu dihitung Senin–Minggu, tanggal **WIB**. Status tiap
> poin dibedakan: *diimplementasikan*, *lulus uji*, *parsial*, atau *direncanakan*. Commit backend
> ditautkan ke [repo backend](https://github.com/NDI05/0037-API-FinancialMobile) dan disebut asalnya.
> Detail per tanggal, bukti, dan gate yang masih terbuka tetap ada di
> [Progres harian](#4-progres-harian) dan [log harian lengkap](docs/reports/progress/PROGRESS_DAILY.md).

### 🗓️ Minggu 1 (16–22 November 2026)

Repository Android dimulai Kamis 19 November 2026; minggu ini berisi fondasi klien dan integrasi
awal ke backend.

- **Fondasi proyek, primitif uang/bulan Jakarta, dan kontrak domain** ([52c5d8f](https://github.com/NDI05/0037_FinancialMobile/commit/52c5d8f), [f3685d2](https://github.com/NDI05/0037_FinancialMobile/commit/f3685d2), [0bf8a38](https://github.com/NDI05/0037_FinancialMobile/commit/0bf8a38)). Build Gradle tervalidasi, uang dalam minor unit, bulan memakai Asia/Jakarta, dan seluruh port Gmail/Analisis ditetapkan sebagai interface. *Status: diimplementasikan; unit test primitif lulus.*
- **Room + SQLCipher skema v1 dan repositori lokal** ([5c728d6](https://github.com/NDI05/0037_FinancialMobile/commit/5c728d6), [5f66d8f](https://github.com/NDI05/0037_FinancialMobile/commit/5f66d8f)). Tabel transaksi, kategori, consent, impor, dan analisis disiapkan beserta DAO/konverter; enkripsi database aktif. *Status: diimplementasikan.*
- **Parser Livin QRIS + pipeline impor fixture** ([c30f826](https://github.com/NDI05/0037_FinancialMobile/commit/c30f826), [1232307](https://github.com/NDI05/0037_FinancialMobile/commit/1232307), [3e56bf0](https://github.com/NDI05/0037_FinancialMobile/commit/3e56bf0)). Registry template, parser ketat, fingerprint, dan mesin impor diuji terhadap fixture mailbox; email ditolak tetap dihitung sebagai match, bukan bulan kosong. *Status: lulus uji fixture.*
- **Desain Compose, navigasi type-safe, dan layar produk** ([d5c4b5e](https://github.com/NDI05/0037_FinancialMobile/commit/d5c4b5e), [2353a30](https://github.com/NDI05/0037_FinancialMobile/commit/2353a30), [ea9bea2](https://github.com/NDI05/0037_FinancialMobile/commit/ea9bea2), [cce0821](https://github.com/NDI05/0037_FinancialMobile/commit/cce0821), [e3fce16](https://github.com/NDI05/0037_FinancialMobile/commit/e3fce16)). Komponen desain, tujuan navigasi type-safe, gerbang sesi, serta layar Ringkasan/Transaksi/Detail/Entri manual/Analisis/Pengaturan; screenshot JVM dipakai untuk review desain. *Status: diimplementasikan; render JVM lulus.*
- **Antarmuka Bahasa Indonesia dan pemolesan C2** ([aab721b](https://github.com/NDI05/0037_FinancialMobile/commit/aab721b), [ff9fc9a](https://github.com/NDI05/0037_FinancialMobile/commit/ff9fc9a)). Seluruh string utama diterjemahkan sesuai SRS §1.4; temuan review C2 ditutup. *Status: lulus uji render.*
- **Klien backend Go + kontrak wire** ([19ed1c8](https://github.com/NDI05/0037_FinancialMobile/commit/19ed1c8), [e6f315f](https://github.com/NDI05/0037_FinancialMobile/commit/e6f315f), [756b186](https://github.com/NDI05/0037_FinancialMobile/commit/756b186)). Aplikasi terhubung ke API PAM; kontrak diverifikasi dengan MockWebServer dan body analisis replayable dipublikasikan. *Status: lulus uji kontrak.*
- **Transaksi manual dan daftar/detail/Ringkasan dari server** ([2a2ecd7](https://github.com/NDI05/0037_FinancialMobile/commit/2a2ecd7), [a21dc14](https://github.com/NDI05/0037_FinancialMobile/commit/a21dc14)). C2A memindahkan sumber data layar utama ke API Go, termasuk create manual, paging, dan ringkasan; gate mapping/refresh/retry ditutup di [cd19ee5](https://github.com/NDI05/0037_FinancialMobile/commit/cd19ee5). *Status: lulus uji; bukti server-backed.*
- **Consent v0.4 dengan acknowledgement server** ([0566824](https://github.com/NDI05/0037_FinancialMobile/commit/0566824)). Consent baru dianggap berlaku setelah server mengonfirmasi. *Status: lulus uji.*
- **Parser Livin tanggal/waktu ketat, unggah impor ke job Go, dan retry tanpa duplikat** ([fe8c4f4](https://github.com/NDI05/0037_FinancialMobile/commit/fe8c4f4), [72a9cf4](https://github.com/NDI05/0037_FinancialMobile/commit/72a9cf4), [a217e02](https://github.com/NDI05/0037_FinancialMobile/commit/a217e02)). Tanggal/waktu gabungan dipisah dengan benar, tanggal mustahil ditolak, impor Livin diunggah ke API job/batch, dan identitas job server dipersistenkan agar retry tidak menggandakan baris. *Status: lulus uji parser + lost-response.*
- **Batas klasifikasi Azure, consent AI_CATEGORIZATION terpisah, dan job kategori durable** ([8947881](https://github.com/NDI05/0037_FinancialMobile/commit/8947881), [5d9f93e](https://github.com/NDI05/0037_FinancialMobile/commit/5d9f93e), [0d80b50](https://github.com/NDI05/0037_FinancialMobile/commit/0d80b50)). Batas adapter bertipe, sakelar consent mandiri, aksi klasifikasi/reklasifikasi di Android, serta cache dan apply owner-scoped di backend. *Status: diimplementasikan; smoke Azure dan gate integrasi saat itu masih parsial.*
- **Gmail tetap tertaut saat logout biasa dan guard pindah akun** ([a5b4656](https://github.com/NDI05/0037_FinancialMobile/commit/a5b4656), [99151a1](https://github.com/NDI05/0037_FinancialMobile/commit/99151a1)). Kredensial owner-scoped tidak ikut terhapus oleh logout biasa; reconnect dan race pindah akun ditangani. *Status: lulus uji.*
- **SRS v0.5, provisioning Azure, dan bukti impor Gmail nyata pertama** ([c9d4a57](https://github.com/NDI05/0037_FinancialMobile/commit/c9d4a57), [74eab38](https://github.com/NDI05/0037_FinancialMobile/commit/74eab38)). Revisi SRS dan runtime Azure disiapkan; impor Gmail nyata, readback Go, dan siklus reconnect dicatat sebagai bukti awal. *Status: diimplementasikan; acceptance final belum.*

### 🗓️ Minggu 2 (23–29 November 2026)

Fokus minggu ini mencakup integrasi S2–S4, Gmail API/SSO, penyesuaian cakupan
SRS v0.7, UAT perangkat, dan penggabungan redesign Stitch.

- **Integrasi S2/S3/S4 dan acceptance merged-head** ([99cb3df](https://github.com/NDI05/0037_FinancialMobile/commit/99cb3df), [a512770](https://github.com/NDI05/0037_FinancialMobile/commit/a512770), [aa61a7b](https://github.com/NDI05/0037_FinancialMobile/commit/aa61a7b), [7337559](https://github.com/NDI05/0037_FinancialMobile/commit/7337559), [c999285](https://github.com/NDI05/0037_FinancialMobile/commit/c999285)). Paket recovery P1, bukti create manual di perangkat, wiring analisis server + guard consent, dan matriks acceptance merged; termasuk jalur admin/lampiran C18/C19/C23–C25 yang **kemudian dipensiunkan** oleh CR-008 ([897e751](https://github.com/NDI05/0037_FinancialMobile/commit/897e751), [cf7afc9](https://github.com/NDI05/0037_FinancialMobile/commit/cf7afc9)). *Status: lulus uji saat itu; modul terkait kini keluar dari cakupan aktif.*
- **Revamp UI sinkronisasi dan Ringkasan** ([1362c11](https://github.com/NDI05/0037_FinancialMobile/commit/1362c11), [9aeea28](https://github.com/NDI05/0037_FinancialMobile/commit/9aeea28)). Satu sheet status tanpa memicu impor saat dibuka, Ringkasan lebih ringkas, judul terpusat, ikon status 48 dp; i18n pasca-merge dirapikan. *Status: lulus uji + walk perangkat saat itu.*
- **Parser Livin memilih `Penerima` dan repair label merchant** ([02ee6df](https://github.com/NDI05/0037_FinancialMobile/commit/02ee6df), [b5ee7ae](https://github.com/NDI05/0037_FinancialMobile/commit/b5ee7ae), [276b7e1](https://github.com/NDI05/0037_FinancialMobile/commit/276b7e1)); backend pendukung [89b3203](https://github.com/NDI05/0037-API-FinancialMobile/commit/89b3203), [0688345](https://github.com/NDI05/0037-API-FinancialMobile/commit/0688345) (repo backend). Nama usaha dari `Penerima` diprioritaskan di atas `Merchant PAN`, baris tersimpan diperbaiki satu kali secara fail-closed, dan kategori pilihan pengguna tetap dipertahankan. *Status: lulus uji + bukti data owner.*
- **Pemisahan repository backend Go** ([70d1535](https://github.com/NDI05/0037_FinancialMobile/commit/70d1535)). Source Go diekstrak dari `pam-app` path `backend-go/`; repo [0037-Backend-Financial](https://github.com/NDI05/0037-API-FinancialMobile) berdiri sendiri mulai commit [327d876](https://github.com/NDI05/0037-API-FinancialMobile/commit/327d876) (24 Nov), dengan **32 commit pre-split** yang dapat diverifikasi. *Status: selesai; E2E lintas repo diverifikasi.*
- **Gmail OAuth lewat browser + retensi UI setahun** ([f1e3e16](https://github.com/NDI05/0037_FinancialMobile/commit/f1e3e16), [5eb25e3](https://github.com/NDI05/0037_FinancialMobile/commit/5eb25e3)). Layar Tautkan Gmail memakai flow server + deep link callback, status masked, dan putuskan dengan konfirmasi; navigator bulan dibatasi jendela retensi bergulir dengan label "sebagian" di bulan tertua. *Status: lulus uji; walk perangkat lintas lane dicatat di log harian.*
- **Google SSO di klien Android** ([5cb14d1](https://github.com/NDI05/0037_FinancialMobile/commit/5cb14d1)). Login "Masuk dengan Google" lewat Credential Manager, penautan akun lama, onboarding Gmail "Lewati", dan penanganan not-linked/inactive/invalid-token/conflict. *Status: lulus uji; login/logout/relogin nyata di HP terbukti 24 Nov (G36 PARTIAL — Run literal/onboarding Gmail belum).*
- **SRS v0.7: pensiun anggaran, lampiran, administrasi + migrasi non-destruktif** ([1acc835](https://github.com/NDI05/0037_FinancialMobile/commit/1acc835), [d7c6bca](https://github.com/NDI05/0037_FinancialMobile/commit/d7c6bca)); backend ([1d020bc](https://github.com/NDI05/0037-API-FinancialMobile/commit/1d020bc), [76b2664](https://github.com/NDI05/0037-API-FinancialMobile/commit/76b2664)). Rute Java/UI modul pensiun dihapus dari jalur aktif, rute API-nya 404 untuk semua method, sedangkan tabel, baris, file, dan riwayat migrasi tetap dipertahankan (Room v1→v2 non-destruktif; baris anggaran legacy tetap terbaca). *Status: lulus uji + bukti 404 matrix; data lama utuh.*
- **Entri manual: catatan opsional + batas tanggal NFR-15** ([b56e28f](https://github.com/NDI05/0037_FinancialMobile/commit/b56e28f)). Catatan 0–500 karakter ikut identitas retry; tanggal manual dibatasi lantai jendela retensi dan maksimum hari ini WIB; copy id/en dan validasi diperbarui. *Status: lulus uji + UAT perangkat.*
- **Refresh daftar Transaksi setelah simpan manual** ([a629c41](https://github.com/NDI05/0037_FinancialMobile/commit/a629c41)). Form mempublikasikan bulan baris tersimpan lewat `SavedStateHandle`; daftar memuat ulang halaman 1 tanpa mengubah filter/pencarian, sehingga baris baru langsung tampil. *Status: lulus uji; bug terulang dua kali sebelum perbaikan, lalu terverifikasi pada UAT perangkat setelah `a629c41`.*
- **Penutupan P2 audit final** ([b885555](https://github.com/NDI05/0037_FinancialMobile/commit/b885555)). Copy privasi catatan id/en tidak lagi mengklaim "hanya di perangkat" (catatan tersimpan di server akun, terenkripsi saat disimpan); identitas retry pending legacy 5-field dibuat kompatibel dengan format 6-field sehingga tidak memicu UUID/baris ganda saat upgrade. *Status: lulus uji (613 tes/88 suite) + UAT copy di perangkat.*
- **UAT akhir SRS v0.7 di HP fisik dan dokumentasi gate** ([3aebaa1](https://github.com/NDI05/0037_FinancialMobile/commit/3aebaa1), [ddcc60c](https://github.com/NDI05/0037_FinancialMobile/commit/ddcc60c)). APK final (`b885555`, sha256 `ef34261b…`) dipasang via `adb install -r`; terbukti entri manual+catatan, tiga modul pensiun tidak terekspos, FR-32, sheet status, Analisis tersimpan, dan logout→login Google. Tombol **Run** literal Android Studio, onboarding Gmail, dan sync email baru saat app tertutup tetap **NOT RUN/OPEN**. Bukti: [UAT final](docs/reports/evidence/FINAL_UAT_SRS_V07_2026-11-24.md), [gate akhir v0.7](docs/reports/delivery/FINAL_GATES_SRS_V07_2026-11-24.md). *Status: lulus uji teknis; gate pemilik terbuka.*

- **Penyelarasan tanggal transaksi dengan SRS final**. Entri baru dengan tanggal saja dikirim pada awal hari WIB dan timestamp yang dipakai untuk retry dipertahankan. Backend menolak penambahan transaksi dengan tanggal masa depan. Debug 614 tes dan assessment 623 tes lulus dengan lint 0 error pada keduanya.
- **Perbaikan nominal impor email + verifikasi ulang gate 25 Nov** (backend [`d42d7c4`](https://github.com/NDI05/0037-API-FinancialMobile/commit/d42d7c4), dokumentasi [`aa33fb8`](https://github.com/NDI05/0037-API-FinancialMobile/commit/aa33fb8)). Laporan pemilik "angka nol kurang" terbukti berasal dari parser Livin yang mengembalikan rupiah utuh padahal kontrak memakai minor IDR (1/100 rupiah); fixture fake ikut menutupi bug. Parser `gmail-livin-v3` kini mengembalikan minor eksak, fixture mencetak rupiah+sen, dan migrasi 022 memperbaiki 915 baris `EMAIL` pada DB UAT lokal sekali jalan (baris `MANUAL` utuh, revisi bulan naik). Diverifikasi `go vet` + 11 paket tes + E2E fake Gmail PASS, plus bukti UI APK di emulator (backend terisolasi, data sintetis) menampilkan `Rp25.000`/`Rp9.990`/`Rp123.456,78` dan Ringkasan `Rp158.446,78`; FR-67, NFR-15, G14 fixture 59/59, CI backend, dan smoke emulator dicatat ulang. *Status: perbaikan PASS di UAT lokal; G36/G24/G29/G37 dan deploy produksi tetap terbuka.* Bukti: [recheck gate](docs/reports/delivery/GATE_RECHECK_2026-11-25.md), [bugfix nominal](docs/reports/evidence/AMOUNT_UNIT_BUGFIX_2026-11-25.md), [kesiapan deploy](docs/reports/delivery/DEPLOYMENT_READINESS_NOTE_2026-11-25.md).

- **Verifikasi ulang gate pada build auth + penutupan dokumentasi 25 November** ([651f807](https://github.com/NDI05/0037_FinancialMobile/commit/651f807), fix mode daftar [8de8f75](https://github.com/NDI05/0037_FinancialMobile/commit/8de8f75), backend [1325d3d](https://github.com/NDI05/0037-API-FinancialMobile/commit/1325d3d)). FR-67 diuji ulang pada biner HEAD: saat backfill belum lengkap **0 panggilan provider**, setelah selesai tepat 4 panggilan batch `[2,2,1,2]`; NFR-15 diuji ulang: masa depan 400, hari ini 201, retry identik 200 id sama, satu baris; G14 drill fixture DB terpisah **59/59 PASS**; smoke API build baru: registrasi terbuka 201, kategori 200 (11), transaksi 201/list 200, 6 rute pensiun (`budget-plans`, `attachments`, `admin/*`) **404**; smoke emulator APK fix: Welcome → "Buat akun" langsung mode daftar (dua kali), Ringkasan net Rp88.466,78, Transaksi 3 baris, tanpa entri Anggaran/Lampiran/Administrasi, tanpa crash; CI backend dua commit **success**. G36 tetap PARTIAL (Run literal + Test user Google), G29/G37 tetap OPEN, OI-28 diputuskan lewat CR-009. Bukti: [recheck gate](docs/reports/delivery/GATE_RECHECK_2026-11-25.md), [CR-009](docs/product/changes/CR_009_OPEN_GOOGLE_AUTH.md). *Status: gate build auth PASS untuk yang diuji; UAT HP/deploy tetap milik pemilik.*
- **Host Azure + AI/Gmail live + CI/CD deploy otomatis** (backend [`54618f9`](https://github.com/NDI05/0037-API-FinancialMobile/commit/54618f9), [`fed2547`](https://github.com/NDI05/0037-API-FinancialMobile/commit/fed2547), [`3e95727`](https://github.com/NDI05/0037-API-FinancialMobile/commit/3e95727)). Atas persetujuan pemilik, backend pindah dari Oracle (kapasitas habis) ke Azure for Students: VM `Standard_B2ats_v2` di Indonesia Central, systemd + Caddy TLS `https://pam-70-153-86-163.sslip.io`, DB Turso terpisah, Gmail polling aktif, dan klasifikasi AI Azure dengan plafon harian USD 0.10/bulanan USD 2.00 (pemakaian terukur USD 0.0246 untuk 205 percobaan, 358 CLASSIFIED/515 NEEDS_REVIEW/0 pending). Workflow `deploy-host` membangun, memasang atomik, memeriksa health, dan rollback otomatis; host terbukti tetap hidup setelah kabel USB dicabut. *Status: PASS untuk host sementara; deploy produksi/merge tetap milik pemilik.* Bukti: [deployment Azure](docs/reports/delivery/AZURE_HOST_DEPLOYMENT_2026-11-25.md), [optimasi AI](docs/reports/evidence/AZURE_FULL_OPTIMIZATION_2026-11-25.md).
- **Penyelesaian UI atas permintaan pemilik 25 Nov** ([a2876df](https://github.com/NDI05/0037_FinancialMobile/commit/a2876df), [1c9e7de](https://github.com/NDI05/0037_FinancialMobile/commit/1c9e7de), [112c556](https://github.com/NDI05/0037_FinancialMobile/commit/112c556)). Kartu **Kotak Inbox** dan **Persetujuan** dihapus dari Pengaturan; `imePadding()` membuat field input manual terlihat saat keyboard terbuka (diverifikasi di HP: field Catatan y≈1050–1249, tombol Simpan tetap terlihat); peringatan palsu "Rentang email belum selesai" di build hosted dihilangkan dengan mematikan pipeline impor lokal saat backend mengelola Gmail. Uang masuk diputuskan **hanya manual** setelah audit 100 email Livin terakhir tidak menemukan template dana masuk. *Status: PASS kode + uji HP; `:app:testDebugUnitTest` BUILD SUCCESSFUL.*
- **Verifikasi ulang FR-67/NFR-15 pada backend `main` terbaru**. Biner backend `54618f9` dibangun ulang dan diuji di runtime terisolasi (fake Gmail + classifier stub, DB `/tmp`): FR-67 menahan antrean kategori sampai backfill selesai (**0 panggilan provider**), lalu drain tepat 4 batch `[2,2,1,2]`; NFR-15 menolak tanggal masa depan (**400 `outside_retention`**), menerima hari ini WIB (**201**, `eventAt 2026-11-24T17:00:00Z`), retry identik **200 id sama** dan list 1 baris; G14 drill fixture DB terisolasi **59/59 PASS** pada biner yang sama. Cek hidup host: service aktif, health publik 200, backup rollback tersedia, polling Gmail berjalan, TLS valid s.d. Feb 2027. Smoke HP build hosted juga bersih: tidak ada Anggaran/Lampiran/Administrasi, tidak ada crash. *Status: PASS untuk yang diuji; G36/G29/G37/OI-27 dan merge tetap terbuka.* Bukti: [recheck gate](docs/reports/delivery/GATE_RECHECK_2026-11-25.md).

### 🗓️ Minggu 3 (30 November–6 Desember 2026)

- **Penyelarasan kebutuhan.** Register revisi dan mockup satu kartu merekam keputusan
  Google-only, pemasukan manual, dan bank di luar Mandiri, BRI, dan Jago yang memakai
  pencatatan manual untuk kedua arah ([e8d0786](https://github.com/NDI05/0037_FinancialMobile/commit/e8d0786)).
- **Penyusunan draf historis berlabel v0.8.** Revisi Word/PDF dan Appendix A disertai pemisahan panduan
  agent, laporan, arsitektur, dan runbook. Status implementasi dicatat di indeks sprint.

### Perkembangan setelah 6 Desember 2026

| Pekan WIB | Perubahan yang dapat ditelusuri |
|---|---|
| 7–13 Desember | Sprint 5 ditutup, termasuk akses kuitansi dan verifikasi notifikasi pada kandidat saat itu (`c57c9ee`). |
| 14–20 Desember | Pembaruan ikon peluncur dan rilis v1.0.1 (`f3a65f9`). Tidak ditemukan commit README pada pekan ini. |
| 21–27 Desember | Tidak ditemukan commit Android pada riwayat kandidat untuk pekan ini. |
| 28 Desember–3 Januari | Stabilisasi pengategorian dan refund, label bank, pemberitahuan serta widget penilaian. Uji APK dengan backend produksi. |

Catatan 1 Januari merekap riwayat Git yang tersedia. Tabel ini tidak mengubah waktu commit lama dan tidak membuktikan tanggal push mingguan.

## 4. Progres harian

Tanggal menggunakan **Asia/Jakarta (WIB)**. Tabel ini menampilkan hasil terbaru.
Riwayat lengkap beserta commit dan bukti ada di [progres harian](docs/reports/progress/PROGRESS_DAILY.md).

| Tanggal | Hasil | Verifikasi / tindak lanjut |
|---|---|---|
| 1 Jan 2027 | Kandidat v1.0.2 dan peninjauan pedoman. | [Audit dan batas penerimaan](docs/architecture/MIGRASI_PEDOMAN.md) |
| 10 Des 2026 | Sprint 5 Android ditutup. | 871 tes lulus. FR-48 dan FCM lulus pada APK kandidat di Xiaomi. [Indeks sprint](docs/reports/sprints/README.md) |
| 30 Nov 2026 | Keputusan produk dirangkum dalam draf historis berlabel v0.8 dan dokumentasi kedua repo disusun ulang. | Arah produk terpisah dari acceptance. [Indeks sprint](docs/reports/sprints/README.md) mencatat perubahan yang masih perlu diimplementasikan. |
| 27 Nov 2026 | Redesign Stitch digabung ke `main`. | PR #1 dan bukti Android Studio pada log harian. |
| 25 Nov 2026 | Retensi tanggal dan koreksi nominal Livin diuji ulang. | Hasil recheck, profil UAT, dan batas gate pada log harian. |
| 24 Nov 2026 | Verifikasi jalur Gmail dan login Google di HP fisik, serta penyesuaian cakupan v0.7. | Skenario pilot dan gate lanjutan tercatat pada laporan delivery. |

## 5. Arsitektur dan struktur repository

```mermaid
flowchart LR
    Owner[Pemilik] -->|login PAM| Android[Android Kotlin / Compose]
    Android -->|REST + sesi JWT| Go[Backend Go]
    Android -->|connect/start, buka browser| Google[Google OAuth 2.0]
    Google -->|callback code+state| Go
    Go -->|polling 15 menit: history.list, get| Gmail[Gmail API readonly]
    PubSub[Cloud Pub/Sub] -.->|opt-in rollback: push + OIDC JWT| Go
    Go -->|deep link pam://gmail/connected| Android
    Go --> DB[(Turso / libSQL)]
    Go -->|Merchant tersanitasi + consent kategorisasi| Azure[Microsoft Foundry]
    Go -->|Agregat + consent analisis| Azure
```

Jalur utama memakai **Gmail API mode polling**: pemilik menautkan Gmail lewat browser dari sesi
PAM, refresh token disimpan terenkripsi di server, dan worker backend membaca delta tiap **15
menit** serta backfill 12 bulan bertahap **selama backend hidup** (aplikasi boleh tertutup).
Email diproses di server dan tidak disimpan mentah (tidak ada isi email, PAN, atau ID pesan di
DB/log/Git). Push + `users.watch` + Pub/Sub hanya **opt-in rollback** dan tidak aktif tanpa
konfigurasi topik. Jalur IMAP lama tetap dikompilasi sebagai rollback sampai pemilik menyetujui
cutover, tetapi entri UI-nya sudah dihapus dari Pengaturan. Transaksi server-mode disimpan melalui
Go; merchant bisnis minimal hanya dikirim ke classifier dengan purpose yang sesuai. Payload
analisis agregat tidak diperlebar menjadi raw transaksi/email.

```text
pam-app/
├── app/                    Kotlin, Compose, domain, data, dan pengujian
├── scripts/                Build, QA, dan utilitas
├── docs/
│   ├── agents/             Instruksi menurut peran
│   ├── reports/            Progres, sprint, delivery, review, dan bukti
│   ├── specifications/     SRS dan materi Appendix A
│   ├── product/            Keputusan produk dan rencana
│   ├── architecture/       Arsitektur dan kontrak API
│   ├── operations/         Setup dan operasi
│   ├── design/             Referensi dan prototipe
│   └── archive/            Riwayat dokumen
└── AGENTS.md               Aturan kerja agent
```

Backend Go berada di [0037-API-FinancialMobile](https://github.com/NDI05/0037-API-FinancialMobile).
Gunakan folder saudara `../0037-Backend-Financial` untuk perintah lokal di bawah ini.
Lihat [kontrak Gmail API](https://github.com/NDI05/0037-API-FinancialMobile/blob/main/docs/specifications/contracts/GMAIL_API_CONTRACT.md)
dan [kontrak Google SSO](https://github.com/NDI05/0037-API-FinancialMobile/blob/main/docs/specifications/contracts/GOOGLE_SSO_CONTRACT.md)
untuk integrasi lintas repo.

## 6. Menjalankan proyek lokal

### Prasyarat

- Android SDK; minimum perangkat API 26, compile/target SDK 36.
- JDK 21 untuk Android; Go 1.27.4 di repo backend terpisah (`../0037-Backend-Financial`).
- Wrapper existing menggunakan `.toolchain/`, `.gradle-home/` dan SDK lokal;
  lokasi alternatif didukung melalui konfigurasi wrapper.

Semua perintah berikut dimulai dari root repository `pam-app`.

### A. Backend development terisolasi

```bash
cd ../0037-Backend-Financial
PAM_GOROOT=../pam-app/.toolchain/go \
APP_ENV=development PORT=8080 \
  DATABASE_URL=file:./data/pam-readme-dev.db \
  LLM_PROVIDER=fake CATEGORY_LLM_ENABLED=false \
  ./scripts/go.sh run ./cmd/api
```

Perintah ini memakai database development lokal dan classifier nonaktif. Tidak menggunakan
database UAT pemilik atau membuat panggilan Azure. Untuk audit kompatibilitas, catat jalur login dan registrasi yang masih muncul
di build baseline. SRS Lock v0.4 menetapkan alur masuk Google-only. Konfigurasi rinci: README repo backend dan
[kontrak API](docs/architecture/BACKEND_CONTRACT.md).

### B. Android Studio dan UAT pemilik

Buka direktori `pam-app` di Android Studio. Gunakan JDK 21 sebagai Gradle JDK, pilih
varian `debug`, konfigurasi Run `app`, dan emulator. Tambahkan atau perbarui pengaturan
ini di `local.properties` tanpa menghapus `sdk.dir`:

```properties
PAM_BACKEND_BASE_URL=http://10.0.2.2:18090
```

Gradle membaca `local.properties` saat build. Opsi `-P` dan nilai dari `gradle.properties`
mendahuluinya. Gunakan alamat yang sama saat membuat APK pembanding. `10.0.2.2`
menghubungkan emulator ke host. Perangkat fisik perlu endpoint yang dapat dijangkau atau
alamat loopback yang cocok dengan `adb reverse`.

Jika backend UAT belum berjalan, dari root repo jalankan:

```bash
(cd ../0037-Backend-Financial && PAM_GOROOT=../pam-app/.toolchain/go \
  ./scripts/go.sh build -o /tmp/pam-android-studio-uat-api ./cmd/api)
python3 scripts/run_real_uat_with_classifier.py /tmp/pam-android-studio-uat-api
```

Launcher membaca profil privat di `~/.config/pam/` untuk Turso dan Azure. Untuk profil UAT
pemilik, gunakan `LLM_PROVIDER=azure` di `real-uat.env`. Launcher memakai deployment Azure
yang sudah tersedia di `azure-classifier.env` untuk Analisis. Pastikan port profilnya
`18090` dan `/readyz` merespons dari emulator. Readiness mengecek database.
Uji tombol **Kategorikan dengan AI** serta **Buat Analisis** secara terpisah di UI Android
Studio karena keduanya punya payload, consent, dan batas pemakaian masing-masing. Untuk build CLI UAT,
jalankan `./scripts/build.sh :app:assembleDebug` dengan konfigurasi lokal yang sama.

Profil UAT Analisis membatasi biaya aplikasi di USD0,25 per hari, timeout per panggilan
12 detik, dan maksimal 1.200 token keluaran. Batas classifier tetap terpisah.

Setelah menekan **Run**, masuk ke akun, pilih consent, lalu **Tautkan Gmail lewat browser**
(OAuth Gmail API; tidak ada App Password). Untuk UAT fixture di backend development, backend
disiapkan dengan provider `fake` dan aplikasi tetap memakai alur OAuth yang sama. Fixture/demo
harus berlabel; keberhasilan demo tidak membuktikan data server atau mailbox nyata.

### C. UAT Azure

Ikuti [setup Azure](docs/operations/AZURE_CLASSIFIER_SETUP.md) dan instruksi pemilik/mandat aktif.
Launcher `scripts/run_real_uat_with_classifier.py` **mengaktifkan classifier**; jangan
memakainya sebagai startup development biasa. Pengujian fault injection memakai fixture
terisolasi. README ini tidak mengotorisasi perubahan cloud atau aktivasi pada data nyata.

## 7. Pengujian dan bukti

### Android

```bash
./scripts/build.sh :app:testDebugUnitTest
./scripts/build.sh :app:assembleDebug :app:lintDebug
```

### Varian penilaian

Gunakan profil backend cloud yang diizinkan. Periksa paket dan sertifikat Google sebelum pemasangan. `assessment` dan rilis standar memakai nama paket yang sama dan dapat berbeda tanda tangan. Jangan menimpa rilis pengguna untuk demo.

```bash
./gradlew :app:assembleAssessment :app:testAssessmentUnitTest :app:lintAssessment
./gradlew :app:dependencies --configuration assessmentRuntimeClasspath
```

APK ada di `app/build/outputs/apk/assessment/app-assessment.apk`. Periksa bahwa graf runtime tidak memuat Room, SQLCipher atau WorkManager. Lihat [bukti varian penilaian](docs/reports/evidence/UAT_ASSESSMENT_2026-11-24.md).

### Go (repo backend `../0037-Backend-Financial`)

```bash
cd ../0037-Backend-Financial
PAM_GOROOT=../pam-app/.toolchain/go ./scripts/go.sh test -race -count=1 ./...
PAM_GOROOT=../pam-app/.toolchain/go ./scripts/go.sh vet ./...
PAM_GOROOT=../pam-app/.toolchain/go ./scripts/go.sh build ./...
```

| Jenis bukti | Yang dapat dibuktikan | Bukan bukti untuk |
|---|---|---|
| Unit/regression | Cabang perilaku dan kasus gagal yang diasert | Seluruh UX/runtime nyata |
| Integration | API/persistence/race dalam lingkungan uji | Semua kondisi cloud/perangkat |
| Smoke Azure | Request/response provider tertentu | Akurasi tinggi pada transaksi umum |
| Emulator E2E | Satu alur UI sampai persistence yang diamati | Alur lain atau seluruh sprint |
| Screenshot/layout | State visual yang dirender | Provider call, jadwal background atau TalkBack manual penuh |
| Owner UAT/benchmark | Penerimaan/evaluasi sesuai skenario dan dataset | Klaim bebas defect mutlak |

Evidence yang dilacak: `docs/reports/evidence/` dan [checkpoint](docs/reports/sprints/DELIVERY_S2_S4_CHECKPOINT.md).
Screenshot/status E2E berada pada direktori build lokal sesuai checkpoint, bukan selalu
tersedia di clone baru. `scripts/qa/e2e_update_status.py` menguji cold-start/status panel;
itu **belum** bukti lengkap email baru → delta → server → UI.

Bukti kontrak polling 24 November 2026:
- `scripts/qa/gmail/contract_e2e.py` ([runbook](docs/operations/qa/GMAIL_CONTRACT_E2E_RUNBOOK.md)) — harness black-box provider fake,
  **PASS=82, FAIL=0**: backfill 12/12, sync `202`→`429 sync_cooldown`, restart tanpa duplikat,
  recovery `history.list` 404, rate limit tidak permanen, `watch/stop=0`, push 404. Hasil:
  [GMAIL_CONTRACT_E2E](docs/reports/evidence/GMAIL_CONTRACT_E2E_2026-11-24.md).
- UAT perangkat fisik FIXTURE (HP fisik (serial diredaksi), `adb reverse 18090`): backfill 12/12,
  manual sync + drain, cooldown 429 + hitungan mundur UI, delta saat app ditutup, restart
  backend tanpa duplikat. Hasil: [GMAIL_POLLING_UAT_PHONE](docs/reports/evidence/GMAIL_POLLING_UAT_PHONE_2026-11-24.md).
  Ini bukan bukti live; Gmail live sekarang **PASS** pada akun pilot owner lewat
  [GMAIL_LIVE_IMPORT](docs/reports/evidence/GMAIL_LIVE_IMPORT_2026-11-24.md), sedangkan login Google nyata
  di HP sudah terbukti (G36 **PARTIAL**; Run literal + onboarding Gmail belum) —
  [SSO_LIVE_PHONE](docs/reports/evidence/SSO_LIVE_PHONE_2026-11-24.md).

## 8. Konfigurasi, data, dan biaya

- Consent `GMAIL_READ`, `AI_CATEGORIZATION`, dan `AI_PROCESSING` independen. Tautan Gmail
  memakai OAuth browser; refresh token hanya disimpan terenkripsi di backend (tidak di APK).
  Logout tidak otomatis menghapus tautan akun yang sama; disconnect/deletion dan owner
  isolation mengikuti lifecycle yang berlaku.
- **Target biaya GCP Rp0:** mode polling default tidak membutuhkan Pub/Sub topic/subscription,
  Cloud Run/endpoint publik, maupun verifier OIDC; backfill/delta memakai kuota Gmail API.
  Gate **Rp0 masih OPEN** karena Billing GCP masih tertaut dan pemakaian nyata belum diukur
  (owner).
- Token Turso, key Azure dan secret backend tidak berada di APK/Git/log. Jangan menyalin
  isi `.env` atau konfigurasi privat ke laporan.
- Total arus kas exact minor integer; bulan transaksi memakai Asia/Jakarta.
- USER override dipertahankan. Saran AI bukan keputusan pengguna atau probabilitas akurasi.
- Transaksi tetap tersimpan ketika kategorisasi gagal/budget habis; backend unavailable
  tidak boleh ditampilkan sebagai data kosong atau saldo nol.

| Kontrol classifier | Batas pilot yang dimandatkan |
|---|---|
| Budget runtime global | USD0,10/hari dan USD2/bulan |
| Outbound attempts | 20/owner/hari; 100/backend installation/hari, termasuk retry |
| Ukuran request | Maksimal 5 merchant unik; cap input/completion sesuai kontrak |
| Konkurensi dan retry | Maksimal 2 bersamaan; timeout 20 detik; maksimal 1 retry transient |
| Cloud budget Foundry | USD10/bulan sebagai lapisan luar; dukungan blocking GPT-OSS belum dibuktikan |

Azure menggunakan token berbayar dan kredit Student terbatas; jangan menyebut seluruh stack
selalu gratis. Biaya estimasi token berbeda dari tagihan Azure. Budget dan request cap juga
berbeda dari jaminan jadwal batch; integrasi worker/jadwal masih dalam review.
[Catatan cloud budget](docs/operations/AZURE_MONTHLY_BUDGET_HANDOFF.md) ·
[Verifikasi harga](docs/reports/evidence/azure_price_verification_2026-11-22.md).

## 9. Dokumentasi dan cara berkontribusi

| Lokasi | Isi |
|---|---|
| [Panduan agent](AGENTS.md) · [Panduan per peran](docs/agents/README.md) | Tanggung jawab PM, SE, QA, dan auditor |
| [Status sprint](docs/reports/sprints/README.md) · [Progres harian](docs/reports/progress/PROGRESS_DAILY.md) | Sumber status dan handoff per pekerjaan |
| [Delivery](docs/reports/delivery/) · [Review](docs/reports/reviews/) · [Bukti](docs/reports/evidence/) | Gate, temuan audit, dan artefak uji |
| [Keputusan revisi](docs/product/SRS_PROJECT_REVISION_REGISTER.md) · [Mockup Ringkasan](docs/design/ringkasan-srs/ringkasan.html) | Arah produk dan visual yang menjadi acuan |
| [SRS dan Appendix A](docs/specifications/) · [Alur diagram](docs/specifications/SRS_DIAGRAM_WORKFLOW.md) | Dokumen kebutuhan, sumber diagram, dan verifikasi |
| [Arsitektur](docs/architecture/) · [Operasi](docs/operations/) | Kontrak dan runbook |
| [Arsip](docs/archive/) | Snapshot historis |

Sebelum serah terima, perbarui status sprint yang terdampak dan satu baris
progres tanggal WIB, sertakan bukti yang dijalankan, lalu push commit ke branch kerja.
