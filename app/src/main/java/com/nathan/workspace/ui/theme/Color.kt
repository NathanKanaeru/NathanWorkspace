package com.nathan.workspace.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// ===== DESIGN.md v4.0 — M3 Dark Scheme (primary scheme) =====
internal val DarkPrimary = Color(0xFFA6C8FF)
internal val DarkOnPrimary = Color(0xFF02315E)
internal val DarkPrimaryContainer = Color(0xFF234776)
internal val DarkOnPrimaryContainer = Color(0xFFD5E3FF)
internal val DarkSecondary = Color(0xFFBDC7DC)
internal val DarkOnSecondary = Color(0xFF273141)
internal val DarkSecondaryContainer = Color(0xFF3D4758)
internal val DarkOnSecondaryContainer = Color(0xFFD9E3F8)
internal val DarkTertiary = Color(0xFFDABDE2)
internal val DarkOnTertiary = Color(0xFF3D2846)
internal val DarkTertiaryContainer = Color(0xFF553F5D)
internal val DarkOnTertiaryContainer = Color(0xFFF7D8FF)
internal val DarkError = Color(0xFFFFB4AB)
internal val DarkOnError = Color(0xFF690005)
internal val DarkErrorContainer = Color(0xFF93000A)
internal val DarkOnErrorContainer = Color(0xFFFFDAD6)
internal val DarkBackground = Color(0xFF0B0D10)
internal val DarkOnBackground = Color(0xFFE1E2E9)
internal val DarkSurface = Color(0xFF0B0D10)
internal val DarkOnSurface = Color(0xFFE1E2E9)
internal val DarkSurfaceVariant = Color(0xFF43474E)
internal val DarkOnSurfaceVariant = Color(0xFFC4C6CF)
internal val DarkOutline = Color(0xFF8D9199)
internal val DarkOutlineVariant = Color(0xFF43474E)
internal val DarkSurfaceContainerLowest = Color(0xFF07090C)
internal val DarkSurfaceContainerLow = Color(0xFF101318)
internal val DarkSurfaceContainer = Color(0xFF161A20)
internal val DarkSurfaceContainerHigh = Color(0xFF1E232B)
internal val DarkSurfaceContainerHighest = Color(0xFF282F38)
internal val DarkSurfaceDim = Color(0xFF0B0D10)
internal val DarkSurfaceBright = Color(0xFF37393E)
internal val DarkInverseSurface = Color(0xFFE1E2E9)
internal val DarkInverseOnSurface = Color(0xFF2E3035)
internal val DarkInversePrimary = Color(0xFF3D5F90)

// Fixed roles stay identical across schemes (brand-owned elements).
internal val FixedPrimary = Color(0xFFD5E3FF)
internal val FixedOnPrimary = Color(0xFF001C3B)
internal val FixedPrimaryDim = Color(0xFFA6C8FF)
internal val FixedOnPrimaryVariant = Color(0xFF234776)
internal val FixedSecondary = Color(0xFFD9E3F8)
internal val FixedOnSecondary = Color(0xFF121C2B)
internal val FixedSecondaryDim = Color(0xFFBDC7DC)
internal val FixedOnSecondaryVariant = Color(0xFF3D4758)
internal val FixedTertiary = Color(0xFFF7D8FF)
internal val FixedOnTertiary = Color(0xFF27142F)
internal val FixedTertiaryDim = Color(0xFFDABDE2)
internal val FixedOnTertiaryVariant = Color(0xFF553F5D)

// ===== DESIGN.md v4.0 — True-black OLED variant of the dark scheme =====
// Only the surface scale goes to pure black; every other role inherits the
// dark values so accent, status and fixed colors never shift with the toggle.
internal val OledBackground = Color(0xFF000000)
internal val OledSurface = Color(0xFF000000)
internal val OledSurfaceContainerLowest = Color(0xFF000000)
internal val OledSurfaceContainerLow = Color(0xFF0A0C0F)
internal val OledSurfaceContainer = Color(0xFF101318)
internal val OledSurfaceContainerHigh = Color(0xFF171C22)
internal val OledSurfaceContainerHighest = Color(0xFF20262E)
internal val OledSurfaceDim = Color(0xFF000000)
internal val OledSurfaceBright = Color(0xFF1A1A1A)
internal val OledOutlineVariant = Color(0xFF252C34)

val OledColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = DarkInversePrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = OledBackground,
    onBackground = DarkOnBackground,
    surface = OledSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = DarkPrimary,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    outline = DarkOutline,
    outlineVariant = OledOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = OledSurfaceBright,
    surfaceDim = OledSurfaceDim,
    surfaceContainer = OledSurfaceContainer,
    surfaceContainerHigh = OledSurfaceContainerHigh,
    surfaceContainerHighest = OledSurfaceContainerHighest,
    surfaceContainerLow = OledSurfaceContainerLow,
    surfaceContainerLowest = OledSurfaceContainerLowest,
    primaryFixed = FixedPrimary,
    primaryFixedDim = FixedPrimaryDim,
    onPrimaryFixed = FixedOnPrimary,
    onPrimaryFixedVariant = FixedOnPrimaryVariant,
    secondaryFixed = FixedSecondary,
    secondaryFixedDim = FixedSecondaryDim,
    onSecondaryFixed = FixedOnSecondary,
    onSecondaryFixedVariant = FixedOnSecondaryVariant,
    tertiaryFixed = FixedTertiary,
    tertiaryFixedDim = FixedTertiaryDim,
    onTertiaryFixed = FixedOnTertiary,
    onTertiaryFixedVariant = FixedOnTertiaryVariant
)

// ===== DESIGN.md v3.0 — M3 Light Scheme (opposite scheme) =====
internal val LightPrimary = Color(0xFF3D5F90)
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFD5E3FF)
internal val LightOnPrimaryContainer = Color(0xFF234776)
internal val LightSecondary = Color(0xFF555F71)
internal val LightOnSecondary = Color(0xFFFFFFFF)
internal val LightSecondaryContainer = Color(0xFFD9E3F8)
internal val LightOnSecondaryContainer = Color(0xFF3D4758)
internal val LightTertiary = Color(0xFF6E5676)
internal val LightOnTertiary = Color(0xFFFFFFFF)
internal val LightTertiaryContainer = Color(0xFFF7D8FF)
internal val LightOnTertiaryContainer = Color(0xFF553F5D)
internal val LightError = Color(0xFFBA1A1A)
internal val LightOnError = Color(0xFFFFFFFF)
internal val LightErrorContainer = Color(0xFFFFDAD6)
internal val LightOnErrorContainer = Color(0xFF93000A)
internal val LightBackground = Color(0xFFF7F8FA)
internal val LightOnBackground = Color(0xFF191C20)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightOnSurface = Color(0xFF191C20)
internal val LightSurfaceVariant = Color(0xFFE0E2EC)
internal val LightOnSurfaceVariant = Color(0xFF43474E)
internal val LightOutline = Color(0xFF74777F)
internal val LightOutlineVariant = Color(0xFFC4C6CF)
internal val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
internal val LightSurfaceContainerLow = Color(0xFFF2F4F7)
internal val LightSurfaceContainer = Color(0xFFE9EDF2)
internal val LightSurfaceContainerHigh = Color(0xFFE1E7EE)
internal val LightSurfaceContainerHighest = Color(0xFFD8E0E9)
internal val LightSurfaceDim = Color(0xFFD9D9E0)
internal val LightSurfaceBright = Color(0xFFFFFFFF)
internal val LightInverseSurface = Color(0xFF2E3035)
internal val LightInverseOnSurface = Color(0xFFF0F0F7)
internal val LightInversePrimary = Color(0xFFA6C8FF)

// ===== Status vocabulary — fixed across both schemes =====
// A green run stays green in dark and light mode. Chips always pair these with
// StatusOnForeground so contrast never depends on the scheme.
val StatusQueued = Color(0xFFA6C8FF)
val StatusRunning = Color(0xFF70D6B0)
val StatusSuccess = Color(0xFF52C77A)
val StatusCancelled = Color(0xFFF5C542)
val StatusFailure = Color(0xFFFF8A80)
val StatusOnForeground = Color(0xFF0E1116)

// Kept for the screens that have not been migrated to the shared StatusChip yet.
val ChipRunning = StatusRunning
val ChipSuccess = StatusSuccess
val ChipFailure = StatusFailure
val ChipCancelled = StatusCancelled

val DarkColors = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    inversePrimary = DarkInversePrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceTint = DarkPrimary,
    inverseSurface = DarkInverseSurface,
    inverseOnSurface = DarkInverseOnSurface,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = DarkSurfaceBright,
    surfaceDim = DarkSurfaceDim,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    primaryFixed = FixedPrimary,
    primaryFixedDim = FixedPrimaryDim,
    onPrimaryFixed = FixedOnPrimary,
    onPrimaryFixedVariant = FixedOnPrimaryVariant,
    secondaryFixed = FixedSecondary,
    secondaryFixedDim = FixedSecondaryDim,
    onSecondaryFixed = FixedOnSecondary,
    onSecondaryFixedVariant = FixedOnSecondaryVariant,
    tertiaryFixed = FixedTertiary,
    tertiaryFixedDim = FixedTertiaryDim,
    onTertiaryFixed = FixedOnTertiary,
    onTertiaryFixedVariant = FixedOnTertiaryVariant
)

val LightColors = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    inversePrimary = LightInversePrimary,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = LightOnTertiary,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceTint = LightPrimary,
    inverseSurface = LightInverseSurface,
    inverseOnSurface = LightInverseOnSurface,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    scrim = Color(0xFF000000),
    surfaceBright = LightSurfaceBright,
    surfaceDim = LightSurfaceDim,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    primaryFixed = FixedPrimary,
    primaryFixedDim = FixedPrimaryDim,
    onPrimaryFixed = FixedOnPrimary,
    onPrimaryFixedVariant = FixedOnPrimaryVariant,
    secondaryFixed = FixedSecondary,
    secondaryFixedDim = FixedSecondaryDim,
    onSecondaryFixed = FixedOnSecondary,
    onSecondaryFixedVariant = FixedOnSecondaryVariant,
    tertiaryFixed = FixedTertiary,
    tertiaryFixedDim = FixedTertiaryDim,
    onTertiaryFixed = FixedOnTertiary,
    onTertiaryFixedVariant = FixedOnTertiaryVariant
)
