package com.example.ui.theme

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
data class SejouraExtendedColors(
    val isDark: Boolean,
    val navy: Color,
    val gold: Color,
    val cardBorder: Color,
    val textMuted: Color,
    val textSubtle: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val info: Color,
    val infoContainer: Color
)

val LocalSejouraColors = staticCompositionLocalOf {
    SejouraExtendedColors(
        isDark = false,
        navy = SejouraNavy,
        gold = SejouraGold,
        cardBorder = LightBorder,
        textMuted = LightTextMuted,
        textSubtle = LightTextSubtle,
        success = Emerald500,
        successContainer = Emerald100,
        warning = Amber500,
        warningContainer = Amber100,
        danger = Crimson500,
        dangerContainer = Crimson100,
        info = Sky500,
        infoContainer = Sky100
    )
}

private val LightColors = lightColorScheme(
    primary = SejouraNavy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8EDF5),
    onPrimaryContainer = SejouraNavy,
    secondary = SejouraGold,
    onSecondary = Color.White,
    secondaryContainer = SejouraGoldMuted,
    onSecondaryContainer = SejouraNavy,
    tertiary = Sky500,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextMuted,
    outline = LightBorder,
    error = Crimson500,
    onError = Color.White,
    errorContainer = Crimson100,
    onErrorContainer = Crimson900
)

private val DarkColors = darkColorScheme(
    primary = SejouraGold,
    onPrimary = SejouraNavy,
    primaryContainer = Color(0xFF1E293B),
    onPrimaryContainer = SejouraGoldLight,
    secondary = SejouraGoldLight,
    onSecondary = SejouraNavy,
    secondaryContainer = Color(0xFF2B2214),
    onSecondaryContainer = SejouraGoldLight,
    tertiary = Sky500,
    onTertiary = Color.White,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkBorder,
    error = Crimson500,
    onError = Color.White,
    errorContainer = Crimson900,
    onErrorContainer = Color(0xFFFECACA)
)

private val SejouraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SejouraTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val extended = if (darkTheme) {
        SejouraExtendedColors(
            isDark = true,
            navy = SejouraNavy,
            gold = SejouraGoldLight,
            cardBorder = DarkBorder,
            textMuted = DarkTextMuted,
            textSubtle = DarkTextSubtle,
            success = Emerald500,
            successContainer = Color(0xFF0A2E22),
            warning = Amber500,
            warningContainer = Color(0xFF2D2007),
            danger = Crimson500,
            dangerContainer = Color(0xFF331114),
            info = Sky500,
            infoContainer = Color(0xFF102544)
        )
    } else {
        SejouraExtendedColors(
            isDark = false,
            navy = SejouraNavy,
            gold = SejouraGold,
            cardBorder = LightBorder,
            textMuted = LightTextMuted,
            textSubtle = LightTextSubtle,
            success = Emerald500,
            successContainer = Emerald100,
            warning = Amber500,
            warningContainer = Amber100,
            danger = Crimson500,
            dangerContainer = Crimson100,
            info = Sky500,
            infoContainer = Sky100
        )
    }

    CompositionLocalProvider(LocalSejouraColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = SejouraTypography,
            shapes = SejouraShapes,
            content = content
        )
    }
}
