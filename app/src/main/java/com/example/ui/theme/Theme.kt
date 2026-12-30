package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = Color.White,
    primaryContainer = Emerald100,
    onPrimaryContainer = Emerald900,
    secondary = LudoBlue,
    onSecondary = Color.White,
    secondaryContainer = LudoBlueLight,
    onSecondaryContainer = LudoBlueDark,
    tertiary = GoldAccent,
    onTertiary = LudoYellowOn,
    tertiaryContainer = LudoYellowLight,
    onTertiaryContainer = LudoYellowDark,
    background = TabletopLightBg,
    onBackground = TabletopLightInk,
    surface = TabletopLightSurface,
    onSurface = TabletopLightInk,
    surfaceVariant = TabletopLightSurfaceAlt,
    onSurfaceVariant = TabletopLightMuted,
    outline = TabletopLightBorder,
    outlineVariant = Color(0xFFE1E8E0),
    error = DangerRed,
    onError = Color.White,
    errorContainer = LudoRedLight,
    onErrorContainer = LudoRedDark
)

private val DarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Color(0xFF022C22),
    primaryContainer = Emerald800,
    onPrimaryContainer = Emerald100,
    secondary = Color(0xFF60A5FA),
    onSecondary = Color(0xFF0B1F47),
    secondaryContainer = Color(0xFF1E3A8A),
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = GoldAccent,
    onTertiary = LudoYellowOn,
    tertiaryContainer = Color(0xFF452C03),
    onTertiaryContainer = LudoYellowLight,
    background = TabletopDarkBg,
    onBackground = TabletopDarkInk,
    surface = TabletopDarkSurface,
    onSurface = TabletopDarkInk,
    surfaceVariant = TabletopDarkSurfaceAlt,
    onSurfaceVariant = TabletopDarkMuted,
    outline = TabletopDarkBorder,
    outlineVariant = Color(0xFF22304A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SmartAILudoTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
