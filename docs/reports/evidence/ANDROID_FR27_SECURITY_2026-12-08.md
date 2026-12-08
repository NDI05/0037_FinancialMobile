# FR-27, status kategori, dan pemulihan worktree Android — 8 Desember 2026

**Tanggal:** 8 Desember 2026 WIB · **Branch:** `feat/sprint-5-android` · **Commit diverifikasi:**
`697428b` · **Worktree kanonis:** `fm-sprint5-se/pam-app` · **Worktree build bersih:**
`fm-sprint5-android-clean` (detached `697428b`) · **APK terpasang:**
`02c699b…39067c` (tidak diganti) · **Perangkat:** Xiaomi `21061119AG`, serial USB `105397ba0507`

Dokumen ini mencatat pemulihan worktree, verifikasi identitas APK, matriks FR-27 pada perangkat,
dan bukti tombol “Periksa status kategori”. Tidak ada email akun, token, nominal transaksi, atau
isi pesan di dokumen ini; tangkapan layar mentah diredaksi dan dump mentah dihapus.

## 1. Pemulihan worktree

| Item | Hasil |
|---|---|
| Arsip privat penuh | `~/.local/share/finance-mobile/private-backup/2026-12-08-android-orphan/pam-app-worktree-697428b-orphan.tar.gz` |
| SHA-256 arsip | `e643575562fd47587e81311e2301941e3cdb631eeb8f776bd546b5693f504797` |
| Worktree pembanding | `/private/var/folders/8l/n4m_jl991dx892sxytfby8fh0000gn/T/opencode/fm-sprint5-android-clean` (`git worktree add --detach … 697428b --force`) |
| Metadata worktree | `pam-app/.git/worktrees/pam-app` (HEAD `ref: refs/heads/feat/sprint-5-android`) |

**Diff sumber.** Orphan berisi 99 berkas reguler: 98 berkas tracked byte-identik dengan `697428b`
dan 1 berkas unik `local.properties`; ditambah 1 symlink tracked `.claude/skills/excalidraw-diagram`
yang juga identik. Tidak ada berkas tracked yang berubah. Sebanyak 1.132 path tracked tidak ada di
working tree orphan dan 1 path dokumentasi sedang dimodifikasi (checkout parsial, bukan divergensi);
seluruhnya dapat dipulihkan dari commit.
`rsync -ainc --delete` (tanpa `build/`, `.gradle*`, `.kotlin/`, `.robolectric-deps/`) tidak menemukan
perbedaan isi selain `local.properties`.

| Berkas unik | SHA-256 | Catatan |
|---|---|---|
| `local.properties` | `aac2bd36a3f4cfd07f1c8058d0964e239d6e37f7ebdf3b3de0fe57fbe0add8ea` | `sdk.dir`, URL backend, client id SSO, dan konfigurasi Firebase; disalin ke `unique-files/local.properties` (mode 600) di direktori arsip privat beserta `UNIQUE_FILES_MANIFEST.md`. |

Tidak ada skrip atau bukti uji unik di orphan; berkas `docs/reports/evidence/*` yang tersisa identik
dengan commit.

**Perbaikan registrasi.** Berkas `.git` orphan hilang. Berkas itu dibuat ulang berisi
`gitdir: …/pam-app/.git/worktrees/pam-app`; validasi: `git rev-parse HEAD` = `697428b`, branch
`feat/sprint-5-android`, dan `git status` menunjukkan 1.132 tracked deletion serta 1 modifikasi
dokumentasi dari checkout parsial (0 perubahan isi source). Tidak ada prune global, penghapusan, atau
reset. Worktree tidak di-restore saat pemeriksaan agar keadaan bukti QA tetap apa adanya; build dan
uji dijalankan di worktree bersih.

**Pembaruan 8 Des 2026.** Setelah pemeriksaan di atas, worktree kanonis di-restore penuh dengan
`git restore --worktree -- .` pada basis docs `3d8a9e6`. Status kini bersih dan seluruh 1.234 berkas
tracked tersedia; isi source tidak berubah karena restore hanya mengambil HEAD. Peringatan
`git add -A` di bawah tidak lagi berlaku.

**Status: PASS.**

## 2. Identitas APK terpasang

| Pemeriksaan | Hasil |
|---|---|
| Paket | `com.pam.recap.debug` |
| `pm path` | `/data/app/~~2wa_g9Dk-osAKYkYJBmxdg==/com.pam.recap.debug-BkDi7HZPnDPQAewxxfGneQ==/base.apk` |
| SHA-256 `base.apk` | `02c699bddc264be352012f433490e2fdd77c1e85185fd0eec10314223c39067c` |
| versionName / code | `1.0.0-debug` / `1` (minSdk 26, targetSdk 36) |
| Waktu pasang terakhir | 2026-12-06 17:00:34 |

SHA-256 sama dengan baseline yang disepakati. APK tidak diganti dan data aplikasi tidak dihapus.
Bukti: `fm-qa-xiaomi/fr27-2026-12-08/apk-identity.txt`.

**Status: PASS.**

## 3. FR-27 — filter tanggal sebelum pagination

**Jalur sumber.** `TransactionsViewModel.loadServerPage` mengirim `input.day` ke
`ServerFinanceRepository.searchMonth`; `ServerPageKey` menyimpan `day` sehingga cursor page
berikutnya terikat pada query hari yang sama. `renderServer` tidak menyaring ulang baris di klien
(komentar kode menyatakan server sudah menerapkan `day` sebelum paging). Hanya mode legacy tanpa
backend (`loadLocalSnapshot`) yang menyaring snapshot bulanan di memori.
`ServerFinanceRepositoryImpl.searchMonth` meneruskan `dayId = day?.toString()`, dan
`PamApiClient.searchTransactions` menambahkan query `day=YYYY-MM-DD` ke `GET /v1/transactions`
sebelum `limit`/`cursor`.

| Bukti | Hasil |
|---|---|
| `TransactionsDayFilterTest` (8 tes) | 8/8 lulus; termasuk “a day is sent to the server and a day spread across pages stays complete without duplicates” dan “changing the day drops the previous cursor and starts from page one”. |
| `40_unfiltered` | Tab Transaksi, chip `Tanggal`, `Semua bank`, baris Desember 2026. |
| `41_day_filtered` | Setelah memilih 2 Des 2026: chip `Ubah tanggal`, 5 baris, satu header `Rabu, 2 Des`; tidak ada baris tanggal lain. |
| `42_day_chip_visible` | Chip removable `2 Des` dengan aksi `Hapus` terlihat di strip filter. |
| `43_day_removed` | Setelah aksi hapus: 5 baris kembali di bawah `Jumat, 4 Des` (bulan tanpa filter hari). |
| `44_unfiltered_restored` | Chip `Tanggal` dan `Semua bank` kembali; filter hari hilang. |

**Status: PASS.**

## 4. FR-27 — daftar, detail, dan pagination

| Pemeriksaan | Bukti | Hasil |
|---|---|---|
| Daftar transaksi | `40_unfiltered.sanitized.xml` | PASS |
| Detail transaksi | `45_detail.sanitized.xml`: judul `Detail transaksi`, baris tanggal `4 Des 2026 19:03`, label Tanggal/Kategori/Catatan/Deskripsi/Merchant, aksi `UBAH DETAIL` | PASS |
| Pagination halaman berikutnya | `50_nov_bottom.sanitized.xml`: November 2026 di dasar daftar, footer `Muat lebih banyak`; `51_nov_page2.sanitized.xml`: setelah tap, baris lebih lama `Selasa, 10 Nov` muncul dan footer hilang | PASS |

Tidak ada error jaringan permanen. Satu percobaan filter hari sempat menampilkan “Tidak dapat
terhubung”; tombol “Coba lagi” langsung memuat hasil yang benar, dan percobaan berikutnya lulus.
Tidak ada perubahan kode untuk ini.

**Observasi non-gate:** membuka detail lalu kembali ke tab Transaksi mengembalikan tab ke daftar
tanpa filter hari. Perilaku ini tidak termasuk tiga kriteria FR-27 yang diminta dan tidak diubah
agar lingkup tetap minimal.

## 5. “Periksa status kategori” — status server, bukan sinkron Gmail

**Jalur panggilan.** Tombol `update_status_category_retry` →
`UpdateStatusTopBarAction` (`viewModel::retryCategories`) → `UpdateStatusViewModel.retryCategories`
→ `AutoCategoryUseCase.runIfConnected` → `enqueueCategories` (`POST /v1/category-jobs/enqueue`)
lalu `drainCategories` (`POST /v1/category-jobs/drain`). Tombol ini tidak memanggil
`SyncSessionCoordinator` maupun `GmailLinkRepository`; sinkron Gmail hanya ada di `syncServerNow`
→ `POST /v1/gmail/sync`.

**Status yang ditampilkan adalah hasil server.** `AutoCategoryUseCase.execute` memetakan
`CategoryDrainResult(state, drained, pending, nextDueAt, failed)` menjadi `CategoryQueueSnapshot`
(phase, pending, nextDueAt, lastDrained, errorCode), lalu sheet merender `categoryPending`,
`categoryNextDueAt`, dan `categoryLastDrained` dari snapshot itu.

| Bukti | Hasil |
|---|---|
| `UpdateStatusServerSyncTest` (20 tes) | 20/20 lulus |
| Kasus “checking category status queues the drain without any gmail sync” | `drains = 1`, `gmail.requestCalls = 0`, `gmail.statusCalls = 0`, phase `WAITING`, `nextDueAt` sama dengan nilai server |

**Status: PASS.** Cooldown, budget, dan batas biaya tidak diubah.

## 6. Uji dan lint

Dijalankan di worktree bersih `fm-sprint5-android-clean` pada `697428b`; `local.properties` dan
cache `.robolectric-deps` disalin dari lingkungan lokal, bukan dari perubahan sumber.

| Perintah | Hasil |
|---|---|
| `./gradlew :app:testDebugUnitTest` | **838/838 lulus**, 0 skipped, 0 failure, 0 error (116 kelas) |
| `./gradlew :app:lintDebug` | **0 error**, 307 warning, 1 hint (warning baseline) |
| `TransactionsDayFilterTest` / `UpdateStatusServerSyncTest` | 8/8 dan 20/20 lulus |

Log: `fm-.../opencode/full-unit2.log`, `fm-.../opencode/lint.log`.

## 7. Keputusan rilis

Tidak ada defect sumber yang memerlukan perubahan kode, jadi tidak ada commit source. Dokumen bukti
ini di-commit terpisah ke branch yang sama; source `feat/sprint-5-android` tetap di `697428b`.
Tidak ada merge ke `main`.
Device dikembalikan ke tab Transaksi; data aplikasi tidak dihapus.

## Lampiran bukti (privat, di luar workspace)

`/private/var/folders/8l/n4m_jl991dx892sxytfby8fh0000gn/T/opencode/fm-qa-xiaomi/fr27-2026-12-08/`

- `apk-identity.txt`
- `40_unfiltered.sanitized.xml`
- `41_day_filtered.sanitized.xml`, `41_day_filtered.redacted.png`
- `42_day_chip_visible.sanitized.xml`
- `43_day_removed.sanitized.xml`, `43_day_removed.redacted.png`
- `44_unfiltered_restored.sanitized.xml`
- `45_detail.sanitized.xml`
- `50_nov_bottom.sanitized.xml`
- `51_nov_page2.sanitized.xml`, `51_nov_page2.redacted.png`

Dump XML telah diredaksi: nominal, deskripsi transaksi, dan data pribadi diganti
`<redacted>`; tangkapan layar menutup area baris transaksi.
