# Indeks sprint dan revisi

Status ini merangkum catatan Finance Mobile per 1 Januari 2027 WIB. Baseline requirement adalah **SRS Lock
v0.4 (4 Desember 2026)** beserta keputusan pemilik pada
[draf revisi SRS kanonis](../../specifications/DRAF_REVISI_SRS_FINANCE_MOBILE.md). Implementasi Sprint 5 mengacu pada SRS Lock, desain Stitch
final, dan handler/OpenAPI yang dipatok. Tabel ini mengarahkan tindak lanjut, bukan bukti pengujian
baru.

| Tahap | Status saat ini | Tindak lanjut | Catatan kanonis |
|---|---|---|---|
| S1 — Fondasi | Baseline tersedia; tidak menyatakan seluruh proyek lulus. | Gunakan sebagai baseline dan jangan buka ulang tanpa temuan baru. | [Ringkasan proyek](../../../README.md#2-status-sprint-dan-fitur) |
| S2 — Android–Go, Gmail/import, classifier, auto-sync, status UI | **PARTIAL / aktif** menurut ringkasan terakhir; acceptance harus dicocokkan ke source dan bukti terbaru. | Lanjutkan jalur Gmail API polling; perbarui tiap gate dengan hasil fresh dan label NOT RUN bila belum dijalankan. | [Checkpoint S2–S4](DELIVERY_S2_S4_CHECKPOINT.md) · [Gate delivery](../delivery/FINAL_GATES_GMAIL_YEARLY_WORKFLOW_2026-11-24.md) |
| S3 — CRUD transaksi/kategori dan dynamic fields | Belum lulus gate menurut ringkasan terakhir; sebagian backend tersedia. | Cocokkan cakupan aktual dengan kontrak v0.7 dan matriks acceptance; catat gap Android/UI. | [Matriks C01–C25](../delivery/ACCEPTANCE_C01_C25.md) · [Checkpoint](DELIVERY_S2_S4_CHECKPOINT.md) |
| S4 — visual dan cutover varian penilaian | Belum lulus gate menurut ringkasan terakhir. | Tinjau hanya acceptance yang masih ada di baseline dan scope resmi; pertahankan status fitur yang dipensiunkan. | [Gate delivery](../delivery/FINAL_GATES_SRS_V07_2026-11-24.md) · [Evidence](../evidence/) |
| S5 — operasional, benchmark, perangkat, owner UAT | **DITUTUP · 10 Desember 2026 WIB.** Pemilik menyetujui integrasi kandidat Android setelah kuitansi dan FCM lulus di APK yang sama. | Evaluasi mesin impor dan kategori R-10 masuk rencana rilis berikutnya. Copy status, kebijakan retensi cadangan, dan retry paksa tetap tercatat sebagai pekerjaan lanjutan. | [Bukti penutupan](../evidence/QA_SPRINT5_2026-12-09.md#penutupan-10-desember-2026) |
| Pembaruan Android 1.0.1 — ikon peluncur | APK bertanda tangan lulus uji pemasangan pembaruan dan tampilan ikon di Xiaomi. | Tinjau kandidat sebelum publikasi GitHub Releases. | [Progres 14 Desember](../progress/PROGRESS_DAILY.md#tabel-progres-per-hari) |
| Sprint 5 Android — Paket A–G | **PASS dengan catatan; gate kode `3a4bf82` PASS, UAT Xiaomi final 6 Des PASS terbatas.** `feat/sprint-5-android` kode `3a4bf82`: auth Google-only, FR-27 sumber server + pagination, hero Analisis gross outflow + cakupan, retry kategori terpisah, widget 2×2/4×2 dingin & hangat, R-08 guard. **817 tes/0**, lint **0 error/307 warning/1 hint**, APK 51.480.951 B `2f049613…6af1` (checksum terpasang cocok). UAT final APK `2f049613`: auth sesi, Ringkasan, widget 4×2/2×2 dingin + 4×2 hangat, FR-27 sumber + 100 baris + akhir daftar, Analisis all-bank November/Desember regenerate, Kategori/Gmail tampilan, dan FCM sintetis foreground/background/proses mati/opt-out/tap PASS. **OPEN:** filter tanggal FR-27, pasangan baris identik 13 Nov, retry kategori. **BLOCKED:** FCM backend `DELTA`→`SENT` (tanpa bukti DB `SENT`), onboarding akun baru, R-08 `COMPLETED`; defect resurrection R-08 ditemukan di backend. | Putuskan FR-27 `day`/`from`/`to`, audit duplikat 13 Nov, semantik retry kategori, rute kata sandi/schema OpenAPI, dan perbaikan R-08 + sweep + masa simpan cadangan. Merge/deploy menunggu otorisasi. | [Status paket A–G](../evidence/SPRINT5_ANDROID_2026-12-05.md) |
| Sprint 5 — remediasi 6 Des (R-08, FR-27, OpenAPI) | **PASS kode/tes; FR-27 live PASS; R-08 live + FCM BLOCKED.** Backend integrasi `work/sprint5-integration` `273344b` → `bafb011`: sweep R-08 lengkap + guard + `cmd/sweep` + worker report-only; batas `202` menutup sesi/login/refresh/klaim job (`2222abd`); schema `Transaction`/`Category` + tes kontrak (`e484bd1`); `pam-sweep` ikut deploy (`7b9a336`); `go vet`, `go build`, dan `go test ./...` PASS. Android `d1f918b`: date picker + query `day` + reset pagination, job `FAILED`/`cached`/atribut JSON/body budget dipetakan; **838 tes/0**, lint **0 error/307 warning**, APK 51.874.667 B `02c699bd…067c` terpasang dan checksum cocok. **FR-27 live PASS** pada build `762b58c5…3033` (kode `d1f918b`): 4 Des → 6 baris, 3 Des → 2 baris, hapus chip memulihkan bulan; picker menolak hari setelah hari ini. **BLOCKED:** R-08 `COMPLETED`/sweep host (tanpa akun uji + otorisasi), FCM `DELTA`→`SENT` (tanpa email baru + akses DB/SSH), onboarding akun uji; QA penuh NOT RUN (free usage limit). | Siapkan akun Google uji kosong, akses DB/SSH read-only, preflight `PENDING`, kebijakan cadangan/retry; lalu QA independen dan merge/deploy dengan otorisasi. | [Remediasi](../evidence/SPRINT5_ANDROID_2026-12-05.md#remediasi-6-desember-2026-lanjutan) |
| Sprint 5 Android — verifikasi defect lanjutan | **FIXED; tercakup pada gate final `3a4bf82`.** `work/sprint5-feature` kode `88b26ee` (basis `5d2b5ee`): pill status memakai proyeksi hosted Gmail, proyeksi server dimuat saat sesi baru tersedia, kegagalan daftar kategori dipisahkan dari filter tidak ditemukan, bar refresh filter dirender, dan copy English diperbaiki. **801 tes/0**, `assembleDebug` PASS, lint **0 error/307 warning/1 hint**, APK 50.065.455 B `97d846a3…`. | Tidak ada tindakan terpisah; hasil UAT final ada di baris Paket A–G dan dokumen bukti. | [Verifikasi defect 5 Des](../evidence/SPRINT5_DEFECT_FIXES_2026-12-05.md) |
| SRS Lock v0.8 dan revisi R-01–R-09 | **SRS Lock terbit 4 Desember 2026; implementasi Sprint 5 mengikuti SRS Lock, Stitch final, dan handler/OpenAPI yang dipatok.** Acceptance produk: PASS terbatas pada jalur yang tercantum; keputusan baru dicatat sebagai usulan revisi, belum diterapkan ke dokumen rilis. | Tinjau usulan revisi 6–8 Desember (FR-27 `day`, duplikat 13 Nov, retry kategori, R-08 resurrection/sweep/cadangan, schema OpenAPI, pemulihan Gmail) dan setujui sebelum penerapan berikutnya. | [Spesifikasi](../../specifications/README.md) |
| Sprint 5 — 8 Des (privacy, release pair, Gmail, FR-27) | **PASS terisolasi/device; gate data nyata BLOCKED.** Backend `work/sprint5-integration` `33962f9`: `pam-api`+`pam-sweep` satu pasangan rilis dengan verifikasi checksum artifact dan rollback kedua binary; migrasi `036` + `pam-privacy` CAS/audit untuk membatalkan satu request `PENDING`; recovery Gmail memisahkan 404 `history.list`/`messages.get`, mencatat skip `message_missing`, dan memakai anchor DELTA bersih/`connected_at`. `go vet`, `go build`, seluruh tes Go, dan race subset PASS; harness rollback 10 kasus/57 assertion PASS; 15 tes recovery PASS. Android APK `02c699bd…` di Xiaomi `21061119AG`: FR-27 filter hari sebelum pagination, hapus chip, detail/pagination, dan tombol status kategori tanpa Gmail sync PASS; 838 tes, lint 0 error. | **BLOCKED:** deploy host (grant sudo + akun + persetujuan SHA), pembatalan UAT (menunggu persetujuan setelah dry-run), Gmail live (PENDING + akses host), R-08 preflight/`COMPLETED`, audit 13 Nov, FCM live, QA independen. Sweep tetap OFF. | `33962f9` (backend), `ede3f9f` (Android docs) |
| Sprint 5 — 9 Des (CANCELLED, rilis tiga binary, recovery live, receipt re-entry) | **PASS lokal/perangkat + live UAT; FCM tampilan/tap dan COMPLETED tetap BLOCKED.** Android awal `012ad6c` (847 tes, APK `25323359…`); final `ddd9908`+`89bba97`: kartu Settings per-owner, layar CANCELLED dibuka ulang di Xiaomi, 857 tes/0, lint 0 error/307 warning, APK `17a6ceb3…` terpasang dengan data utuh. Backend kode `7a574f6`, docs `8e5a0b5`; host rilis `73bc085…`; schema 36 terverifikasi langsung, tiga checksum cocok, sweep OFF. **Live:** request `CANCELLED` 15.45 WIB, `pending=0`, satu audit; recovery 26 transaksi pasca-4 Des (7 + 19 pada 5–9), 0 duplikat fingerprint, 0 job terbuka, kursor maju; 13 event/13 delivery `SENT`, 26/26 transaksi tepat satu event. Tiga email bank alami baru (19.19/19.37/20.30 WIB) diimpor dan service FCM perangkat berjalan; tampilan/tap tidak tertangkap karena APK final dipasang setelah notifikasi. | **BLOCKED:** satu email bank alami baru setelah APK final + screenshot notifikasi/tap; uji `COMPLETED` dengan akun Google uji kosong, DB terisolasi, preflight, dan otorisasi sweep. **PENDING:** copy tombol status “Kembali ke layar masuk” perlu diselaraskan; signed-out re-entry belum punya pintu UI. Merge/deploy baru menunggu otorisasi. | [Receipt re-entry](../evidence/DELETION_RECEIPT_REENTRY_2026-12-09.md) · [QA](../evidence/QA_SPRINT5_2026-12-09.md) · `89bba97` (Android), `8e5a0b5` (docs backend) · QA final `89bba97` PASS |
| Sprint 5 — penerimaan final 10 Des | **PASS.** Xiaomi `21061119AG`, APK kandidat `7af3294c…`: kuitansi `CANCELLED` terbuka dari layar masuk setelah restart, refresh tetap pada status yang sama, dan ketukan notifikasi FCM membuka Transaksi pada APK yang sama. Login Google nyata dan penghapusan sampai `COMPLETED` lulus pada backend terisolasi skema 36. **871 tes Android, 0 gagal**, `assembleDebug` lulus dengan hash APK sama, lint 0 error. | Pemilik menyetujui merge Android ke `main`. Integrasi ini mencakup commit kode `baf005d`. | [Bukti penutupan](../evidence/QA_SPRINT5_2026-12-09.md#penutupan-10-desember-2026) |

Untuk detail harian, lihat [log progres](../progress/PROGRESS_DAILY.md). Status lama dalam checkpoint dan
laporan bertanggal tetap merupakan snapshot historis sampai ada verifikasi baru.


## Kandidat stabilisasi v1.0.2

**1 Januari 2027 WIB · PARTIAL.** Aplikasi tetap dalam cakupan SRS. Branch
`fix/finance-mobile-stability` menangani antrean, retensi, status kegagalan,
label bank, pesan kategori, refund dan widget. Backend pasangan `22f845a`
diuji secara lokal lalu dipasang di produksi. Pengeluaran email ambigu yang memenuhi syarat dapat
menerima kategori sementara yang terpisah dari penetapan AI dan koreksi pemilik.

- **PASS** · 888 tes debug, 899 tes assessment, lint tanpa error dan kedua APK berhasil dibangun. Tiga kegagalan widget lama sudah teratasi.
- **PASS emulator debug** · nama tiga bank di daftar serta detail, satu pesan yang hilang otomatis tanpa memindahkan baris uji. [Bukti dan batas pengujian](../evidence/UAT_ASSESSMENT_2026-11-24.md)
- **PASS terbatas di produksi** · APK release `f14ec1a` dengan backend `22f845a` di Azure. Login Google, Ringkasan, status Gmail, daftar dan detail Mandiri terverifikasi di emulator. Antrean otomatis berjalan. Batas harian AI tercapai.
- **NOT RUN** · penerimaan Xiaomi dan FCM untuk APK ini, DELTA baru, T12 berlabel manusia dan QA independen lengkap. Tidak ada perintah pengategorian ulang massal.
- [R-11](../../specifications/DRAF_REVISI_SRS_FINANCE_MOBILE.md#r-11--stabilisasi-v102) dan [selisih pedoman OI-27](../../architecture/MIGRASI_PEDOMAN.md) mencatat keputusan pemilik.

### APK sebelumnya dan skenario UAT

Bukti berikut mengacu pada build lama `96c81c9`. Gunakan hash dalam laporan pengujian di atas untuk membedakan kandidat terbaru.

APK release lokal bertanda tangan menggunakan endpoint UAT yang sudah ada.
SHA-256 `aac8dba5eed8a261cad5975a6efd920494b064f38a355902220518fd83e4db44`.
Build ini belum mengandung backend kandidat yang dideploy. APK disimpan di
luar repository untuk pemeriksaan pemilik.

| Skenario pada Xiaomi | Hasil yang perlu diperiksa |
|---|---|
| Periksa kategori dengan 51+ transaksi | Permintaan maksimal 50 ID, tidak ada pekerjaan ganda saat ulang. |
| Putuskan koneksi saat pemindaian | Status perlu perhatian, tanpa klaim antrean kosong. |
| Batas tahun dan bulan | Transaksi pada batas retensi tercakup. |
| Refund lintas bulan dan bank | Kategori dan arus kas cocok dengan data uji terisolasi. |
| Edit catatan dan kategori | Asal AI dipertahankan saat catatan berubah, pilihan kategori eksplisit menjadi USER. |

Skenario yang mengubah data memerlukan lingkungan terisolasi. Status penerimaan Xiaomi untuk build ini tetap NOT RUN.

### Riwayat audit sebelum perbaikan widget

Jalur ringkasan lokal Android kini mengambil debit rujukan lintas bulan
secara berkelompok dan membatasi pencarian menurut pemilik. Perubahan debit
juga menaikkan revisi bulan refund terkait. Tes debug 879/0 dan lint 0 error. Assessment 888 tes, 3 gagal pada
WidgetProviderTest karena CoroutineWorker; tiga kegagalan yang sama
direproduksi pada baseline f3a65f9.
APK di atas dibangun dari kode `96c81c9`, versi 1.0.2, 26.844.144 byte.

Sesi OpenCode memakai `opencode/deepseek-v4.1-flash-free#max`. Seluruh
sesi berhenti karena HTTP 429 batas penggunaan gratis. Hasil parsial tidak
menutup QA independen. Tidak ada penggantian model. ID sesi dan cakupan

| Peran | Sesi | Status |
|---|---|---|
| Lead | `ses_d2ef05db2ffeKbMFDuQdZsNza9` | PARTIAL |
| Android | `ses_d2ef09573ffeoKLAIUXyvTqsQR` | PARTIAL |
| Backend | `ses_d2ef0844effeToZEn82l6rSD4K` | PARTIAL |
| Finansial | `ses_d2eeded91ffeAOfDktshrluuwO` | PARTIAL |
| AI | `ses_d2eeded90ffe59hJCVaaEptbcP` | PARTIAL |
| Basis data | `ses_d2eeded91ffeNEDa6uSu08tvll` | PARTIAL |
| Kontrak | `ses_d2ea58f49ffeJ56boft6qxpFkH` | BLOCKED |
| QA independen | `ses_d2ea58f49ffeUq9zkcLugiJWzf` | BLOCKED |

Evaluasi T12 dengan label manusia, penerimaan Xiaomi, dan pengukuran
RPO/RTO operasional masih BLOCKED/NOT RUN. Tidak ada deploy atau perubahan
data produksi. Pengujian lokal dan review integrasi dilakukan oleh pemimpin
pekerjaan setelah kuota OpenCode habis.
