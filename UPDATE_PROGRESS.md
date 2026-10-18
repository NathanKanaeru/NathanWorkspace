# UPDATE_PROGRESS — Nathan Workspace v3.0 (Material 3 Expressive Redesign)

> File ini di-update terus selama eksekusi. Status: `TODO` / `WIP` / `DONE` / `BLOCKED`.

**Mulai:** 18 Okt 2026 · **Selesai:** 18 Okt 2026
**Target:** Redesign total Material 3 (Expressive) — hapus shortcut bar Web, tab Repo default
`NathanKanaeru/djava-test` + kustomisasi repo, sound + haptic, animasi/shape/ikon/tombol
diperbarui, build hijau. **Status: SELESAI.**

## Hasil akhir

| Item | Hasil |
|---|---|
| Build | `./gradlew clean assembleDebug` → **BUILD SUCCESSFUL** |
| APK | `app/build/outputs/apk/debug/app-debug.apk` · **65,3 MB** (debug, tanpa R8) |
| Versi | **3.0** (versionCode 12) |
| Perubahan | 25 file dimodifikasi + 4 direktori baru (`core/`, `data/`, `ui/components/`, `res/raw/`) |
| Error kompilasi | 0 (`^e:` kosong) |

## Keputusan terkunci

| Keputusan | Pilihan |
|---|---|
| Material 3 | `1.5.0-beta01` (Expressive) dipin di luar BOM |
| Compose BOM | `2026.09.00` (ui/foundation/animation 1.12.x) |
| Dep baru | `graphics-shapes 1.1.0` (+ `material3-window-size-class` tersedia di katalog) |
| Suara | 8 SFX WAV di `res/raw` + SoundPool + Haptics, toggle di Profil |
| Repo | Default `NathanKanaeru/djava-test` + manual + daftar repo dari token + riwayat |
| Font | Inter variable TTF di `res/font` + `licenses/Inter-OFL.txt` |
| Navigasi | `ShortNavigationBar` (< 600dp) + `NavigationRail` (≥ 600dp) |
| Versi | 3.0 / versionCode 12 |

## Status fase — semua DONE

| Fase | Isi | Status |
|---|---|---|
| 0 | Toolchain spike (AGP 9.3.1 + BOM 2026.09 + M3 1.5.0-beta01) | DONE |
| 1 | Token layer: `Color/Type/Shape/Motion/Tokens/Theme` + `AppSettings`, `SoundEffects`, `Haptics`, `Feedback` | DONE |
| 2 | Perpustakaan komponen (`ui/components/*`, 15 file) | DONE |
| 3 | Infrastruktur: init tema/sound, izin `VIBRATE`, `AppIntents`, `Format`, `Avatar` | DONE |
| 4 | `MainScreen` adaptif + `MainActivity` / `LoginActivity` + `file_paths.xml` | DONE |
| 5 | Redesign 5 layar (`Login`, `Workflow`, `Repo`, `Web`, `Profile`) | DONE |
| 6 | Data & API: `GitHubApi` berparameter, `RepoPreferences`, kedua ViewModel + perbaikan bug | DONE |
| 7 | Dokumentasi (`AGENTS.md`, `CLAUDE.md`, `DESIGN.md`, `DEPENDENCY_UPDATE.md`) + versi 3.0 | DONE |
| 8 | Build `clean assembleDebug` + QA statis (safe area, reduced motion, font scale) | DONE |

## Yang berubah

### Fondasi
- `ui/theme/`: palet gelap/terang 49 role (palet DESIGN.md dipertahankan, primary `#a6c8ff`),
  skala tipe Inter, skala bentuk (card 16, hero 28, sheet 28, button/pill), motion token
  (`AppMotion`, `LocalReducedMotion`, `motionSpatial/motionEffects/motionValue`) — semua
  animasi otomatis jadi instan saat reduced motion aktif.
- `ui/components/`: `AppButton/AppIconButton/AppFab`, `AppCard/AppHeroCard/AppSectionCard`,
  `MorphShape/MorphIcon` (polygon MaterialShapes yang bermorfosis), `StatusChip/AppChip/ChipRow/PulsingDot`,
  `AppTextField/AppSecureField`, `AppLoadingIndicator/AppWavyProgress/Skeleton*`,
  `ExpressiveEmptyState`, `AppListRow/AppSwitchRow/AppKeyValueRow/AppDivider`,
  `AppBottomSheet/AppConfirmSheet/AppTextDialog`, `AppSnackbarHost`, `AppScreenScaffold/AppTopBar`,
  `AnimatedCount/StatTile/LivePill`.
- `core/`: `SoundEffects` (SoundPool), `Haptics`, `Feedback` (satu pintu umpan balik),
  `Format` (tanggal & ukuran bahasa Indonesia), `AppIntents` (buka tautan, salin, pasang APK,
  bagikan), `Avatar` (avatar GitHub + cache `cacheDir`).
- `data/`: `AppSettings` (tema/suara/getaran/layar), `RepoPreferences` (repo aktif + riwayat).

### API & ViewModel
- `api/GitHubApi.kt`: endpoint workflow berparameter (`owner`, `repo`, `workflow`) dengan
  bawaan lama; endpoint baru `getRepo`, `listUserRepos`; `getReleases(token, owner, repo)`;
  parser tahan-null + pesan error Indonesia per kode HTTP.
- `viewmodel/RepoViewModel.kt`: repo aktif + validasi, daftar repo dari token, unduhan
  (progres, kecepatan, batalkan, alasan gagal, event selesai), statistik penyimpanan.
- `viewmodel/WorkflowViewModel.kt`: pesan Indonesia, `isTriggering`, `TriggerEvent`,
  `RunCompletionEvent` (run aktif → selesai) untuk suara + snackbar "Lihat".

### Layar
- `MainScreen`: nav adaptif, `AnimatedContent` sesuai arah tab, satu `SnackbarHostState`
  bersama, WebView tetap hidup antar tab, polling mengikuti siklus hidup, layar tetap menyala.
- `LoginScreen`: hero polygon, kartu masuk beranimasi, chip izin token, tautan buat token.
- `WorkflowScreen`: kartu hero run aktif (progress bergelombang), sheet kode CRD,
  sheet log (auto-segarkan tiap 6 detik saat run berjalan), sheet kelola run + konfirmasi.
- `RepoScreen`: kartu repo aktif, daftar rilis dengan progres unduhan per aset, tombol
  Pasang/Bagikan, dan **sheet pemilih repo** (manual `owner/repo` atau URL, daftar repo dari
  token + pencarian, riwayat, kembali ke bawaan).
- `WebViewScreen`: **shortcut bar dihapus**; toolbar minimal (kembali, maju, muat ulang/stop,
  beranda, keyboard, buka di browser) + label host/URL + progres halaman; whitelist host CRD
  dan alur masuk Google, tautan luar ditawarkan "Buka di Browser".
- `ProfileScreen`: avatar GitHub asli (fallback ikon), statistik, ringkasan aktivitas,
  pemilih tema dengan indikator meluncur, sakelar suara & getaran + uji umpan balik,
  layar selalu menyala, penyimpanan (hapus unduhan), repo aktif, lisensi, keluar.

### Perbaikan bug
- **FileProvider**: `file_paths.xml` kini memuat `<external-files-path path="Download/" />`
  sehingga APK dari DownloadManager bisa dipasang (sebelumnya hanya `cache-path`).
- **Pembatalan unduhan**: `cancelDownload` menghapus entri DownloadManager, progres, dan
  file parsial — tidak ada lagi progres "nyangkut".
- **State unduhan**: entri yang hilang dari DownloadManager dibersihkan tiap polling;
  kegagalan menampilkan alasan bahasa Indonesia.
- **Safe area tab Web**: konten WebView (tanpa Scaffold) kini diinset `statusBarsPadding()`
  + latar `surfaceContainerLowest` sehingga toolbar tidak tertutup status bar.

## QA

Otomatis (dijalankan):
- `./gradlew clean assembleDebug` hijau, tanpa error kompilasi.
- Cek statis: semua layar memakai token tema/komponen; tidak ada `Button`/`Card` mentah;
  tidak ada warna hex baru di luar DESIGN.md.

Manual (perlu perangkat — langkah yang disarankan):
1. **Reduced motion**: Pengaturan → Aksesibilitas → hapus animasi; transisi tab dan morph
   harus langsung (instan), tanpa animasi panjang.
2. **Font scale** 1.3×–1.5×: label nav bar, chip status, dan kartu hero tidak terpotong.
3. **Layar sempit** (≤600dp) vs tablet (≥600dp): nav bawah berubah jadi rail.
4. **Mode terang**: Profil → Tampilan → Terang; kontras status chip tetap terbaca.
5. **Alur unduhan**: Repo → unduh APK → Pasang (perlu izin pemasangan) → batalkan unduhan
   di tengah jalan (progres harus hilang bersih).
6. **Repo kustom**: Repo → Ganti repo → ketik manual `owner/repo`, pilih dari daftar token,
   lalu "Kembalikan bawaan".
7. **Web CRD**: masuk ke CRD, pindah tab, kembali — sesi harus tetap di halaman yang sama.

## Catatan / batasan

- `proguard-rules.pro` masih belum ada dan `isMinifyEnabled = false` (build hanya debug).
- `material3 1.5.0-beta01` belum masuk BOM stabil — periksa ulang saat BOM berikutnya
  sudah membawa 1.5.x stabil (`DEPENDENCY_UPDATE.md` bagian 0).
- APK debug ~65 MB karena `material-icons-extended` + tanpa R8 (sama seperti sebelumnya).
- Sudah di-commit dan di-push: `f622977` di `origin/master`
  ("Redesign UI with Material 3 Expressive, drop the CRD shortcut bar, and make the repo
  target configurable") — 60 file, +7381/−2272.
