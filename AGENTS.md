# PAM — instruksi kerja agent

## Git dan otorisasi pemilik

Pemilik mengklarifikasi pada 22 November 2026 bahwa push sebelumnya memang diotorisasi,
dan menginstruksikan: **setiap commit langsung dipush ke branch kerja yang sama**.

- Setelah commit berhasil, segera push ke branch yang sama di `origin`; gunakan upstream yang
  sesuai atau tetapkan upstream pada push pertama. Verifikasi hasilnya dan laporkan hash/ref.
- Aturan ini menggantikan larangan push pada prompt/checkpoint/review PAM yang lebih lama.
  Tidak perlu meminta izin push lagi untuk setiap commit.
- Commit perubahan yang koheren dan pertahankan pekerjaan aktif pihak lain. Instruksi ini
  tidak berarti otomatis men-stage atau membuat commit dari semua WIP yang belum selesai.
- Jika push gagal, pertahankan commit, tangani penyebab yang aman dan catat status aktual.
  Jangan menggunakan force-push, reset destruktif atau menghapus history untuk memaksakan sinkronisasi.
- Merge dan deployment tetap memerlukan instruksi pemilik tersendiri. Push feature branch
  tidak sama dengan penerimaan gate sprint atau izin merge/deploy.
- Setiap branch baru wajib dihapus dari lokal dan remote setelah pekerjaannya
  terintegrasi ke target yang diotorisasi dan hasil integrasi terverifikasi di remote.
  **Pengecualian: `main`.** Lepaskan worktree yang bersih lebih dahulu dan pastikan
  seluruh perubahan unik sudah terintegrasi. Bila masih ada WIP, tuntaskan atau
  amankan pekerjaannya sebelum penghapusan.

## Sumber kebutuhan dan peran

- Mulai dari [SRS dan Appendix A](docs/specifications/), [register keputusan](docs/product/SRS_PROJECT_REVISION_REGISTER.md),
  dan [indeks sprint](docs/reports/sprints/README.md). SRS v0.7 adalah baseline yang dikumpulkan.
  SRS v0.8 mendokumentasikan revisi produk; status implementasi dan acceptance tetap dicatat
  menurut bukti. Keputusan produk terbuka perlu konfirmasi pemilik.
- Pilih panduan yang sesuai di [docs/agents](docs/agents/README.md): PM untuk koordinasi dan
  penutupan gate, SE untuk implementasi dan perbaikan, QA untuk bukti, auditor untuk review
  independen. Ikuti aturan Git di atas untuk setiap worker dan worktree.
- Backend Go dikelola di [0037-API-FinancialMobile](https://github.com/NDI05/0037-API-FinancialMobile)
  pada checkout saudara `../0037-Backend-Financial`. Format request dan response
  mengikuti kontrak backend. Sinkronkan tautan dan bukti kedua repo bila kontrak berubah.

## Android Studio dan kesetaraan konfigurasi UAT

- Kerjakan dan verifikasi perubahan Android dari proyek `pam-app` yang dibuka di
  Android Studio. Untuk acceptance fitur yang terlihat pengguna, pilih varian `debug`,
  jalankan konfigurasi `app` dari Android Studio pada emulator, lalu uji fitur lewat UI.
  Suite CLI tetap dipakai untuk regresi. Bila Android Studio atau emulator tidak tersedia,
  catat gate Android Studio sebagai `NOT RUN`.
- Untuk UAT pemilik, build dari **Run** Android Studio dan build verifikasi harus memakai
  varian, commit, endpoint Go, database, dan profil provider yang sama. Gunakan konfigurasi
  di [README bagian Android Studio](README.md#b-android-studio-dan-uat-pemilik), dengan
  `PAM_BACKEND_BASE_URL=http://10.0.2.2:18090` di `local.properties` untuk emulator.
  Periksa `BuildConfig` efektif dan `/readyz` dari emulator setelah mengganti konfigurasi.
- Jalankan backend UAT dengan launcher resmi yang memuat profil privat Turso dan Azure.
  Profil UAT pemilik memakai `LLM_PROVIDER=azure` untuk Analisis dan purpose consent
  terpisah untuk classifier. Pertahankan batas biaya. Simpan secret di
  luar repo dan hindari mencetaknya di log atau laporan.
- Bukti dari backend fixture, port terisolasi, provider simulasi, atau varian
  `assessment` harus menyebut profilnya. Gate UAT pemilik memakai build dan profil UAT
  yang sama seperti yang akan dibuka pemilik. Laporkan varian, endpoint, status provider,
  dan hasil UI yang benar-benar dicoba sebelum serah terima.

## Pelaporan wajib sebelum serah terima

Setiap PM, SE, QA, dan auditor menutup tugas dengan memperbarui dokumen yang sudah ada.

1. Perbarui satu baris untuk tanggal WIB yang sama di [progres harian](docs/reports/progress/PROGRESS_DAILY.md).
   Cantumkan hasil, status bukti, rujukan perubahan, blocker, dan langkah berikutnya.
2. Perbarui [indeks sprint](docs/reports/sprints/README.md) serta checkpoint/gate terkait.
   Catat hasil dan sisa pekerjaan. Gunakan `PASS`, `PARTIAL`, `FAIL` atau `NOT RUN`
   untuk acceptance. Untuk tugas dokumentasi, catat jalur yang terdampak dan pertahankan
   status pengujian runtime sesuai bukti.
3. Letakkan runbook di `docs/operations/`, instruksi agent di `docs/agents/<peran>/`,
   serta bukti dan laporan di `docs/reports/`. Tautkan laporan/evidence dari log yang ada
   dan perbarui README jika status ringkas publik berubah.
4. Tautkan hasil uji yang benar-benar dijalankan beserta varian, commit yang diuji, profil,
   dan cakupannya. Jika baris progres ditambahkan dalam commit yang sama, pakai tautan artefak
   atau referensi commit yang diuji, lalu laporkan SHA akhir setelah push.

PM menggabungkan catatan worker ke baris tanggal yang sama. Bedakan bukti segar,
riwayat yang direkonstruksi dari Git, dan laporan yang belum diverifikasi.
Pembaruan status dokumen dan persetujuan gate berjalan sesuai otorisasi masing-masing.

## Diagram SRS dengan Excalidraw

- Untuk membuat atau merevisi diagram SRS, gunakan skill proyek di
  `.agents/skills/excalidraw-diagram/SKILL.md`. Jika belum terpasang, jalankan
  `./scripts/docs/setup-excalidraw-skill.sh` dari root `pam-app`.
- Baca skill sebelum menggambar. Simpan sumber editable `.excalidraw` dan PNG
  hasil render. Periksa gambar sebelum dimasukkan ke dokumen.
- Tempatkan Use Case (A1), ERD (A2), dan Activity (A3) dalam Appendix A.
  A4 Kamus Data tetap tabel Word yang sama definisinya dengan ERD. Ikuti
  [alur kerja diagram SRS](docs/specifications/SRS_DIAGRAM_WORKFLOW.md) untuk
  setup, render, dan pemeriksaan salinan SRS.

## Kerapian dan penghentian implementasi lama

Mulai 23 November 2026, setiap perubahan yang menggantikan implementasi harus menyertakan
pemeriksaan cleanup sesuai [RETIREMENT_POLICY.md](docs/operations/maintenance/RETIREMENT_POLICY.md).

- Setelah pengganti terverifikasi, telusuri referensi/runtime/test/build/script sebelum
  menghapus kode, dependency, konfigurasi atau aset yang sudah tidak dipakai. Perbarui
  import, DI, README, perintah dan tautan yang terdampak dalam perubahan yang koheren.
- Jangan menyimpan implementasi mati sebagai `old`, `backup`, `final2`, atau salinan baru
  di jalur aktif. Kode yang benar-benar pensiun cukup dipertahankan melalui riwayat Git.
- Dokumen historis yang masih diperlukan dapat dipindahkan ke `docs/archive/` dengan
  penanda tanggal/status dan tautan penggantinya. Dokumen aktif harus mudah ditemukan.
- Jangan menghapus migrasi database yang sudah diterapkan, regression tests yang masih
  membuktikan perilaku, fixture interop yang dibutuhkan, data/credential pengguna, atau WIP
  pihak lain. Build/cache bukan histori dokumen; jangan masukkan ke arsip/Git.
- Pertahankan setiap SRS DOCX/PDF yang sudah dikumpulkan sebagai baseline versi tersebut.
  Revisi yang diotorisasi dibuat sebagai versi baru dan dihubungkan dari README serta
  register keputusan. Catat status persetujuan dan penerapan setiap versi.
- Backend Node adalah kandidat audit retirement, bukan perintah menghapusnya segera.
  Pertahankan selama masih ada dependency interop/rollback yang dibuktikan; catat alasan,
  kriteria keluar dan commit referensinya. Instruksi ini tidak mengotorisasi final cutover,
  merge, deployment, penghapusan database atau migrasi data nyata.
- Laporkan ringkas apa yang dihapus/diarsipkan/dipertahankan beserta alasan dan pemeriksaan
  yang relevan. Cleanup masuk definition of done perubahan terkait, bukan alasan menunda
  perbaikan kritis atau memulai refactor seluruh repository di tengah WIP aktif.
