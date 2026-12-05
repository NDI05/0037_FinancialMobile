# Diagnosis Drain Kategori — 5 Desember 2026

**Status:** akar masalah sisi klien sudah diperbaiki dan diuji; reproduksi runtime dengan flag server dimatikan **NOT RUN**; status flag produksi tidak dapat dipastikan tanpa token.

**Basis**

- Android `work/sprint5-fr27` (basis `59bc153` + perubahan lane ini).
- Backend `main` @ `4d025dc`: `internal/httpapi/handlers_category_queue.go`, `category_worker.go`, `openapi.json`.
- Log perangkat Xiaomi `21061119AG` (terredaksi; hanya kode/state/count).
- SRS v0.8 §3.8 dan FR-24/FR-25 untuk semantik kategori.

## 1. Gejala

Status sheet menampilkan **“Pembaruan terakhir gagal. Coba lagi nanti.”** untuk kategori meskipun:

- `pending=0` pada drain terakhir,
- CRUD kategori manual berhasil,
- tidak ada kegagalan Gmail yang dilaporkan.

Pesan generik itu berasal dari `update_status_reason_unknown`; ia tidak memberi tahu apakah masalahnya izin, konfigurasi server, jaringan, atau anggaran.

## 2. Arsitektur yang relevan

Klien tidak memanggil provider AI. Alurnya dua langkah:

1. `POST /v1/category-jobs/enqueue` — provider-free; server memeriksa ulang eligibility, consent, dan flag classifier. Respons berisi `queued`, `cached`, `pending`.
2. `POST /v1/category-jobs/drain` — satu window terbatas; server memutuskan `empty`, `drained`, `not_due`, atau `budget_exhausted`, lalu mengembalikan `pending` dan `nextDueAt`.

Batas server (`handlers_category_queue.go`):

- interval window 2 jam (`:15-17`),
- maksimal 5 merchant per batch (`:19-22`),
- maksimal 4 provider call dan 4 iterasi batch per window (`:24-32`),
- fan-out cache provider-free hingga 50 baris (`:34-36`).

Status yang dikembalikan:

| State server | Arti | Phase klien |
|---|---|---|
| `empty` | Antrean kosong; window berikutnya belum dibuka | `IDLE` |
| `drained` | Ada baris diproses; sisa `pending` menjadi backlog | `WAITING` bila `pending>0`, selain itu `IDLE` |
| `not_due` | Window berikutnya belum jatuh tempo | `WAITING` + `nextDueAt` |
| `budget_exhausted` | Anggaran provider habis; antrean dipertahankan | `PAUSED` + `errorCode=budget_exhausted` |

## 3. Akar masalah

### 3.1 Rule validasi hilang saat gagal

`BackendErrors.kt:55-60` memetakan `503 category_unavailable` menjadi `AppError.Validation(CATEGORY_DISABLED)`. Di sisi use case lama, `fail()` menyimpan `error.kind.name.lowercase()`, sehingga `Validation(category_unavailable)` menjadi string **`validation`**, bukan `category_unavailable`.

Akibatnya:

- sheet tidak bisa membedakan “classifier dimatikan di server” dari validasi lain;
- semua kode yang tidak dikenal jatuh ke copy generik;
- retry tidak punya konteks apakah akan berguna.

Perbaikan: `AutoCategoryUseCases.kt:303-318` sekarang mempertahankan `error.rule` untuk `AppError.Validation`, dan hanya memakai `kind` untuk error lain.

### 3.2 Copy kategori memakai copy transaksi

`UpdateStatusUi.kt:119-125` menambahkan `AttentionItem` dengan scope `CATEGORIES`. Namun pemetaan copy lama hanya menerima `code`, tanpa scope. `permission_required` pada kategori karena itu bisa tampil sebagai **“Akses email dicabut”**, padahal yang bermasalah adalah consent kategorisasi, bukan grant Gmail.

Perbaikan:

- `UpdateStatusSheet.kt:557-587` — `reasonRes(code, scope)` dengan cabang `TRANSACTIONS` dan `CATEGORIES`.
- `category_unavailable` → “Kategorisasi AI belum diaktifkan di server. Transaksi tetap bisa dikategorikan manual.”
- `permission_required`/`consent_required` pada kategori → copy consent kategorisasi yang menyatakan akses Gmail tidak berubah.
- Kode kategori tak dikenal → “Kategorisasi otomatis gagal. Transaksi tetap tersimpan; coba lagi nanti.”, bukan copy generik lintas domain.

### 3.3 Tidak ada retry khusus kategori

“Sinkronkan sekarang” hanya meminta server mengambil email; ia tidak menyentuh antrean kategori. Retry kategori sekarang terpisah:

- `UpdateStatusViewModel.kt:125-132` — `retryCategories()` memanggil `AutoCategoryUseCase.runIfConnected(ownerId)` dan menolak berjalan saat phase `RUNNING`.
- `UpdateStatusSheet.kt:157-170` — tombol “Coba kategorisasi lagi” hanya muncul saat ada attention scope `CATEGORIES`; tombol menampilkan loading dan disabled selama drain berjalan.
- `UpdateStatusTopBarAction.kt` — wiring ke sheet.

### 3.4 Mengapa `pending=0` masih bisa menampilkan kegagalan

`execute()` memulai run dengan `errorCode=null` (`AutoCategoryUseCases.kt:271`) dan hanya menulis snapshot baru setelah drain berhasil (`:281-298`). Bila window terakhir gagal, snapshot `NEEDS_ATTENTION` dengan kode lama bertahan sampai ada run berikutnya. `pending=0` adalah fakta antrean, bukan fakta bahwa window terakhir berhasil. Karena itu pesan lama bisa hidup berdampingan dengan antrean kosong.

Yang tidak boleh disimpulkan: `pending=0` bukan bukti classifier sehat, dan kegagalan lama bukan bukti kegagalan yang sedang berlangsung.

## 4. Bukti terredaksi

### Log perangkat

```
12-05 10:57:25.857  I pam-auto-category: running pending=0 drained=0
12-05 11:22:01.946  I pam-auto-category: scheduled hours=2
```

Tidak ada nominal, email, merchant, atau token pada baris di atas. Log menunjukkan drain terakhir berhasil dan worker menjadwalkan window berikutnya; ia tidak memuat baris error kategori. Baris error dari window yang lebih lama sudah tidak ada di buffer.

### Probe produksi

```
POST https://pam-70-153-86-163.sslip.io/v1/category-jobs/drain   -> 401 unauthorized
POST https://pam-70-153-86-163.sslip.io/v1/category-jobs/enqueue -> 401 unauthorized
```

Auth middleware berjalan sebelum gate fitur, jadi probe tanpa token **tidak membuktikan** flag classifier hidup atau mati. Yang dapat dibuktikan dari kode: bila `CategoryLLM.Enabled=false` atau classifier nil, drain menjawab `503 category_unavailable` (`handlers_category_queue.go:270-273`) dan enqueue menjawab 503 sebelum consent (`:49-52`). Bila consent belum GRANTED, keduanya menjawab `403 consent_required` (`:275-277`).

### Kode

- `handlers_category_queue.go:152-173` — `empty` dan `not_due` tidak memanggil provider.
- `handlers_category_queue.go:215-218` — `budget_exhausted` mempertahankan antrean.
- `handlers_category_queue.go:241-254` — state dan `nextDueAt` disimpan; sisa window didefer ke window berikutnya.
- `BackendErrors.kt:59-60` — 503 `category_unavailable` menjadi `Validation(CATEGORY_DISABLED)`.
- `AutoCategoryUseCases.kt:283-295` — pemetaan state ke phase klien.

## 5. Verifikasi

| Pemeriksaan | Status | Bukti |
|---|---|---|
| Rule validasi dipertahankan | PASS | `AutoCategoryUseCaseTest` — 14 tes, 0 gagal, termasuk `category_unavailable` |
| Copy kategori tidak memakai copy Gmail | PASS | `UpdateStatusReasonCopyTest` — 5 tes, 0 gagal |
| Retry kategori terpisah dan hanya muncul saat attention kategori | PASS | `UpdateStatusLabelsTest` (tes baru) |
| Sheet tidak menampilkan dua tombol retry | PASS | satu tombol di blok attention; build lane lulus |
| Build lane | PASS | `:app:assembleDebug` |
| Reproduksi 503 dengan flag server dimatikan | NOT RUN | butuh akses token/konfigurasi staging |
| Tap retry pada perangkat Xiaomi | NOT RUN | menunggu APK integrasi final |

## 6. Keputusan pemilik/PM yang tersisa

1. **Retry vs window 2 jam.** `retryCategories()` memakai drain normal (`ignoreDue=false`). Bila window belum jatuh tempo, respons adalah `not_due` dan UI hanya menampilkan “menunggu”. Putuskan apakah tombol retry boleh memaksa satu window (`ignoreDue`) dengan rate limit, atau label tombol diubah menjadi “Periksa status” agar tidak menjanjikan drain segera.
2. **Classifier dimatikan.** Saat `category_unavailable`, retry tidak akan berhasil sampai konfigurasi server berubah. Putuskan apakah tombol retry disembunyikan untuk kode ini, atau tetap ditampilkan dengan copy yang menyatakan perlu aktivasi server.
3. **Status server read-only.** Pertimbangkan endpoint ringkas `GET /v1/category-jobs/status` (enabled, consent, pending, nextDue) agar sheet tidak menyimpulkan kesehatan classifier dari error drain terakhir.
4. **Definisi “gagal” yang terlihat.** Putuskan apakah kegagalan drain yang sudah lewat boleh tetap menjadi attention utama saat `pending=0`, atau harus turun menjadi catatan riwayat.

## 7. Rekomendasi lanjutan

- Jangan mengubah kontrak hanya untuk diagnosis ini; perbaikan copy dan retry sudah cukup untuk Sprint 5.
- Bila endpoint status ditambahkan, sertakan `enabled`, `consentDecision`, `pending`, `nextDueAt`, dan `lastState` tanpa data merchant.
- Uji regresi berikutnya harus menyalakan/mematikan `CATEGORY_LLM_ENABLED` di staging dan memastikan sheet berpindah antara copy “belum diaktifkan”, “menunggu”, dan “berhasil” tanpa pernah menampilkan copy Gmail.
