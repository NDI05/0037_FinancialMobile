# Akses ulang kuitansi penghapusan — 9 Desember 2026

Status: **PASS perangkat untuk akses ulang CANCELLED; FCM tampilan/tap tetap BLOCKED.**
Dokumen ini merangkum perbaikan Android, verifikasi Xiaomi, dan bukti DELTA→FCM setelah
recovery. Tidak ada email, nominal, ID transaksi/pesan/request, token, atau kuitansi yang
dicatat di sini; tangkapan layar mentah disimpan di direktori bukti privat di luar repo.

## 1. Pin yang diuji

| Objek | Nilai |
| --- | --- |
| Android fitur | `ddd9908` (`feat/sprint-5-android`) |
| Android final | `89bba97` (menutup fallback lintas-owner) |
| Backend kode | `7a574f6`; dokumen `8e5a0b5` (`work/sprint5-integration`) |
| Host UAT | rilis `73bc085…-48252147904-1`; schema 36; sweep OFF |
| APK final terpasang | `17a6ceb306c53792a849ca3bbb60fc9950f7b4e18641a2328c4d2dbfceab5610` |
| Ukuran APK | 51.607.891 byte |
| Perangkat | Xiaomi `21061119AG`, Android 13, wireless debugging |

APK final dibangun dari worktree Android `89bba97` dan dipasang dengan `adb install -r`
(`lastUpdateTime` 9 Des 20.46.56 WIB; `firstInstallTime` tetap 5 Des 19.04.07 WIB). Data
aplikasi dipertahankan. Hash APK di perangkat dibaca ulang dan sama persis dengan hash build.

## 2. Perubahan

- `SettingsViewModel` mengekspos `hasDeletionReceipt` hanya bila
  `DeletionReceiptStore.read(session.ownerId)` berhasil. `readLast()` tidak dipakai untuk
  gerbang Settings, sehingga kuitansi akun lain di perangkat yang sama tidak memunculkan kartu.
- `SettingsScreen` menampilkan kartu baca-saja **Status penghapusan** di bagian Data & privasi
  hanya saat flag itu benar. Kartu tidak membuat permintaan baru.
- `PamDestination.DeletionStatus` menerima `ownerId`; `DeletionStatusViewModel` memakai
  `read(ownerId)` untuk jalur Settings, memakai receipt dari route untuk alur 202, dan memakai
  `readLast()` hanya bila tidak ada receipt maupun owner di route (jalur signed-out).
- Bila route menyebut owner tetapi kuitansi owner itu tidak ada, layar menampilkan
  `NotFound` dan **tidak** jatuh ke kuitansi akun lain.
- Tombol kembali pada layar status memakai `popBackStack()` bila ada tujuan sebelumnya, lalu
  jatuh ke layar masuk hanya bila tidak ada. Alur 202 yang mengganti seluruh stack tidak berubah.

## 3. Verifikasi Xiaomi

Sesi dimulai dari layar masuk karena 202 telah mencabut sesi. Pemilik menyetujui sign-in ulang
dengan akun yang sama melalui pemilih akun Google; tidak ada akun lain yang ditambahkan dan tidak
ada permintaan penghapusan baru.

| Langkah | Hasil |
| --- | --- |
| Settings → Data & privasi | Kartu **Status penghapusan** tampil dengan body “Lihat status permintaan terakhir yang tersimpan di perangkat ini.” |
| Ketuk kartu | Layar status terbuka; label **Penghapusan dibatalkan** dan body “Permintaan penghapusan ditarik. Akun dan data tetap aktif…” tampil |
| Ketuk **Periksa Status** | Tetap `CANCELLED`, tanpa error; pembacaan ulang berhasil |
| Tombol/tombol kembali | Kembali ke Settings, bukan layar masuk |
| Kuitansi per perangkat | Hash nilai `deletion_receipt_last` dan kunci owner tidak berubah sebelum/sesudah; hanya satu kunci receipt owner |
| Database | Tetap 1 request `CANCELLED`, 0 `PENDING`, 0 `COMPLETED`; 1 audit `deletion.request.cancel`; tidak ada request baru |
| Sesi | Sesi baru atas nama owner yang sama; tidak ada prompt penghapusan |

Bukti privat: `evidence-2026-12-09-android/receipt-reentry/`
(`16-settings-status-card.png`, `17-final-status-cancelled-redacted.png`,
`17-final-status-cancelled.xml`, `19-final-status-refresh-redacted.png`). Area kuitansi diblok
hitam pada gambar dan diredaksi pada XML; notifikasi pihak ketiga yang sempat tertangkap di
screenshot kartu Settings juga sudah diblok hitam.

## 4. Rekonsiliasi setelah tiga email alami baru

Sign-in ulang memicu DELTA. Tiga email bank asli yang masuk secara alami setelah recovery
diimpor tanpa intervensi data:

| Waktu event WIB | Waktu impor WIB | Bank | Event | Delivery |
| --- | --- | --- | --- | --- |
| 9 Des 19.19.56 | 19.25.53 | Mandiri | `SENT` 19.25.57 | `SENT` 19.26.22 |
| 9 Des 19.37.00 | 19.40.53 | Jago | `SENT` 19.40.59 | `SENT` 19.41.22 |
| 9 Des 20.30.29 | 20.43.53 | Mandiri | `SENT` 20.43.55 | `SENT` 20.44.22 |

Dengan demikian ledger host pasca-4 Desember menjadi **26 transaksi**: 7 pada 4 Desember dan
**19 pada 5–9 Desember** (3/3/2/6/5). Angka Android 16 pada baseline 15.57 WIB bertambah tiga
transaksi alami yang masuk setelah pengambilan bukti itu; bukan duplikasi dan bukan perubahan
data manual. Setiap transaksi baru memiliki tepat satu event dan satu delivery `SENT`; device
kedua yang sudah dicabut menerima delivery `CANCELLED`.

## 5. Batas FCM

Rantai server untuk email 20.30.29 WIB terbukti: email → job DELTA → satu transaksi baru → satu
event `SENT` → satu delivery `SENT`. Di perangkat, log menunjukkan
`PamFirebaseMessagingService` dijalankan 20.44.23 dan `NotificationProvider` memperbarui usage
notifikasi 20.44.26. Namun APK final dipasang 20.46.56, sehingga notifikasi yang sudah dibuat
terhapus sebelum dapat di-screenshot atau di-tap.

Karena itu:

- **PASS:** email alami → DELTA → satu transaksi → satu event → satu delivery `SENT` → service
  FCM perangkat berjalan dan notifikasi tercatat dibuat.
- **BLOCKED:** tampilan visual notifikasi di shade dan tap notifikasi membuka Transaksi. Tidak
  ada klaim PASS tanpa tangkapan layar.

## 6. Verifikasi independen

QA delta independen (DeepSeek V4.1 Flash Free, reasoning max) memeriksa `89bba97` dan APK
`17a6ceb3…` pada 9 Desember 2026 malam: **PASS** untuk diff, 857 tes/0, 10 tes re-entry, lint,
`assembleDebug`, identitas APK perangkat, bukti visual Settings/CANCELLED pasca-install, dan data
live (1 `CANCELLED`, 0 `PENDING`, 1 audit, 26 transaksi, 13/13 `SENT`, 9 `CANCELLED`, 26/26 tepat
satu event). QA tidak mengklaim byte-identity build vs terpasang. Temuan XML yang belum ada dan
screenshot yang belum diredaksi sudah ditutup; banner dan copy dicatat sebagai residual.

## 7. Residual

- Banner “Permintaan diterima” masih tampil di atas layar **Penghapusan dibatalkan**; secara
  informasi tidak salah, tetapi dapat disalahartikan sebagai status aktif. Perlu diselaraskan pada
  rilis berikutnya.
- Tombol bawah layar status masih berlabel “Kembali ke layar masuk” meskipun dari Settings
  kembali ke Settings. Perilaku benar; copy perlu diselaraskan pada rilis berikutnya.
- Jalur signed-out murni (tanpa route receipt/owner) tetap memakai `readLast()` dan belum punya
  pintu masuk UI dari layar masuk; akses ulang yang diuji adalah Settings saat sesi aktif dan
  alur 202 langsung.
- APK build lokal tidak selalu byte-identik dengan APK terpasang; provenance dibuktikan lewat
  commit, string baru, dan hash perangkat, bukan kesetaraan byte build.

## 8. Model dan lingkungan

Lane Android dijalankan dengan DeepSeek V4.1 Flash Free, reasoning max, tanpa pergantian model.
Tes: 857 tes/0 gagal, lint 0 error/307 warning/1 hint, `assembleDebug` sukses. Verifikasi
perangkat dilakukan pada Xiaomi fisik melalui wireless debugging, bukan emulator.
