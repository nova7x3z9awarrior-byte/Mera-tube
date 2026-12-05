package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class AppPalette(
    val background: Color,
    val headerBackground: Color,
    val surface: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val surfaceElevated: Color,
    val sheetBackground: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentRed: Color,
    val accentBlue: Color,
    val divider: Color,
    val chipBorder: Color,
    val isDark: Boolean
)

val DarkAppPalette = AppPalette(
    background = FlowColors.Background,
    headerBackground = FlowColors.HeaderBackground,
    surface = FlowColors.SurfaceDark,
    cardTop = FlowColors.CardTop,
    cardBottom = FlowColors.CardBottom,
    surfaceElevated = FlowColors.SurfaceElevated,
    sheetBackground = FlowColors.SheetBackground,
    textPrimary = FlowColors.TextPrimary,
    textSecondary = FlowColors.TextSecondary,
    accentRed = FlowColors.ShortsRed,
    accentBlue = FlowColors.BlueAccent,
    divider = FlowColors.DividerSubtle,
    chipBorder = FlowColors.ChipBorder,
    isDark = true
)

val LightAppPalette = AppPalette(
    background = FlowColors.LightBackground,
    headerBackground = FlowColors.LightSurface,
    surface = FlowColors.LightSurface,
    cardTop = FlowColors.LightCard,
    cardBottom = FlowColors.LightSurfaceVariant,
    surfaceElevated = FlowColors.LightSurfaceVariant,
    sheetBackground = FlowColors.LightSurface,
    textPrimary = FlowColors.LightTextPrimary,
    textSecondary = FlowColors.LightTextSecondary,
    accentRed = FlowColors.ShortsRed,
    accentBlue = Color(0xFF065FD4),
    divider = Color(0x14000000),
    chipBorder = Color(0xFFD4D4D8),
    isDark = false
)

val LocalAppPalette = staticCompositionLocalOf { DarkAppPalette }

object DesignTokens {
    val CardCorner = 16.dp
    val SheetCorner = 18.dp
    val ThumbCorner = 8.dp
    val PillHeight = 38.dp
    val ScreenHorizontalPadding = 16.dp
    val FeedCardSpacing = 18.dp
    val MinTouchTarget = 48.dp
}

object AppMotion {
    fun <T> indicatorSpring(scale: Float = 1f) = spring<T>(
        dampingRatio = 0.78f,
        stiffness = if (scale <= 0.1f) Spring.StiffnessHigh else Spring.StiffnessMediumLow / scale.coerceAtLeast(0.5f)
    )

    fun <T> fastTween(scale: Float = 1f) = tween<T>(
        durationMillis = (220 * scale).toInt().coerceAtLeast(1)
    )
}

private val SuiiDarkColorScheme = darkColorScheme(
    primary = FlowColors.BlueAccent,
    onPrimary = Color(0xFF0F0F0F),
    secondary = FlowColors.ShortsRed,
    onSecondary = Color.White,
    tertiary = FlowColors.BrandCrimson,
    background = FlowColors.Background,
    onBackground = FlowColors.TextPrimary,
    surface = FlowColors.HeaderBackground,
    onSurface = FlowColors.TextPrimary,
    surfaceVariant = FlowColors.SurfaceElevated,
    onSurfaceVariant = FlowColors.TextSecondary,
    outline = FlowColors.ChipBorder
)

private val SuiiLightColorScheme = lightColorScheme(
    primary = Color(0xFF065FD4),
    onPrimary = Color.White,
    secondary = FlowColors.ShortsRed,
    onSecondary = Color.White,
    tertiary = FlowColors.BrandCrimson,
    background = FlowColors.LightBackground,
    onBackground = FlowColors.LightTextPrimary,
    surface = FlowColors.LightSurface,
    onSurface = FlowColors.LightTextPrimary,
    surfaceVariant = FlowColors.LightSurfaceVariant,
    onSurfaceVariant = FlowColors.LightTextSecondary,
    outline = Color(0xFFD4D4D8)
)

private val SuiiShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

enum class ThemeMode { SYSTEM, DARK, LIGHT }

@Composable
fun SuiiTubeTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (useDark) DarkAppPalette else LightAppPalette
    val colorScheme = if (useDark) SuiiDarkColorScheme else SuiiLightColorScheme

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SuiiTypography,
            shapes = SuiiShapes,
            content = content
        )
    }
}
