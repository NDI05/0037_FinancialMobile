# Finance Mobile · bukti uji varian penilaian

## Produksi 1.0.2 · 1 Januari 2027 WIB

**PASS terbatas di emulator FinanceMobile.** Pemilik meminta uji produksi melalui emulator. APK Android dari [`f14ec1a`](https://github.com/NDI05/0037_FinancialMobile/commit/f14ec1a7d395f37515558e94c313430a4ec29e73) menggunakan API produksi di Azure dan profil Firebase produksi. [Backend dan verifikasi data](https://github.com/NDI05/0037-API-FinancialMobile/blob/2ce89f4a9a111f92328cdfdb6dff8ca3836cb184/docs/reports/sprints/SPRINTS.md#kandidat-stabilisasi-v102).

| Pemeriksaan | Hasil yang diamati |
|---|---|
| Build | `assembleRelease` dan `lintVitalRelease` lulus. Paket `com.pam.recap`, versionCode 3, versi 1.0.2. Tanda tangan v2/v3 valid. APK tidak memuat alamat backend UAT. |
| Pemasangan | 26.864.624 byte. SHA-256 `413a6f126aaaf932935441f7abd0f37e581e7d68ede66ae8b2ee9bc44a875103` identik pada artefak dan emulator. Pembaruan tanpa menghapus data. |
| Google dan Gmail | Pengguna mengonfirmasi login Google. Ringkasan terbuka. Pengaturan → Akun → Kelola Gmail menampilkan Terhubung dan sinkronisasi menganggur. Ini belum membuktikan impor surel baru. |
| Transaksi | Daftar dan detail menampilkan Email Mandiri. Hanya Mandiri tersedia pada pemilih akun uji. Tidak ada bank yang ditambahkan untuk pengujian. |
| Kategori | Permintaan antrean otomatis berhasil tanpa respons 400. Server membatasi panggilan penyedia saat kuota harian per pemilik tercapai. Masih ada pekerjaan tertunda dan kegagalan karena batas tersebut. Tidak ada perubahan batas biaya atau perintah pengategorian ulang massal. |

**Belum ditutup.** Penerimaan Xiaomi, FCM pada APK ini, DELTA email baru, pengujian Jago dan BRI di profil produksi, evaluasi T12, serta QA independen. Skenario pop-up dengan data sintetis dijalankan di debug. Publikasi APK tidak termasuk langkah pengujian ini.

## Pengujian debug dan assessment 1.0.2 · 1 Januari 2027 WIB

**PASS lokal dan emulator debug. Penerimaan fisik belum dijalankan.** Kode Android berasal dari `bf9a126` dengan perubahan pada commit `f14ec1a` di `fix/finance-mobile-stability`. Profil kedua APK menunjuk ke UAT. Backend [`22f845a`](https://github.com/NDI05/0037-API-FinancialMobile/commit/22f845ac33ad4be92378bfbcea98ab50317ccdc6) saat itu diuji lokal. Pengujian produksi tercatat terpisah di atas.

| Hasil | Debug | Assessment |
|---|---|---|
| Paket | `com.pam.recap.debug` | `com.pam.recap` |
| Versi dan ukuran | 1.0.2-debug · 51.758.443 byte | 1.0.2 · 29.333.067 byte |
| SHA-256 | `df6915862f073cc7f28fa737154dc043d43eb5b0f45882e6f130e53f67e73bcb` | `69053c0d80720255a5cb405095b34e7899b36ed6e4b9308195570bcb106285bd` |
| Tes unit | 888 lulus dalam 123 kelas | 899 lulus dalam 125 kelas |
| Gagal, error, dilewati | 0 / 0 / 0 | 0 / 0 / 0 |
| Lint | 0 error, 300 peringatan, 1 saran | 0 error, 300 peringatan, 1 saran |
| DEX Room, WorkManager, SQLCipher | Ketiganya ada | Ketiganya tidak ditemukan |
| Pustaka asli SQLCipher | 4 | 0 |
| Pemasangan | Emulator, hash cocok | NOT RUN |

Kedua tanda tangan lulus pemeriksaan `apksigner verify`. Varian penilaian menggunakan kunci debug dengan ID paket yang sama seperti rilis standar. Jangan menimpa rilis yang terpasang atau menghapus data untuk memaksakan instalasi.

### Cara mengulangi pemeriksaan

Gunakan konfigurasi uji privat. Jalankan dari akar repo Android.

```sh
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest :app:assembleAssessment
./gradlew :app:testDebugUnitTest :app:testAssessmentUnitTest :app:lintDebug :app:lintAssessment
./gradlew :app:dependencies --configuration assessmentRuntimeClasspath
for variant in debug assessment; do
  apk="app/build/outputs/apk/$variant/app-$variant.apk"
  apksigner verify "$apk"
  shasum -a 256 "$apk"
  apkanalyzer dex packages --defined-only "$apk" | grep -E 'androidx[.]room|androidx[.]work|net[.]zetetic|com[.]pam[.]recap[.]ui[.]widget'
  unzip -Z1 "$apk" | grep -c 'libsqlcipher[.]so$' || true
done
```

- **Widget.** Tiga tes di `WidgetProviderTest` gagal pada baseline `f3a65f9` saat Glance memerlukan `CoroutineWorker`. Pada varian penilaian, tampilan yang sama dirender langsung ke RemoteViews. Ke-15 tes kelas tersebut lulus di kedua varian. `AssessmentWidgetTest` memeriksa dua ukuran dan isolasi pemilik. Graf runtime penilaian tidak memuat Room, WorkManager atau SQLCipher.
- **Berkas.** `AssessmentFileTest` menulis sesi sintetis ke DataStore, membuka ulang berkas dan memeriksa pembersihan identitas saat keluar. Penafsiran D.9 tetap perlu konfirmasi.
- **Emulator.** Pada APK debug yang sama, buka Transaksi, pilih bank dan bulan berisi impor lalu buka detailnya. Label “Email Mandiri”, “Email Jago” dan “Email BRI” sesuai pada daftar dan detail. Pemilihan BRI diulang setelah otomasi sempat gagal menemukan opsi pada panel.
- **Pesan kategori.** `ClassificationPopupDeviceTest` lulus di emulator. Keadaan sintetis 776 transaksi diganti hasil 123 dengan 17 sementara. Pesan pertama hilang saat diganti, hanya ada satu pemberitahuan, posisi baris uji tetap, dan pesan terakhir hilang otomatis. Uji ini tidak mengirim ulang transaksi pemilik dan tidak mengukur akurasi AI.
- **Batas.** Login pada APK penilaian, uji Xiaomi atas perubahan ini, pengujian T12 dan QA independen lengkap belum ditutup. [Audit pedoman dan pertanyaan untuk dosen](../../architecture/MIGRASI_PEDOMAN.md)

---

## Arsip pengujian 24 November 2026

Paket, profil, dan angka di bawah berlaku untuk build terdahulu.


Status: **PASS (audit statis + build/test), install-verify NOT RUN**
Owner: w-qa · Backend: tidak terlibat (varian offline/foreground-only) · Repo HEAD: `4dacad7` (`feat/c2-android`)

## 1. Tujuan
Membuktikan klaim matriks S4.4: varian `assessment` dapat di-build dan diuji, **tanpa** Room/SQLCipher/WorkManager, dengan batasan foreground-only — memakai bukti baru (bukan mengutip hasil lama).

## 2. Perintah yang dijalankan (terisolasi, serial `/tmp/pam-build.lock`)
```
./scripts/build.sh :app:assembleAssessment
./scripts/build.sh :app:testAssessmentUnitTest --rerun-tasks
./scripts/build.sh :app:dependencies --configuration assessmentRuntimeClasspath
```
Artefak:
- Log build+test+deps: `docs/reports/evidence/assets/pm_qa_2026-11-24/assessment_build_test_2026-11-24.log`
- Graf dependensi: `docs/reports/evidence/assets/pm_qa_2026-11-24/assessment_runtime_classpath_2026-11-24.txt`
- Hasil tes: `app/build/test-results/testAssessmentUnitTest/*.xml`
- APK: `app/build/outputs/apk/assessment/app-assessment.apk` (24.343.538 byte, 24 Nov 2026 08:37)

## 3. Hasil
| Cek | Hasil |
|---|---|
| `assembleAssessment` | **RC=0** (BUILD SUCCESSFUL) |
| `testAssessmentUnitTest --rerun-tasks` | **RC=0**; **523 tes, 0 failure, 0 error, 0 skipped**, 72 suite (termasuk `AssessmentVariantTest` 4 tes & `AssessmentDurabilityTest` 9 tes) |
| `dependencies assessmentRuntimeClasspath` | **RC=0**; grep `androidx.room`, `sqlcipher`, `androidx.work`/`work-runtime` = **0 baris** |
| APK badging | `package name='com.pam.recap.debug' versionName='1.0.0-debug' targetSdkVersion=36` |
| Native lib assessment | hanya `libandroidx.graphics.path.so`, `libdatastore_shared_counter.so` — **tidak ada `libsqlcipher.so`** |
| Native lib debug (pembanding) | `libsqlcipher.so` untuk arm64-v8a/armeabi-v7a/x86/x86_64 (mis. 5.797.528 byte arm64) |
| Dex strings assessment vs debug | `androidx.room`: **0** vs 847 · `RoomDatabase`: **0** vs 192 · `net.zetetic`: **0** vs 63 · `sqlcipher`: **0** vs 56 · `androidx.work`: **0** vs 863 · `WorkManager`: **0** vs 104 · `WorkManagerImpl`: **0** vs 29 |

Catatan interpretasi: string `Landroid/database/sqlite/SQLiteDatabase;` di dex assessment berasal dari **framework Android** (`android.database.sqlite`) via core-ktx, **bukan** SQLCipher/net.zetetic/Room. Tidak ada provider inisialisasi WorkManager yang aktif di assessment (string `androidx.work` = 0).

## 4. Batasan yang harus dicatat di matriks
- **assessment tidak dapat berdampingan dengan debug**: `applicationId` sama (`com.pam.recap.debug`, tanpa suffix) → `adb install` assessment akan **mengganti** app debug terpasang. Karena itu varian ini **tidak dipasang** ke emulator UAT (menghindari merusak sesi/instalasi debug yang dipakai walk-through); bukti install di perangkat = **NOT RUN (by design)**.
- Varian assessment = **foreground-only**: tidak ada WorkManager → tidak ada sinkronisasi/pekerjaan background, tidak ada Room/SQLCipher → tidak ada DB lokal terenkripsi. Data akun lokal memakai DataStore/berkas, bukan Room.
- Audit ini statis/dependensi + unit test; bukan pengukuran runtime memori/APK startup.

## 5. Reproduksi (jika diminta install-verify)
```
# build dengan backend UAT (opsional, assessment tidak butuh)
PAM_BACKEND_BASE_URL=http://10.0.2.2:18090 ./scripts/build.sh :app:assembleAssessment
adb -s <serial> install -r app/build/outputs/apk/assessment/app-assessment.apk   # MENIMPA debug
# setelah selesai, kembalikan build debug:
PAM_BACKEND_BASE_URL=http://10.0.2.2:18090 ./scripts/build.sh :app:assembleDebug
adb -s <serial> install -r app/build/outputs/apk/debug/app-debug.apk
```
Data aplikasi tidak terhapus oleh `install -r`, tetapi sesi login lama bisa menjadi stale setelah berganti backend/varian.

## 6. Kesimpulan
Klaim S4.4 “build & test varian assessment tanpa Room/SQLCipher/WorkManager” **terbukti ulang 24 Nov 2026** dengan RC build/test/deps 0, 523 tes lulus, dan audit APK/dex/native-lib yang menunjukkan ketiadaan tiga dependensi tersebut. Satu batasan operasional wajib tercantum: **assessment tidak koexist dengan debug** dan varian ini **tidak di-install** pada device UAT (NOT RUN by design).
