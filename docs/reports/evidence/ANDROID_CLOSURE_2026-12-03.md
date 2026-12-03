# Android v0.3 closure evidence — bank scope, Settings, Assessment, Firebase push

**Tanggal:** 3 Desember 2026 WIB
**Android:** `main` @ `bca25ba` (remote `origin/main` = `bca25ba`); baseline review `00d2a14`
**Backend acuan:** `feat/finance-mobile-v03` @ `f476e1f` (kode/parser `f2fef3f`; baseline review `fb511cd`; P0 bentuk asli Jago ditutup di atas `372a680`)
**Lingkungan:** macOS lokal, JDK 21, Android Gradle Plugin 8.13, Firebase Messaging 26.0.2, Robolectric; tanpa Firebase project, kredensial FCM, OAuth Google/Gmail, Azure, Turso, atau perangkat terhubung.
**Status keseluruhan:** unit/classpath **PASS**; gate provider, device, staging, merge/deploy, dan produksi **NOT RUN**.

## 1. Perintah dan hasil

| Perintah | Hasil |
| --- | --- |
| `./scripts/build.sh compileDebugKotlin` | **PASS** |
| `./scripts/build.sh testDebugUnitTest --tests '*'` | **PASS — 694 tes, 0 gagal, 0 error** |
| `./scripts/build.sh testAssessmentUnitTest --tests '*'` | **PASS — 703 tes, 0 gagal, 0 error** |
| Tes push fokus | `FirebasePushTokenSourceTest` 7/7, `PushNotificationHandlerTest` 4/4, `PushTokenRotationTest` 3/3 |
| Assessment-specific | `AssessmentDurabilityTest` dan `AssessmentVariantTest` lulus di suite 703 |
| `adb devices` | tidak ada perangkat terhubung; UAT perangkat **NOT RUN** |

Suite debug/assessment juga memuat tes fokus berikut:

| Area | Tes | Hasil |
| --- | --- | --- |
| Beranda bank nyata | `BankCardDataTest` (7), `OverviewMonthWindowTest` (2), `OverviewScreenTest` (2) | PASS |
| Analisis per bank | `AnalysisBankScopeTest` (2), `AnalysisFreshnessScreenTest` (5) | PASS |
| Transaksi per bank | `TransactionsPagingTest`, `TransactionFilterStateTest`, `TransactionsTabMonthTest` | PASS |
| Daftar + Bank Lain | `OnboardingViewModelTest` (5) | PASS |
| Pengaturan → Bank | `BankSettingsViewModelTest` (4) | PASS |
| Label + error 409 | `AppErrorCopyCategoryTest`, resource merge | PASS |
| Push opt-in/device | `PushRegistrationCoordinatorTest` (5), `PushNotificationPayloadParserTest` (6), `PamApiClientTest` +4 | PASS |
| Firebase transport | token source config/no-config/exception, DELTA handler, token rotation opt-in/session gates | PASS |

## 2. Perubahan Firebase Messaging

- Dependency `com.google.firebase:firebase-messaging:26.0.2` ditambahkan tanpa plugin `google-services`; tidak ada `google-services.json` yang diwajibkan saat compile.
- `FirebasePushTokenSource` memakai default `FirebaseApp` bila ada, atau menginisialisasi `FirebaseOptions` dari empat nilai runtime hanya bila semuanya terisi. Tanpa konfigurasi ia mengembalikan `null`; install tetap terdaftar dengan `hasPushToken=false` dan tidak ada token palsu.
- `PamFirebaseMessagingService` terdaftar di manifest (`exported=false`, action `com.google.firebase.MESSAGING_EVENT`). `onMessageReceived` hanya meneruskan `remoteMessage.data` ke `PushNotificationHandler`; `onNewToken` memanggil rotasi server hanya bila notifikasi aktif dan ada sesi.
- `PushTokenRotation` memakai `PushRegistrationCoordinator` yang sama, sehingga rotasi idempotent dan tidak menulis device row untuk akun yang sudah logout atau belum opt-in.
- Tidak ada payload amount/merchant/email/ID yang dirender atau ditulis ke log; tes handler memeriksa notification extras dan logcat.

## 3. Matriks temuan PM

Legenda: **PASS** = diverifikasi otomatis di lingkungan lokal; **PARTIAL** = sebagian jalur terbukti, gate lain belum; **NOT RUN** = tidak ada bukti yang dijalankan.

| # | Temuan PM | Perubahan | Status | Bukti |
| --- | --- | --- | --- | --- |
| 1 | Beranda/Analisis memakai hitungan contoh dan tanpa `bankId` | Beranda membaca daftar bank owner + ringkasan per bank; Analisis memakai bank aktif yang sama; Transaksi memfilter `bankId` | **PASS unit** | `BankCardDataTest`, `AnalysisBankScopeTest`, `TransactionsPagingTest` |
| 2 | Daftar hanya katalog; Bank Lain dan Pengaturan → Bank belum terintegrasi | Daftar mengirim `BankSelection.Catalog/Custom`; Pengaturan → Bank mendukung tambah katalog, Bank Lain, rename, arsip, pulihkan | **PASS unit** | `OnboardingViewModelTest`, `BankSettingsViewModelTest`; commit `ee1d487` |
| 3 | Coverage impor tidak berdimensi bank | Migrasi `030 import_job_banks`, counter per bank, fallback manual untuk job legacy | **PASS backend lokal** | `DATA_FOLLOWUP_2026-12-03.md` §1; `TestPerBankCoverageUsesJobBankOutcome`, upgrade 029 → 032 |
| 4 | OI-25 pada baris lama | Audit read-only `pam-audit`; kandidat hanya dari principal+fee+total konsisten; koreksi terpisah dan butuh otorisasi owner | **PARTIAL** — audit sintetis PASS, live NOT RUN | `DATA_FOLLOWUP_2026-12-03.md` §3; 8 baris, 2 kandidat, delta 16.500 minor; snapshot live tidak tersedia |
| 5 | FCM Android dan nama tampilan | Label `Finance Mobile`; opt-in, registrasi install, rotasi token, revoke saat sign-out; `PamFirebaseMessagingService` menerima data DELTA dan menolak payload lain | **PARTIAL** — wiring/unit PASS, delivery live NOT RUN | `5711d27`; tes push di atas. Delivery FCM **NOT RUN** |
| 6 | Classpath Assessment dan suite ulang | Build type `assessment` tidak lagi `initWith(debug)`; exclude transitif `androidx.work`/`androidx.room`; signing/debuggable eksplisit | **PASS** | `45efd43`; suite penuh 703/0 |

## 4. Gate FCM yang masih terblokir

Wiring aplikasi dan unit test **PASS**. Penerimaan/pengiriman nyata belum dapat dijalankan karena input berikut tidak tersedia:

- Firebase project dengan aplikasi Android `com.pam.recap` dan `com.pam.recap.debug`, plus SHA-1 debug/release.
- Salah satu konfigurasi runtime: `google-services.json` (dengan plugin), **atau** empat nilai berikut lewat `-P`, `gradle.properties`, atau `local.properties`:
  - `PAM_FIREBASE_APPLICATION_ID`
  - `PAM_FIREBASE_PROJECT_ID`
  - `PAM_FIREBASE_API_KEY`
  - `PAM_FIREBASE_SENDER_ID`
- Backend uji: `FCM_ENABLED=true`, `FCM_PROJECT_ID`, `FCM_CREDENTIALS_JSON` (service account di luar repo), opsional `FCM_ENDPOINT`, `FCM_WORKER_INTERVAL_SECONDS`, `FCM_MAX_ATTEMPTS`.
- Perangkat Android dengan Google Play Services untuk memperoleh token FCM dan membuktikan delivery DELTA saat app tertutup.

Sampai input tersebut tersedia, status penerimaan/pengiriman FCM adalah **NOT RUN**, bukan PASS. Uji unit tidak menggantikan uji perangkat.

## 5. Gate terpisah yang belum dijalankan

| Gate | Status |
| --- | --- |
| OAuth Google/Gmail live, mailbox nyata Mandiri/BRI/Jago | **NOT RUN** (kredensial/akun owner; lihat `DATA_FOLLOWUP_2026-12-03.md` §6) |
| Azure AI live, evaluasi berlabel manusia | **NOT RUN** |
| Turso/staging, migrasi produksi | **NOT RUN** |
| Build/install APK di perangkat, UAT Daftar + Bank Lain + Login + Pengaturan → Bank + arsip + dua bank | **NOT RUN** (tidak ada perangkat terhubung) |
| Merge backend ke `main`, deploy, koreksi OI-25 data nyata | **NOT RUN** (butuh otorisasi owner terpisah) |

## 6. Risiko residual

- Dedupe transfer Jago memakai ID pesan Gmail; kiriman ulang dengan ID baru masih mungkin tercatat ganda.
- QRIS Jago dan pembayaran generik yang sukses tetap ditahan sampai templatnya tervalidasi. Migrasi `032` juga menahan Jago TRANSFER untuk live.
- Tanpa Firebase project, registrasi push menyimpan install tanpa token; server tidak akan mencoba delivery ke perangkat tersebut.
- Rotasi token hanya berjalan saat notifikasi aktif dan sesi tersedia; callback saat logout sengaja tidak menulis device row.
- Perubahan dokumentasi WIP lain di `docs/reports/progress/PROGRESS_DAILY.md`, `docs/reports/sprints/README.md`, dan `docs/specifications/` tidak dicampur ke commit closure ini.
