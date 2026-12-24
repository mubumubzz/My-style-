package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val AtelierLightColors = lightColorScheme(
    primary = NavyObsidian,
    onPrimary = Color.White,
    primaryContainer = GoldContainerLight,
    onPrimaryContainer = GoldDark,
    secondary = BurnishedGold,
    onSecondary = NavyObsidian,
    secondaryContainer = Color(0xFFEEE6D6),
    onSecondaryContainer = NavyObsidian,
    tertiary = AtelierBlue,
    onTertiary = Color.White,
    background = Color(0xFFE7EDF4),
    onBackground = NavyObsidian,
    surface = Color(0xFFF7FAFE),
    onSurface = NavyObsidian,
    surfaceVariant = Color(0xFFE9EFF6),
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF4F7FB),
    surfaceContainer = Color(0xFFEDF2F8),
    surfaceContainerHigh = Color(0xFFE3EAF3),
    outline = Color(0xFFD9E1EC),
    outlineVariant = Color(0xFFE6ECF4),
    error = CrimsonError,
    onError = Color.White,
    errorContainer = CrimsonSoft,
    onErrorContainer = CrimsonError
)

private val AtelierDarkColors = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = NavyObsidian,
    primaryContainer = GoldContainerDark,
    onPrimaryContainer = GoldLight,
    secondary = GoldLight,
    onSecondary = NavyObsidian,
    secondaryContainer = DarkSurfaceElevated,
    onSecondaryContainer = GoldLight,
    tertiary = Color(0xFF60A5FA),
    onTertiary = NavyObsidian,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = Color(0xFF11192A),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    outline = DarkBorder,
    outlineVariant = Color(0xFF233046),
    error = Color(0xFFF87171),
    onError = NavyObsidian,
    errorContainer = Color(0xFF451A1A),
    onErrorContainer = Color(0xFFFCA5A5)
)

val AtelierShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun MyStyleTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) AtelierDarkColors else AtelierLightColors
    MaterialTheme(
        colorScheme = colors,
        typography = AtelierTypography,
        shapes = AtelierShapes,
        content = content
    )
}
