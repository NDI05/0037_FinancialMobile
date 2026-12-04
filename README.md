# Finance Mobile — Android

Aplikasi Android untuk mencatat transaksi dan melihat ringkasan per bank. Finance Mobile dikembangkan untuk mata kuliah PAM.

[Repositori API](https://github.com/NDI05/0037-API-FinancialMobile)

<a id="2-status-sprint-dan-fitur"></a>

## Cakupan

- Catat pemasukan secara manual. Pengeluaran juga dapat dicatat manual.
- Hubungkan Gmail untuk mengimpor notifikasi QRIS dan transfer keluar yang berhasil pada format bank yang didukung.
- Lihat ringkasan per bank, cari transaksi, dan kelola kategori serta persetujuan.

## Pratinjau Android

Desain final Stitch untuk implementasi Android v0.3.

<p>
  <img src="docs/specifications/revisi-assets/ui/01-ringkasan.png" alt="Ringkasan per bank" width="220">
  <img src="docs/specifications/revisi-assets/ui/02-transaksi.png" alt="Daftar dan filter transaksi" width="220">
  <img src="docs/specifications/revisi-assets/ui/04-analisis.png" alt="Analisis pengeluaran" width="220">
</p>

## Teknologi

Kotlin, Jetpack Compose, dan Gradle. Proyek memakai Android SDK 36, minimum perangkat API 26, dan JDK 21 untuk build.

<a id="b-android-studio-dan-uat-pemilik"></a>

## Mulai cepat

1. Buka repo ini di **Android Studio** dan pilih JDK 21 sebagai Gradle JDK.
2. Atur `PAM_BACKEND_BASE_URL` di `local.properties` ke API uji yang bisa dijangkau perangkat. Untuk login Google, gunakan `PAM_GOOGLE_SSO_CLIENT_ID` dari konfigurasi uji.
3. Hubungkan perangkat, pilih varian `debug`, lalu jalankan konfigurasi `app`. Untuk UAT workspace, gunakan Xiaomi fisik melalui *wireless debugging*. Aplikasi siap diuji saat layar masuk menampilkan tombol Google. Pada desain final, pilih tab **Daftar** atau **Masuk** dan ketuk **Lanjutkan dengan Google**.

<p>
  <img src="docs/specifications/revisi-assets/ui/06-masuk-daftar.png" alt="Layar Daftar dengan tombol Google" width="180">
  <img src="docs/specifications/revisi-assets/ui/07-pilih-bank-daftar.png" alt="Pemilihan bank pertama" width="180">
</p>

## Pengujian

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug :app:lintDebug
```

Lihat hasil dan batas pengujian perangkat pada [laporan UAT Xiaomi](docs/reports/evidence/ANDROID_XIAOMI_UAT_2026-12-04.md).

## Dokumentasi

| Kebutuhan | Rujukan |
|---|---|
| SRS dan revisi | [Spesifikasi produk](docs/specifications/README.md) |
| Panduan pengguna | [Mulai cepat](#mulai-cepat). Panduan bergambar lengkap tersedia di dokumen Finance Mobile SRS Lock. |
| Kontrak backend | [Dokumentasi API](https://github.com/NDI05/0037-API-FinancialMobile/blob/main/docs/specifications/contracts/FINANCE_MOBILE_V03_OPENAPI.md) |
| Konfigurasi Google | [Panduan Google SSO](docs/operations/GOOGLE_SSO_OWNER_SETUP.md#3-aktifkan-di-build-android) |
| Lingkungan uji dan pemecahan masalah | [Runbook Gmail](docs/operations/qa/GMAIL_CONTRACT_E2E_RUNBOOK.md) · [Panduan Azure](docs/operations/AZURE_CLASSIFIER_SETUP.md) |
| Dokumentasi proyek | [Peta dokumentasi](docs/README.md) · [Kontrak Android–API](docs/architecture/BACKEND_CONTRACT.md) |

## Progres mingguan

| Minggu (WIB) | Ringkasan |
|---|---|
| 16–22 Nov 2026 | Fondasi pencatatan transaksi, onboarding, dan integrasi awal Go. |
| 23–29 Nov 2026 | Navigasi, kategori, Google SSO, dan UI sinkronisasi dikembangkan. |
| 30 Nov–6 Des 2026 | UAT Xiaomi terdokumentasi. UI final Stitch disetujui dan panduan bergambar disusun per 4 Desember. |

[Lihat progres harian](docs/reports/progress/PROGRESS_DAILY.md).

## Ringkasan sprint

| Sprint | Fokus |
|---|---|
| S1–S3 | Fondasi Android, integrasi Go/Gmail, transaksi, dan kategori. |
| S4 | Desain final dan dokumentasi. Desain dan panduan acuan untuk implementasi UI versi final. |
| S5 | Integrasi dan penerimaan perangkat untuk versi final. |

[Lihat status lengkap sprint](docs/reports/sprints/README.md).

## Kontribusi

Gunakan [aturan repo](AGENTS.md) untuk alur kerja. Catat hasil pengujian dan perubahan pada [indeks sprint](docs/reports/sprints/README.md). Laporkan masalah melalui [GitHub Issues](https://github.com/NDI05/0037_FinancialMobile/issues).
