package com.nathan.workspace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nathan.workspace.ui.theme.AppShapeTokens
import com.nathan.workspace.ui.theme.AppSpacing

/**
 * The app's standard container: `surfaceContainerLow`, 16dp radius, tonal elevation only
 * — no shadows anywhere in the layout. Pass [onClick] to make the whole card a target,
 * which adds the ripple and the 0.97 press dip.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    shape: Shape = AppShapeTokens.card,
    contentPadding: PaddingValues = PaddingValues(AppSpacing.md),
    feedback: FeedbackKind = FeedbackKind.None,
    content: @Composable ColumnScope.() -> Unit
) {
    val contentColor = contentColorFor(containerColor)
    val interactive = if (onClick != null) {
        modifier.appClickable(onClick = onClick, shape = shape, feedback = feedback)
    } else {
        modifier
    }
    Column(
        modifier = interactive
            .clip(shape)
            .background(containerColor, shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f), shape)
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Hero panel: one step brighter than a card, 28dp radius, with a soft accent wash in the
 * top-right corner. Used once per screen, for the thing the screen exists for.
 */
@Composable
fun AppHeroCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    content: @Composable ColumnScope.() -> Unit
) {
    val contentColor = contentColorFor(containerColor)
    Column(
        modifier = modifier
            .clip(AppShapeTokens.hero)
            .background(containerColor, AppShapeTokens.hero)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                AppShapeTokens.hero
            )
            .padding(AppSpacing.lg)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/** Section title + optional supporting line and trailing action. */
@Composable
fun AppSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (action != null) {
            Spacer(Modifier.size(AppSpacing.compact))
            action()
        }
    }
}

/** Card that groups rows with a title above — the "settings group" pattern. */
@Composable
fun AppSectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        if (title != null) {
            AppSectionHeader(title = title, subtitle = subtitle, action = action)
        }
        AppCard(contentPadding = PaddingValues(vertical = AppSpacing.xs)) {
            content()
        }
    }
}
