# Indeks sprint dan revisi

Status ini merangkum catatan PAM per 5 Desember 2026 WIB. Baseline requirement adalah SRS v0.7
yang sudah dikumpulkan. Kandidat SRS v0.8 sudah diserahkan untuk review; implementasi dan acceptance produk untuk
kandidat tersebut masih pending. Tabel ini mengarahkan tindak lanjut, bukan bukti pengujian baru.

| Tahap | Status saat ini | Tindak lanjut | Catatan kanonis |
|---|---|---|---|
| S1 — Fondasi | Baseline tersedia; tidak menyatakan seluruh proyek lulus. | Gunakan sebagai baseline dan jangan buka ulang tanpa temuan baru. | [Ringkasan proyek](../../../README.md#2-status-sprint-dan-fitur) |
| S2 — Android–Go, Gmail/import, classifier, auto-sync, status UI | **PARTIAL / aktif** menurut ringkasan terakhir; acceptance harus dicocokkan ke source dan bukti terbaru. | Lanjutkan jalur Gmail API polling; perbarui tiap gate dengan hasil fresh dan label NOT RUN bila belum dijalankan. | [Checkpoint S2–S4](DELIVERY_S2_S4_CHECKPOINT.md) · [Gate delivery](../delivery/FINAL_GATES_GMAIL_YEARLY_WORKFLOW_2026-11-24.md) |
| S3 — CRUD transaksi/kategori dan dynamic fields | Belum lulus gate menurut ringkasan terakhir; sebagian backend tersedia. | Cocokkan cakupan aktual dengan kontrak v0.7 dan matriks acceptance; catat gap Android/UI. | [Matriks C01–C25](../delivery/ACCEPTANCE_C01_C25.md) · [Checkpoint](DELIVERY_S2_S4_CHECKPOINT.md) |
| S4 — visual dan cutover varian penilaian | Belum lulus gate menurut ringkasan terakhir. | Tinjau hanya acceptance yang masih ada di baseline dan scope resmi; pertahankan status fitur yang dipensiunkan. | [Gate delivery](../delivery/FINAL_GATES_SRS_V07_2026-11-24.md) · [Evidence](../evidence/) |
| S5 — operasional, benchmark, perangkat, owner UAT | Gate akhir masih terbuka. | Selesaikan gate pemilik yang tersisa dan lampirkan bukti aktual; merge/deploy tetap mengikuti otorisasi terpisah. | [Checklist owner](../delivery/OWNER_ACTION_CHECKLIST_2026-11-24.md) · [Evidence](../evidence/) |
| Sprint 5 Android — Paket A–G | **IMPLEMENTED; gate `c504297` PASS, UAT Xiaomi PARTIAL.** `feat/sprint-5-android` `5ba63f6` (kode/APK `c504297`): auth Google-only dengan rute ditentukan identitas server, FR-27 sumber server + pagination, hero Analisis gross outflow + cakupan, retry kategori terpisah, widget 4×2 MIUI, R-08. **791 tes/0**, lint **0 error/308 warning**, APK 51.480.951 B `4da74611…cb31`. UAT: auth akun terdaftar dan widget 4×2 hangat PASS; cold widget tap, filter FR-27, Analisis, status kategori, akun baru, FCM, dan hapus end-to-end belum selesai. | Reconnect Xiaomi (wireless debugging), sediakan akun Google uji baru + `PAM_FIREBASE_*`, lalu putuskan FR-27 `day`/`from`/`to`, retry kategori, dan rute kata sandi OpenAPI. Merge/deploy menunggu otorisasi. | [Status paket A–G](../evidence/SPRINT5_ANDROID_2026-12-05.md) |
| Kandidat SRS/project v0.8 | **Diserahkan untuk review. Implementasi/acceptance produk: PENDING.** | Tinjau kandidat dan catat keputusan reviewer; implementasi serta gate produk menunggu review/otorisasi. | [Kandidat v0.8](../../specifications/README.md) · [Register revisi](../../product/SRS_PROJECT_REVISION_REGISTER.md) |

Untuk detail harian, lihat [log progres](../progress/PROGRESS_DAILY.md). Status lama dalam checkpoint dan
laporan bertanggal tetap merupakan snapshot historis sampai ada verifikasi baru.
