# Nathan Workspace — AGENTS.md

## Build & run

```powershell
./gradlew assembleDebug          # Build debug APK (only build target)
./gradlew compileDebugKotlin     # Fast compile check (~10s incremental)
./gradlew clean assembleDebug    # Full rebuild + APK
```

APK at `app/build/outputs/apk/debug/app-debug.apk` (v4.4: APK ringan = `assembleRelease` dengan R8 + shrink resources; debug tetap debuggable tanpa R8).

## Architecture

- **Full Kotlin + Jetpack Compose + Material 3.** No XML layouts, no ViewBinding, no Fragments, no ViewPager2, no Navigation Component, no DI. API Material 3 Expressive (material3 1.5.0-beta01) **sudah dihapus** saat downgrade ke compileSdk 36 — yang dipakai sekarang Compose BOM **2026.05.00** + material3 **1.4.0** standar.
- **Two activities only:** `LoginActivity` (launcher + splash + PAT auth) and `MainActivity` (Compose host). Both are `ComponentActivity` with `setContent`. Keduanya memanggil `AppSettings.init`, `RepoPreferences.init`, `WorkflowPreferences.init`, dan `Feedback.init` sebelum `setContent`.
- **`MainScreen`** (ui/MainScreen.kt): `Scaffold`-less Box/Column — konten tab di `AnimatedContent` (slide + fade sesuai arah tab), navigasi adaptif: `NavigationBar` (< 600dp) atau `NavigationRail` (≥ 600dp, pakai `LocalConfiguration.screenWidthDp`). Tab state via `rememberSaveable`. Satu `SnackbarHostState` bersama dibagikan ke semua layar; layar yang sedang tampil yang merendernya.
- **Order tab:** Workflow (0) · Repo (1) · Web (2) · Profil (3).
- **Networking.** Raw `OkHttp 4.12.0` + `Gson` `JsonParser` (not Retrofit, not Moshi). Every API method is a `suspend` function returning `kotlin.Result<T>`, parsed with `isJsonObject`/`isJsonArray` checks. Semua endpoint workflow berparameter: `getReleases(token, owner, repo)`, `listRuns(token, perPage, owner, repo, workflow)`, `triggerWorkflow(token, owner, repo, workflow, ref, inputs)`, `getRunLogs(...)`, `cancelRun(...)`, `deleteRun(...)`, `deleteRunLogs(...)` — nilai bawaan tetap `BagasZkyn/studentcolab` + `student.yml`. Endpoint tambahan: `getRepo(token, owner, repo)`, `listUserRepos(token)`, `listWorkflows(token, owner, repo)`, `getWorkflowDispatch(token, owner, repo, workflowPath)` (baca YAML via contents API, parse `workflow_dispatch.inputs`).
- **Gson quirk — jangan pernah `?.asString` langsung.** `JsonNull.asString()` melempar `UnsupportedOperationException`. Pakai `safeString()` / `safeLong()` / `safeInt()` / `safeBoolean()` di `GitHubApi.kt` (semuanya menerima null + `isJsonNull`).
- **Pesan error HTTP** dipetakan ke bahasa Indonesia di `GitHubApi.httpMessage(code, what)`.
- **State.** `WorkflowViewModel` + `RepoViewModel` (`AndroidViewModel`, activity-scoped via `viewModel()`), `StateFlow` dikumpulkan dengan `collectAsState()`. `AppSettings` (tema/suara/getaran/layar), `RepoPreferences` (repo aktif + riwayat), dan `WorkflowPreferences` (target workflow aktif + riwayat) adalah singleton ber-Compose-state di `data/`.
- **`WorkflowViewModel`** pakai `CoroutineScope(Dispatchers.Main)` manual (dibatalkan di `onCleared()`), polling 4s saat ada run aktif / 10s saat idle, dan menerbitkan `RunCompletionEvent` ketika run aktif selesai (dipakai untuk suara + snackbar "Lihat").
- **`RepoViewModel`** memiliki polling DownloadManager (1s, `setFilterById` + pembersihan entri hilang), progres/kecepatan/alasan gagal per aset, dan `SharedPreferences("downloads_repo")` (Map `downloadManagerId → assetId`).
- **Theming.** `NathanWorkspaceTheme` = `MaterialTheme` standar + palet 49 role dari DESIGN.md (gelap/terang mengikuti `AppSettings.themeMode`, bawaan sistem). Mode gelap v4.3 memakai palet netral yang diperdalam (`background`/`surface` `#0b0d10`) dan punya varian true-black OLED (`OledColors`, sakelar "Hitam pekat (OLED)" di Profil → Tampilan, `AppSettings.oledBlack`). XML themes (`values/themes.xml`) hanya untuk splash/window background. Tipografi Inter (`res/font/inter_variable.ttf`, bobot via `FontVariation.Settings`).
- **Umpan balik.** `core/Feedback.kt` satu pintu: `tap()`, `nav()`, `toggle(nowOn)`, `confirm()`, `error()`, `downloadCompleted()`, `install()` — masing-masing memutar SFX (`res/raw/sfx_*.wav` lewat `SoundPool`) + haptik platform, mengikuti sakelar di Profil.
- **Animasi.** Token di `ui/theme/Motion.kt`: `AppMotion`, `motionSpatial()`, `motionEffects()`, `motionValue()`, `LocalReducedMotion`. Semua animasi punya kembaran "instan" saat reduced motion aktif. `transitionSpec`/lambda non-composable tidak boleh memanggil `motionSpatial()` — pakai `spring(...)`/`tween(...)` biasa di sana.

## Key conventions

- **Indonesian** for all user-facing strings and error messages ("Token tidak valid", "Gagal terhubung", "Unduhan selesai").
- **SharedPreferences files:** `"app"` (`github_token`, `github_login`, `github_name`, `github_avatar`, `github_bio`, `github_repos`, `github_followers`, `github_joined`), `"settings"` (tema/hitam pekat/suara/getaran/layar), `"repo_target"` (repo aktif + riwayat), `"workflow_target"` (repo+workflow+ref+input aktif dan riwayat), `"downloads_repo"` (unduhan aktif). `"workflow"` adalah file lama — hanya dibersihkan saat keluar.
- **Target workflow bisa dipilih** sejak v4.4: kartu target di tab Workflow → sheet pemilih (repo manual, repo aktif tab Repo, bawaan, riwayat, daftar repo token + pencarian) → pilih workflow aktif di repo itu. Target hanya diganti sesudah file workflow terbukti punya `workflow_dispatch`; input sheet menyesuaikan `workflow_dispatch.inputs` repo terpilih (studentcolab tetap `student_code`), ref = default branch repo. Konstanta `OWNER/REPO/WORKFLOW` di `GitHubApi.kt` hanya bawaan parameter; target aktif dari `WorkflowTarget.Default`/`WorkflowPreferences` (`data/WorkflowPreferences.kt`, prefs `"workflow_target"`). Semua run/log/cancel/rerun/delete memakai target aktif. Cadangan pengaturan ikut menyimpan `workflow_target`.
- **Repo tab default** `NathanKanaeru/djava-test` dari `RepoTarget.Default` (`data/RepoPreferences.kt`). Bisa diganti lewat sheet pemilih repo: manual `owner/repo` atau URL, daftar repo dari token + pencarian, riwayat, atau kembali ke bawaan. Perubahan disimpan di `SharedPreferences("repo_target")`.
- **`UserInfo.avatarUrl`** kini dipakai `rememberRemoteAvatar()` (OkHttp + cache di `cacheDir`), dengan `ic_github_mark` sebagai fallback.
- **Tab switching is state-based** (not swipeable). WebView tetap satu instance lewat `WebViewHolder` yang di-hoist di `MainScreen` (`rememberWebViewHolder()` dengan `Saver`); tab lain memakai `rememberSaveable` + ViewModel activity-scoped.
- **WebView:** state disimpan di `ON_STOP`, saat dispose, dan saat save. Whitelist host: `remotedesktop.google.com` (+ subdomain), `*.google.com`, `*.youtube.com`, `*.googleusercontent.com`, `*.gstatic.com`, `*.googleapis.com`, `about:`/`data:`/`blob:`. Navigasi yang diblokir menampilkan snackbar dengan aksi "Buka di Browser".
- **Logout** membersihkan `app` + `workflow` + `downloads_repo`, lalu `LoginActivity` dengan `FLAG_ACTIVITY_NEW_TASK | FLAG_ACTIVITY_CLEAR_TASK` + `finishAffinity()`. Pengaturan tema/suara/getaran **tidak** dihapus.
- **R8 aktif** di release (`isMinifyEnabled = true`, `isShrinkResources = true`) sejak v4.3. `proguard-rules.pro` wajib menjaga field `WebBookmark` + `DownloadHistoryEntry` + `WorkflowInputInfo` (Gson reflektif: bookmark, riwayat unduhan, target workflow, cadangan pengaturan) dan atribut `Signature`/`InnerClasses`/`EnclosingMethod`.
- **Gradle version catalog** in `gradle/libs.versions.toml`. **Version lock (15 Nov 2026):** AGP **9.3.1** (built-in Kotlin — JANGAN apply `org.jetbrains.kotlin.android`) + Kotlin **2.4.10** (via `org.jetbrains.kotlin.plugin.compose`) + Gradle **9.5.0** + Compose BOM **2026.05.00** + material3 **1.4.0** + graphics-shapes **1.1.0** + Inter variable. compileSdk **36**, targetSdk **36**, minSdk 29, JDK 17. Tidak ada `kotlinOptions`/`composeOptions` — opsi compiler di `kotlin { compilerOptions {} }`.
- **`material-icons-extended`** tersedia — pakai ikon Material; hanya 4 drawable tersisa (`ic_github_mark`, `ic_splash_logo`, launcher foreground/background). Ikon `OpenInNew`, `ArrowBack`, `Logout`, `KeyboardArrowRight` harus diimpor dari `Icons.AutoMirrored.*`.

## Design system

- **Dark scheme primary** (DESIGN.md): `primary=#a6c8ff`, `surface=#0b0d10`, `background=#0b0d10`; mode terang memakai padanan terang dengan kontras sama. Tidak ada dynamic color. Mode gelap punya varian true-black OLED (`OledColors`: `background`/`surface` `#000000`).
- **Token layer** `ui/theme/`: `Color.kt` (49 role + 5 warna status), `Type.kt` (+`AppCodeStyle` monospace untuk log), `Shape.kt` (`AppShapes`, `AppShapeTokens`, `FullPillShape`, `AppPolygons`, `RoundedPolygon.asShape()`), `Motion.kt`, `Tokens.kt` (`AppSpacing`, `AppSizes`, `AppStatus`, `ChipTone`), `Theme.kt`.
- **Bentuk v4.3:** card 18dp, hero/sheet/dialog 24dp, chip 8dp, input outlined 14dp, tombol 16dp, indikator navigasi pill. Hierarki dari tipografi/spacing/tonal surface + border `outlineVariant` tipis, bukan gradien hero. Morph hanya aksen terbatas (empty/status penting), bukan tiap row.
- **Spacing v4.3:** ritme 4/8/12/16/20/24/32dp (`AppSpacing.xs/sm/compact/md/lg/xl/xxl`); page padding 16dp, padding kartu 16dp, jarak antar kartu 12dp. Tipografi skala Material 3 standar (bodyMedium 14sp, labelSmall 11sp). Target sentuh minimum 48dp; label tombol boleh dua baris, jangan sampai ellipsis di 360dp.
- **Elevasi tonal:** tanpa bayangan; hierarki lewat `surfaceContainer*`.
- **Status:** `AppStatus.tone(status, conclusion)` → `ChipTone(label, accent)`; warna status tetap sama di kedua mode, teks chip memakai `AppStatus.onForeground`.
- **Komponen** di `ui/components/` (selalu pakai ini, jangan `Button`/`Card` mentah): `AppButton`/`AppIconButton`/`AppFab`, `AppCard`/`AppHeroCard`/`AppSectionCard`, `AppScreenScaffold`/`AppTopBar`, `AppTextField`/`AppSecureField`, `StatusChip`/`AppChip`/`AppOutlinedChip`/`ChipRow`/`PulsingDot`, `AppBottomSheet`/`AppConfirmSheet`/`AppTextDialog`, `AppListRow`/`AppSwitchRow`/`AppKeyValueRow`/`AppDivider`, `AppWavyProgress`/`AppLoadingIndicator`/`Skeleton*`/`InlineLoading`, `ExpressiveEmptyState`, `AppSnackbarHost` + `showAppSnackbar`/`showErrorSnackbar`/`showSuccessSnackbar`, `AnimatedCount`/`StatTile`/`LivePill`, `VGap`/`HGap`/`appClickable`/`FeedbackKind`.

## Project structure

```
app/src/main/java/com/nathan/workspace/
├── LoginActivity.kt           # Launcher — splash + PAT auth (Compose host)
├── MainActivity.kt            # Compose host — setContent { MainScreen() }
├── api/GitHubApi.kt           # Singleton, parameterized endpoints, UserInfo/WorkflowInfo/WorkflowRunInfo/ReleaseInfo/RepoInfo
├── core/
│   ├── Feedback.kt            # tap/nav/toggle/confirm/error/downloadCompleted/install
│   ├── SoundEffects.kt        # SoundPool + 8 SFX res/raw
│   ├── Haptics.kt             # Haptik platform
│   ├── AppIntents.kt          # buka URL, salin teks, pasang APK (FileProvider), bagikan file
│   ├── Format.kt              # tanggal + ukuran file bahasa Indonesia
│   └── Avatar.kt              # rememberRemoteAvatar() (OkHttp + cache)
├── data/
│   ├── AppSettings.kt         # tema/suara/getaran/layar (SharedPreferences "settings")
│   ├── RepoPreferences.kt     # RepoTarget.Default + riwayat (SharedPreferences "repo_target")
│   └── WorkflowPreferences.kt # WorkflowTarget.Default + riwayat (SharedPreferences "workflow_target")
├── viewmodel/
│   ├── WorkflowViewModel.kt   # runs, polling, trigger/cancel/delete, RunCompletionEvent
│   └── RepoViewModel.kt       # rilis, repo aktif + daftar repo, DownloadManager polling
└── ui/
    ├── MainScreen.kt          # NavigationBar/NavigationRail + AnimatedContent (4 tab)
    ├── theme/                 # Color, Type, Shape, Motion, Tokens, Theme
    ├── components/            # 15 file perpustakaan komponen ekspresif
    ├── login/LoginScreen.kt   # PAT input + validasi + simpan prefs
    ├── workflow/WorkflowScreen.kt  # kartu target repo/workflow, hero run, sheet jalankan, sheet log/kelola
    ├── repo/RepoScreen.kt     # rilis, unduh/pasang/bagikan, sheet pemilih repo
    ├── webview/
    │   ├── WebViewScreen.kt   # CRD WebView + toolbar minimal (shortcut bar dihapus)
    │   └── WebViewHolder.kt   # WebView + Bundle state (Compose state, Saver)
    └── profile/ProfileScreen.kt  # akun, statistik, tema, suara/getaran, penyimpanan, keluar
```

## Important gotchas

- `studentcolab/` at project root is excluded via `.gitignore` — unrelated SA-MP scripts, not part of the Android app.
- `WorkflowScreen` membaca info pengguna dari `SharedPreferences("app")` (bukan ViewModel); login yang menulis semuanya termasuk `github_avatar`, `github_bio`, `github_repos`, `github_followers`, `github_joined`.
- Log run hanya muncul di bottom sheet (`LogsSheet`), tidak inline di kartu riwayat; run yang masih berjalan menyegarkan log tiap 6 detik.
- `triggerWorkflow` membangun body dengan Gson `JsonObject` (ref + inputs) supaya nilai input apa pun ter-escape aman.
- Splash theme (`Theme.MyApp.Splash`) dipakai `LoginActivity` di manifest; `installSplashScreen()` dipanggil sebelum `super.onCreate()`. `LoginScreen` meneruskan langsung ke `MainActivity` kalau token sudah tersimpan.
- Repo tab memantau `NathanKanaeru/djava-test` secara bawaan; tab Workflow bawaan `BagasZkyn/studentcolab` + `student.yml`, keduanya bisa diganti dan tersimpan terpisah.
- FileProvider (`${applicationId}.fileprovider`) punya `<external-files-path name="downloads_external" path="Download/" />` — path DownloadManager (`getExternalFilesDir(DIRECTORY_DOWNLOADS)`) **harus** cocok, kalau tidak pemasangan APK gagal. `ic_` cache-path lama tetap ada untuk unduhan versi sebelumnya.
- `REQUEST_INSTALL_PACKAGES` + `VIBRATE` ada di manifest. Pemasangan APK lewat `AppIntents.installApk`.
- `AppScreenScaffold(onRefresh = ...)` membungkus konten dengan `PullToRefreshBox`; layout layar harus menerima `(PaddingValues, Modifier)` dan mengoper `Modifier` ke `LazyColumn` + `contentPadding` dari `PaddingValues`.
- **API eksperimental**: default argument yang memakai composable `@ExperimentalMaterial3Api` bocor ke pemanggil. `AppBottomSheet` sengaja tidak mengekspos `sheetState` supaya call site tidak butuh `@OptIn`.
- `showAppSnackbar` adalah `suspend` — panggil dari `LaunchedEffect`, `rememberCoroutineScope().launch { }`, atau lambda `suspend`.
- `RoundedPolygon` berasal dari `androidx.graphics.shapes.RoundedPolygon` (bukan `androidx.compose.ui.graphics.vector`).
- `WebViewHolder` menyimpan Compose state (`currentUrl`, `canGoBack`, `canGoForward`, `progress`, `isLoading`, `blockedUrl`); `AndroidView` di `WebViewScreen` memindahkan WebView dari induk lama sebelum attach ulang (anti "child already has a parent").
- `RepoViewModel.cancelDownload` menghapus entri DownloadManager + progres + file parsial; polling juga membersihkan entri yang hilang sehingga tidak ada progres yang nyangkut.
- **Version lock (15 Nov 2026):** AGP 9.3.1 + Gradle 9.5.0 + Kotlin 2.4.10 + BOM 2026.05.00 + material3 1.4.0. AGP 9: plugin `org.jetbrains.kotlin.android` akan error — Kotlin sudah built-in; hanya `org.jetbrains.kotlin.plugin.compose` yang dipakai.
- Versi aplikasi: **4.4** (versionCode 17). v4.4: pemilih repo+workflow tab Workflow (manual/repo aktif/bawaan/riwayat/daftar token, validasi `workflow_dispatch`, input dinamis, ref default branch, persisten + ikut cadangan). Belum commit/push/publish kecuali Farhan memerintahkan. User-Agent GitHub `NathanWorkspace-Android/4.4`. v4.3 (versionCode 16, ter-commit+push b3891eb): v4.3: remake UI/UX Material 3 compact-elegant semua layar (Login brand row ringkas, Workflow satu CTA + ringkasan/filter berhitung, Repo kartu aktif ringkas + aksi berlabel, Web toolbar satu baris + bar pintasan collapsed/expanded + Back fullscreen, Profil identitas+statistik menyatu dan section digabung Preferensi/Data/Tentang & akun), outlined text field, top bar ringkas, animasi lebih pendek, skeleton statis, `collectAsStateWithLifecycle`, semantik switch, R8+shrink resources release. User-Agent GitHub saat itu `NathanWorkspace-Android/4.3`. v4.2: 5 item Profil yang gugur di v4.1 kini selesai — notifikasi sistem saat run selesai (`RunNotifier`, channel "run_selesai", izin POST_NOTIFICATIONS, sakelar di Profil → Notifikasi) + penghitung run dipicu (`AppSettings.triggeredRunsTotal`, tampil di Ringkasan aktivitas) + ukuran & bersihkan cache (cacheDir saja, `app_webview`/cookie tidak disentuh) + cadangan/pulihkan pengaturan JSON (`SettingsBackup`, token TIDAK PERNAH ikut) + perbaikan bunyi sakelar ganda (hapus `Feedback.toggle()` dari handler Profil — `AppSwitchRow`/segmen tema sudah memainkannya sekali). Remake besar WebView: bar pintasan tombol (`WebKeySender`, `dispatchKeyEvent` asli: Ctrl/Alt/Shift/Win sticky, Esc/Tab/Enter/Spasi/Backspace/Delete/panah/Home/End/PgUp/PgDn/F1–F12, Ctrl+Alt+Del, Alt+Tab) + mode desktop (UA Chrome 131 Windows) + layar penuh (toolbar/bookmark/bar + NavigationBar disembunyikan, tombol X mengambang) + zoom +/−/reset + overlay error muat & dialog SSL (tidak pernah `proceed`) + perbaikan restore sesi yang menimpa URL. `WebViewSettings` (prefs "webview_settings") menyimpan mode desktop + visibilitas bar pintasan; layar penuh hanya sesi. User-Agent GitHub saat itu `NathanWorkspace-Android/4.2`.
