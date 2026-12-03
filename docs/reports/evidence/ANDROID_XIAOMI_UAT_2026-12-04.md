# UAT fisik Xiaomi — Finance Mobile v0.3 — 4 Desember 2026

**Tanggal:** 4 Desember 2026 WIB
**Repo Android:** `main` pada `1154741217efba6499e3f74682e036d43ade49d0`
**Perangkat:** Xiaomi `21061119AG`, Android 13/API 33, USB fisik
**APK uji:** package `com.pam.recap.xiaomi.debug` (terpisah dari `com.pam.recap.debug` milik
pemilik), SHA-256 `7a6329be40e7e9f572496976b8a64c2f3e53274d5b0c82b15bc08e28bbe1c470`
**Backend uji:** binary kandidat pada `127.0.0.1:18121` melalui `adb reverse`;
`GMAIL_ENABLED=false`, `FCM_ENABLED=false`, `LLM_PROVIDER=fake`
**Sifat verifikasi:** dijalankan inline oleh lane SE, bukan auditor independen.

Dokumen ini hanya memuat agregat. Tidak ada email mentah, alamat email, message ID, nominal
individu, nama merchant, nomor rekening, token, kredensial, atau PII.

## 1. Hasil

| Skenario | Hasil | Bukti ringkas |
| --- | --- | --- |
| Registrasi akun UAT | PASS | Akun baru dibuat dan login berhasil. |
| Consent tanpa Gmail | PASS | Alur lanjut tanpa menghubungkan kotak masuk. |
| Tambah Bank Jago | PASS | Bank aktif dan muncul di Ringkasan/Transaksi. |
| Dua transaksi manual sintetis | PASS | Ringkasan menampilkan total agregat; detail terbuka. |
| Analisis AI fake | PASS | Hasil analisis tampil tanpa provider nyata. |
| Izin notifikasi | PASS | Permintaan izin muncul dan dapat diterima. |
| Edit transaksi | PASS setelah fix | PATCH 200; revisi naik; deskripsi baru tersimpan. |
| Hapus transaksi | PASS setelah fix | DELETE 204; baris hilang; revisi naik; `deleted_at` terisi. |
| Pencarian positif/negatif | PASS | “Uji” menemukan baris; “TidakAda” menampilkan empty-state. |
| Filter Pengeluaran/Pemasukan | PASS | Filter menyaring daftar sesuai arah. |
| Empty-state | PASS | Copy “Tidak ada transaksi yang cocok”. |
| Pergantian akun | PASS | Akun kedua hanya melihat transaksinya; akun pertama kembali melihat 2 baris. |
| Sesi berakhir | PASS setelah fix | Refresh 401 → sesi lokal dibersihkan → welcome/SignIn; data pemilik lama tidak tampil. |
| FR-106 background | PASS | `am start -a com.pam.recap.action.OPEN_TRANSACTIONS` membuka Transaksi. |
| FR-106 cold start | PASS | Action yang sama membuka Transaksi setelah proses ditutup. |

## 2. Defect yang ditemukan dan diperbaiki

1. **Edit transaksi manual gagal `500`.** Aplikasi selalu mengirim `merchantLabel` (kosong) saat
   menyimpan deskripsi; backend memperlakukannya sebagai *merchant repair* dan menolak transaksi
   `MANUAL`. Perbaikan: backend memperlakukan `merchantLabel` transaksi manual sebagai metadata
   biasa; Android hanya mengirim label + fingerprint bila merchant benar-benar berubah. Tes
   regresi backend (`TestManualTransactionMerchantIsEditableMetadata`) dan Android
   (`description-only edit omits the unchanged merchant label`) ditambahkan.
2. **Sesi backend berakhir menyisakan shell lama.** Refresh 401 membersihkan token tetapi tidak
   mengakhiri sesi lokal, sehingga layar tetap terbuka dengan error. Perbaikan: `expire()`
   membersihkan token dan mengakhiri sesi lokal; gate kembali ke SignIn. Diuji dengan mencabut
   seluruh sesi di database uji lalu membuka ulang aplikasi.
3. **Copy empty-state menyebut email.** Diubah menjadi “Tidak ada transaksi yang cocok”.

## 3. Batas

- Backend uji berjalan lokal dengan `GMAIL_ENABLED=false`, `FCM_ENABLED=false`, dan provider LLM
  fake. Hasil ini tidak membuktikan impor Gmail, DELTA, FCM, atau provider AI nyata.
- FR-106 diuji dengan `am start`, bukan dari notifikasi FCM host. Yang terbukti adalah routing
  action dan gerbang sesi.
- Data `com.pam.recap.debug` milik pemilik tidak dihapus; APK uji memakai package terpisah.
- Bukti mentah (screenshot/XML/log) berada di `/private/tmp/fm-xiaomi/`; build APK uji berada di
  `/private/tmp/fm-xiaomi-android/`, keduanya di luar Git.

## 4. Perintah reproduksi ringkas

```bash
# Backend lokal
APP_ENV=development DATABASE_URL="file:/private/tmp/fm-xiaomi/backend.db" PORT=18121 \
GMAIL_ENABLED=false FCM_ENABLED=false LLM_PROVIDER=fake /private/tmp/fm-candidate-final

# APK uji
cd /private/tmp/fm-xiaomi-android
./gradlew assembleDebug -PPAM_BACKEND_BASE_URL=http://127.0.0.1:18121

# Pasang dan hubungkan
adb install -r -d app/build/outputs/apk/debug/app-debug.apk
adb reverse tcp:18121 tcp:18121

# FR-106
adb shell am start -a com.pam.recap.action.OPEN_TRANSACTIONS \
  -n com.pam.recap.xiaomi.debug/com.pam.recap.MainActivity
```
