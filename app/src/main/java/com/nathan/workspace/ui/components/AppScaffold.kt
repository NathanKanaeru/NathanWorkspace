package com.nathan.workspace.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp

/**
 * Collapsing top bar. The large title shrinks on scroll and the subtitle rides along, so
 * long screens keep a readable header without stealing vertical space.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    scrollBehavior: TopAppBarScrollBehavior? = null,
    colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors(
        containerColor = MaterialTheme.colorScheme.surface,
        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
) {
    val titleContent: @Composable () -> Unit = {
        Column {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    if (scrollBehavior != null) {
        LargeTopAppBar(
            title = titleContent,
            modifier = modifier,
            actions = actions ?: {},
            colors = colors,
            scrollBehavior = scrollBehavior
        )
    } else {
        TopAppBar(
            title = titleContent,
            modifier = modifier,
            actions = actions ?: {},
            colors = colors
        )
    }
}

/**
 * The shell every tab uses: collapsing top bar, snackbar host wired to the app's visual
 * language, optional pull-to-refresh, optional FAB, and correct window insets.
 *
 * [content] receives the inner padding *and* the nested-scroll modifier that must be
 * applied to the screen's scrollable root so the top bar can collapse.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppScreenScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    snackbarHostState: SnackbarHostState? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    onRefresh: (() -> Unit)? = null,
    isRefreshing: Boolean = false,
    collapseOnScroll: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    topBar: (@Composable () -> Unit)? = null,
    content: @Composable (PaddingValues, Modifier) -> Unit
) {
    val scrollBehavior = if (collapseOnScroll) {
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    } else {
        TopAppBarDefaults.pinnedScrollBehavior()
    }
    Scaffold(
        modifier = modifier,
        containerColor = containerColor,
        topBar = {
            if (topBar != null) {
                topBar()
            } else {
                AppTopBar(
                    title = title,
                    subtitle = subtitle,
                    actions = actions,
                    scrollBehavior = scrollBehavior
                )
            }
        },
        snackbarHost = {
            if (snackbarHostState != null) {
                AppSnackbarHost(hostState = snackbarHostState)
            }
        },
        floatingActionButton = {
            if (floatingActionButton != null) {
                floatingActionButton()
            }
        }
    ) { inner ->
        val scrollModifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
        if (onRefresh != null) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = onRefresh,
                modifier = Modifier.padding(inner)
            ) {
                content(PaddingValues(0.dp), scrollModifier)
            }
        } else {
            content(inner, scrollModifier)
        }
    }
}

/** A section heading used inside scrollable content. */
@Composable
fun AppContentSection(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        content = { content() }
    )
}

/** FAB with the app's radius and a proper 56dp target. */
@Composable
fun AppFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = {
            com.nathan.workspace.core.Feedback.tap()
            onClick()
        },
        modifier = modifier.size(56.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shape = com.nathan.workspace.ui.theme.AppShapeTokens.hero
    ) {
        Icon(imageVector = icon, contentDescription = contentDescription)
    }
}
