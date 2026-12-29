package com.nathan.workspace.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nathan.workspace.ui.theme.AppShapeTokens

enum class AppButtonStyle { Primary, Tonal, Outlined, Text }

/**
 * The app's buttons are pills, 48dp tall, with exactly one primary action per screen.
 * While [loading] the pill keeps its size: the label stays in place at zero alpha and a
 * spinner fades in over it, so nothing jumps.
 */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AppButtonStyle = AppButtonStyle.Primary,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    feedback: FeedbackKind = FeedbackKind.Tap,
    containerColor: Color? = null,
    contentColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val colors = when (style) {
        AppButtonStyle.Primary -> if (containerColor != null) {
            ButtonDefaults.buttonColors(
                containerColor = containerColor,
                contentColor = contentColor ?: contentColorFor(containerColor)
            )
        } else {
            ButtonDefaults.buttonColors()
        }

        AppButtonStyle.Tonal -> ButtonDefaults.filledTonalButtonColors(
            containerColor = containerColor ?: ButtonDefaults.filledTonalButtonColors().containerColor,
            contentColor = contentColor ?: ButtonDefaults.filledTonalButtonColors().contentColor
        )

        AppButtonStyle.Outlined -> ButtonDefaults.outlinedButtonColors(
            contentColor = contentColor ?: MaterialTheme.colorScheme.primary
        )

        AppButtonStyle.Text -> ButtonDefaults.textButtonColors(
            contentColor = contentColor ?: MaterialTheme.colorScheme.primary
        )
    }
    Button(
        onClick = {
            if (!loading) {
                feedback.fire()
                onClick()
            }
        },
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        enabled = enabled && !loading,
        shape = AppShapeTokens.button,
        colors = colors,
        border = if (style == AppButtonStyle.Outlined) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        } else {
            null
        },
        contentPadding = contentPadding
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                modifier = Modifier.alpha(if (loading) 0f else 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            AnimatedContent(
                targetState = loading,
                transitionSpec = {
                    (fadeIn(tween(120)) + scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.75f, stiffness = 380f)))
                        .togetherWith(fadeOut(tween(90)))
                },
                label = "buttonLoading"
            ) { isLoading ->
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = LocalContentColor.current,
                        strokeWidth = 2.dp
                    )
                }
            }
        }
    }
}

/** Success-flavoured primary action: used after a long-running operation completes. */
@Composable
fun AppConfirmButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    AppButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = Icons.Rounded.Check,
        enabled = enabled,
        feedback = FeedbackKind.Confirm
    )
}

enum class AppIconButtonStyle { Standard, Tonal, Filled, Outlined }

/** Icon-only action: 40dp visual circle inside the 48dp platform touch target. */
@Composable
fun AppIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: AppIconButtonStyle = AppIconButtonStyle.Standard,
    feedback: FeedbackKind = FeedbackKind.Tap
) {
    val click = {
        feedback.fire()
        onClick()
    }
    val description = Modifier.semantics { this.contentDescription = contentDescription }
    when (style) {
        AppIconButtonStyle.Standard -> IconButton(
            onClick = click,
            modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).then(description),
            enabled = enabled
        ) { Icon(icon, contentDescription = null) }

        AppIconButtonStyle.Tonal -> FilledTonalIconButton(
            onClick = click,
            modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).then(description),
            enabled = enabled,
            colors = IconButtonDefaults.filledTonalIconButtonColors()
        ) { Icon(icon, contentDescription = null) }

        AppIconButtonStyle.Filled -> FilledIconButton(
            onClick = click,
            modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).then(description),
            enabled = enabled
        ) { Icon(icon, contentDescription = null) }

        AppIconButtonStyle.Outlined -> OutlinedIconButton(
            onClick = click,
            modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).then(description),
            enabled = enabled
        ) { Icon(icon, contentDescription = null) }
    }
}

/**
 * A row of equally weighted buttons. Used instead of a grid when two choices are equally
 * important (Simpan / Batal, Unduh / Buka).
 */
@Composable
fun AppButtonRow(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) { content() }
}
