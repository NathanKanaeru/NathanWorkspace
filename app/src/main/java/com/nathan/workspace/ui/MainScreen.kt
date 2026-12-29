package com.nathan.workspace.ui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nathan.workspace.core.Feedback
import com.nathan.workspace.data.AppSettings
import com.nathan.workspace.data.RepoPreferences
import com.nathan.workspace.data.WebViewSettings
import com.nathan.workspace.ui.components.AppSnackbarTone
import com.nathan.workspace.ui.components.showAppSnackbar
import com.nathan.workspace.ui.profile.ProfileScreen
import com.nathan.workspace.ui.repo.RepoScreen
import com.nathan.workspace.ui.theme.AppMotion
import com.nathan.workspace.ui.theme.AppSpacing
import com.nathan.workspace.ui.theme.LocalReducedMotion
import com.nathan.workspace.ui.webview.WebViewScreen
import com.nathan.workspace.ui.webview.rememberWebViewHolder
import com.nathan.workspace.ui.workflow.WorkflowScreen
import com.nathan.workspace.viewmodel.RepoViewModel
import com.nathan.workspace.viewmodel.WorkflowViewModel

/** Empat tujuan utama aplikasi. */
private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val description: String
) {
    Workflow(
        label = "Workflow",
        selectedIcon = Icons.Rounded.PlayCircle,
        unselectedIcon = Icons.Outlined.PlayCircle,
        description = "Jalankan dan pantau workflow"
    ),
    Repo(
        label = "Repo",
        selectedIcon = Icons.Rounded.Folder,
        unselectedIcon = Icons.Outlined.Folder,
        description = "Rilis dan unduhan"
    ),
    Web(
        label = "Web",
        selectedIcon = Icons.Rounded.Language,
        unselectedIcon = Icons.Outlined.Language,
        description = "Remote desktop"
    ),
    Profile(
        label = "Profil",
        selectedIcon = Icons.Rounded.Person,
        unselectedIcon = Icons.Outlined.Person,
        description = "Akun dan pengaturan"
    )
}

/**
 * Kerangka aplikasi: satu [SnackbarHostState] bersama, WebView yang tetap hidup antar tab,
 * dan navigasi adaptif — `NavigationBar` di layar sempit, `NavigationRail`
 * di layar ≥ 600dp.
 *
 * (Dulu `ShortNavigationBar` Material 3 Expressive — diganti `NavigationBar` standar
 * saat downgrade ke compileSdk 36.)
 */
@Composable
fun MainScreen() {
    val context = LocalContext.current
    val workflowViewModel: WorkflowViewModel = viewModel()
    val repoViewModel: RepoViewModel = viewModel()

    val webViewHolder = rememberWebViewHolder()
    val snackbarHostState = remember { SnackbarHostState() }

    val token = remember(context) {
        context.getSharedPreferences("app", Context.MODE_PRIVATE)
            .getString("github_token", "")
            .orEmpty()
    }

    var selectedTab by rememberSaveable { mutableStateOf(AppTab.Workflow.ordinal) }
    val configuration = LocalConfiguration.current
    val useRail = configuration.screenWidthDp >= 600 && configuration.screenHeightDp >= 480
    // Layar penuh Web: sembunyikan navigasi aplikasi selama WebView fullscreen.
    val webFullscreen = selectedTab == AppTab.Web.ordinal && WebViewSettings.fullscreen
    val reducedMotion = LocalReducedMotion.current

    // Jumlah run yang sedang berjalan — badge angka di tab Workflow.
    val workflowRuns by workflowViewModel.runs.collectAsStateWithLifecycle()
    val activeRunCount = workflowRuns.count {
        it.status == "in_progress" || it.status == "queued" || it.status == "waiting"
    }

    // Polling hanya hidup saat aplikasi terlihat.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, token) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> workflowViewModel.startPolling(token)
                Lifecycle.Event.ON_STOP -> workflowViewModel.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Layar tetap menyala selama diinginkan (mis. memantau run / CRD).
    val view = LocalView.current
    DisposableEffect(view, AppSettings.keepScreenOn) {
        view.keepScreenOn = AppSettings.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    // Muat rilis saat tab Repo pertama kali dibuka.
    LaunchedEffect(selectedTab, token) {
        if (selectedTab == AppTab.Repo.ordinal && repoViewModel.releases.value.isEmpty()) {
            repoViewModel.refresh(token)
        }
    }

    // Run yang selesai: suara + snackbar, di layar mana pun.
    val completed by workflowViewModel.completedEvent.collectAsStateWithLifecycle()
    LaunchedEffect(completed) {
        val event = completed ?: return@LaunchedEffect
        if (event.success) Feedback.confirm() else Feedback.error()
        val result = snackbarHostState.showAppSnackbar(
            message = if (event.success) {
                "Run #${event.runNumber} selesai dengan sukses"
            } else {
                "Run #${event.runNumber} selesai: ${event.conclusion ?: "gagal"}"
            },
            tone = if (event.success) AppSnackbarTone.Success else AppSnackbarTone.Error,
            actionLabel = "Lihat"
        )
        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
            selectedTab = AppTab.Workflow.ordinal
        }
        workflowViewModel.consumeCompletedEvent()
    }

    val content: @Composable () -> Unit = {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                val forward = targetState > initialState
                val enterDuration = if (reducedMotion) 0 else AppMotion.Medium1
                val exitDuration = if (reducedMotion) 0 else AppMotion.Short3
                val enter = slideInHorizontally(
                    animationSpec = tween(enterDuration, easing = AppMotion.EmphasizedDecelerate)
                ) { width -> if (forward) width / 16 else -width / 16 } + fadeIn(tween(enterDuration))
                val exit = slideOutHorizontally(
                    animationSpec = tween(exitDuration, easing = AppMotion.EmphasizedAccelerate)
                ) { width -> if (forward) -width / 16 else width / 16 } + fadeOut(tween(exitDuration))
                enter togetherWith exit
            },
            label = "tabContent"
        ) { tabOrdinal ->
            when (AppTab.entries[tabOrdinal]) {
                AppTab.Workflow -> WorkflowScreen(
                    viewModel = workflowViewModel,
                    token = token,
                    snackbarHostState = snackbarHostState
                )

                AppTab.Repo -> RepoScreen(
                    viewModel = repoViewModel,
                    token = token,
                    snackbarHostState = snackbarHostState
                )

                AppTab.Web -> WebViewScreen(
                    holder = webViewHolder,
                    snackbarHostState = snackbarHostState
                )

                AppTab.Profile -> ProfileScreen(
                    workflowViewModel = workflowViewModel,
                    repoViewModel = repoViewModel,
                    snackbarHostState = snackbarHostState
                )
            }
        }
    }

    if (useRail) {
        if (webFullscreen) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Spacer(Modifier.height(AppSpacing.md))
                    AppTab.entries.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    Feedback.nav()
                                    selectedTab = index
                                }
                            },
                            icon = {
                                NavTabIcon(
                                    tab = tab,
                                    selected = selected,
                                    badgeCount = if (tab == AppTab.Workflow) activeRunCount else 0
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
                Box(modifier = Modifier.weight(1f)) { content() }
            }
        }
    } else {
        if (webFullscreen) {
            Box(modifier = Modifier.fillMaxSize()) { content() }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) { content() }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
                    AppTab.entries.forEachIndexed { index, tab ->
                        val selected = selectedTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (!selected) {
                                    Feedback.nav()
                                    selectedTab = index
                                }
                            },
                            icon = {
                                NavTabIcon(
                                    tab = tab,
                                    selected = selected,
                                    badgeCount = if (tab == AppTab.Workflow) activeRunCount else 0
                                )
                            },
                            label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    }
}

/** Ikon tab; tab Workflow menampilkan badge jumlah run yang sedang berjalan (hilang saat 0). */
@Composable
private fun NavTabIcon(tab: AppTab, selected: Boolean, badgeCount: Int) {
    val icon: @Composable () -> Unit = {
        Icon(
            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
            contentDescription = if (badgeCount > 0) "${tab.description}, $badgeCount run berjalan" else tab.description,
            modifier = Modifier.size(24.dp)
        )
    }
    if (badgeCount > 0) {
        BadgedBox(
            badge = {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        ) {
            icon()
        }
    } else {
        icon()
    }
}

/** Dipakai layar lain untuk membaca token yang tersimpan. */
fun Context.githubToken(): String =
    getSharedPreferences("app", Context.MODE_PRIVATE).getString("github_token", "").orEmpty()

/** Nama tampilan pengguna dari preferensi. */
fun Context.githubDisplayName(): String {
    val prefs = getSharedPreferences("app", Context.MODE_PRIVATE)
    val name = prefs.getString("github_name", "").orEmpty()
    val login = prefs.getString("github_login", "").orEmpty()
    return name.ifBlank { login }
}

/** Login pengguna dari preferensi (tanpa "@"). */
fun Context.githubLogin(): String =
    getSharedPreferences("app", Context.MODE_PRIVATE).getString("github_login", "").orEmpty()
