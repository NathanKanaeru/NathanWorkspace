# CLAUDE.md

Panduan kerja di repo ini. **Sumber kebenaran utama ada di [`AGENTS.md`](AGENTS.md)** —
file ini ringkasannya; kalau ada perbedaan, AGENTS.md yang menang.

## Build & run

```powershell
./gradlew assembleDebug        # target build satu-satunya (APK debug)
./gradlew compileDebugKotlin   # cek cepat (~10 dtk incremental)
./gradlew clean assembleDebug  # build penuh
```

APK: `app/build/outputs/apk/debug/app-debug.apk`. Toolchain: **AGP 9.3.1 (Kotlin
built-in) + Gradle 9.5.0 + Kotlin 2.4.10 + Compose BOM 2026.09.00 + Material 3
1.5.0-beta01**, compileSdk 37 / targetSdk 36 / minSdk 29 / JDK 17.

## Arsitektur singkat

Aplikasi Compose murni (tanpa XML layout, Fragment, Navigation Component, atau DI):

1. **`LoginActivity`** (launcher, splash) → `LoginScreen`: tempel Personal Access Token,
   validasi `GET /user`, simpan ke `SharedPreferences("app")`, lanjut ke `MainActivity`.
   Token yang sudah ada langsung diteruskan tanpa menampilkan form.
2. **`MainActivity`** → `MainScreen`: `AnimatedContent` berisi 4 tab dengan
   `ShortNavigationBar` (< 600dp) / `NavigationRail` (≥ 600dp):
   - **Workflow** — jalankan `student.yml` di `BagasZkyn/studentcolab` (input kode CRD),
     kartu hero run aktif, riwayat, log/kelola lewat bottom sheet.
   - **Repo** — rilis dari repo yang dipantau (bawaan `NathanKanaeru/djava-test`,
     bisa diganti manual / dari token / dari riwayat), unduh–pasang–bagikan APK.
   - **Web** — Chrome Remote Desktop di WebView (satu instance, state disimpan).
   - **Profil** — akun, statistik, tema, suara & getaran, penyimpanan, lisensi, keluar.

## Konvensi wajib

- **Bahasa Indonesia** untuk semua teks ke pengguna; pesan error dari `GitHubApi.httpMessage`.
- **Jaringan:** OkHttp + Gson `JsonParser` mentah, semua method `suspend` mengembalikan
  `Result<T>`. Jangan pernah `?.asString` — pakai `safeString()` dkk (anti `JsonNull`).
- **State:** `WorkflowViewModel` / `RepoViewModel` (activity-scoped) + `StateFlow`
  (`collectAsState`). Preferensi global memakai singleton ber-Compose-state:
  `AppSettings`, `RepoPreferences`.
- **UI:** selalu pakai komponen di `ui/components/` dan token di `ui/theme/`
  (warna, tipe, bentuk, motion). Jangan `Button`/`Card`/`Text` polos tanpa alasan.
- **Umpan balik:** panggil `Feedback.tap()/nav()/toggle(nowOn)/confirm()/error()/downloadCompleted()/install()`.
- **Animasi:** pakai `motionSpatial()` / `motionEffects()` / `motionValue()` yang otomatis
  instan saat reduced motion aktif; jangan menulis durasi mentah di layar.
- **Snackbar:** `showAppSnackbar` itu `suspend` — panggil dari `LaunchedEffect` atau
  `rememberCoroutineScope().launch { }`.
- **FileProvider** untuk memasang APK: unduhan ada di
  `getExternalFilesDir(DIRECTORY_DOWNLOADS)` dan `res/xml/file_paths.xml` harus punya
  `<external-files-path path="Download/" />`.

## Hal yang mudah bikin error

- AGP 9: jangan tambahkan plugin `org.jetbrains.kotlin.android` (Kotlin built-in).
- `RoundedPolygon` ada di `androidx.graphics.shapes`, bukan `androidx.compose.ui.graphics.vector`.
- API eksperimental M3 bocor lewat default argument — `AppBottomSheet` tidak mengekspos
  `sheetState` supaya pemanggil tidak butuh `@OptIn`.
- Ikon arah (`OpenInNew`, `ArrowBack`, `Logout`, `KeyboardArrowRight`) ada di `Icons.AutoMirrored.*`.
- `transitionSpec` pada `AnimatedContent` bukan composable — jangan panggil `motionSpatial()` di sana.
