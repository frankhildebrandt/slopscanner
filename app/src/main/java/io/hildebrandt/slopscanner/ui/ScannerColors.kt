package io.hildebrandt.slopscanner.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** Marks what may have been read wrong, like a highlighter on paper. The text of a document uses the same color. */
val MarkerColor = Color(0xFFFFDF8A)

/** Green for everything to tap, cream like paper around the pages, and orange for the bookmark alone. */
val LightColors = lightColorScheme(
    primary = Color(0xFF00573D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA5F2C6),
    onPrimaryContainer = Color(0xFF002114),
    inversePrimary = Color(0xFF8FEFB5),
    secondary = Color(0xFF4C6358),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFE9DA),
    onSecondaryContainer = Color(0xFF0A1F16),
    tertiary = Color(0xFFFF6600),
    onTertiary = Color(0xFF2B1000),
    tertiaryContainer = Color(0xFFFFDBC9),
    onTertiaryContainer = Color(0xFF341000),
    background = Color(0xFFFFF8F0),
    onBackground = Color(0xFF1B1C1A),
    surface = Color(0xFFFFF8F0),
    onSurface = Color(0xFF1B1C1A),
    surfaceVariant = Color(0xFFEBE1D6),
    onSurfaceVariant = Color(0xFF4E4740),
    surfaceTint = Color(0xFF00573D),
    inverseSurface = Color(0xFF1F2725),
    inverseOnSurface = Color(0xFFF0F1EE),
    outline = Color(0xFF7F766D),
    outlineVariant = Color(0xFFD2C7BB),
    surfaceBright = Color(0xFFFFF8F0),
    surfaceDim = Color(0xFFE1D8CC),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF2E8),
    surfaceContainer = Color(0xFFF6ECE0),
    surfaceContainerHigh = Color(0xFFF0E6DA),
    surfaceContainerHighest = Color(0xFFEAE0D4),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFF8FEFB5),
    onPrimary = Color(0xFF003824),
    primaryContainer = Color(0xFF00573D),
    onPrimaryContainer = Color(0xFFA5F2C6),
    inversePrimary = Color(0xFF00573D),
    secondary = Color(0xFFB3CCBE),
    onSecondary = Color(0xFF1F352A),
    secondaryContainer = Color(0xFF354B40),
    onSecondaryContainer = Color(0xFFCFE9DA),
    tertiary = Color(0xFFFF7A26),
    onTertiary = Color(0xFF2B1000),
    tertiaryContainer = Color(0xFF6B2C00),
    onTertiaryContainer = Color(0xFFFFDBC9),
    background = Color(0xFF141918),
    onBackground = Color(0xFFE3E6E2),
    surface = Color(0xFF141918),
    onSurface = Color(0xFFE3E6E2),
    surfaceVariant = Color(0xFF3F4945),
    onSurfaceVariant = Color(0xFFBEC9C3),
    surfaceTint = Color(0xFF8FEFB5),
    inverseSurface = Color(0xFFE3E6E2),
    inverseOnSurface = Color(0xFF2B3230),
    outline = Color(0xFF89938E),
    outlineVariant = Color(0xFF3F4945),
    surfaceBright = Color(0xFF3A403E),
    surfaceDim = Color(0xFF141918),
    surfaceContainerLowest = Color(0xFF0F1413),
    surfaceContainerLow = Color(0xFF1A201E),
    surfaceContainer = Color(0xFF1F2624),
    surfaceContainerHigh = Color(0xFF29302E),
    surfaceContainerHighest = Color(0xFF343B39),
)
