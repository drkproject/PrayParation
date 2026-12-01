package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.example.model.AppLanguage
import com.example.model.AppThemeMode
import com.example.ui.LocalAppStrings
import com.example.ui.stringsFor

@Immutable
data class PrayExtendedColors(
    val isDark: Boolean,
    val sageCard: Color,
    val sandCard: Color,
    val roseCard: Color,
    val goldAccent: Color,
    val ornamentStroke: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val moonSkyStart: Color,
    val moonSkyEnd: Color,
    val tableRowHighlight: Color,
    val subtleDivider: Color,
)

private val PastelExtendedColors = PrayExtendedColors(
    isDark = false,
    sageCard = PastelSageContainer,
    sandCard = PastelSandContainer,
    roseCard = PastelRoseContainer,
    goldAccent = PastelGoldAccent,
    ornamentStroke = Color(0xFFD6C3A5),
    heroStart = PastelHeroGradientStart,
    heroEnd = PastelHeroGradientEnd,
    moonSkyStart = PastelSkyMoonBgStart,
    moonSkyEnd = PastelSkyMoonBgEnd,
    tableRowHighlight = Color(0xFFDCECE5),
    subtleDivider = PastelBorder,
)

private val DarkExtendedColors = PrayExtendedColors(
    isDark = true,
    sageCard = DarkSageContainer,
    sandCard = DarkSandContainer,
    roseCard = DarkRoseContainer,
    goldAccent = DarkGoldAccent,
    ornamentStroke = Color(0xFF4B4736),
    heroStart = DarkHeroGradientStart,
    heroEnd = DarkHeroGradientEnd,
    moonSkyStart = DarkSkyMoonBgStart,
    moonSkyEnd = DarkSkyMoonBgEnd,
    tableRowHighlight = Color(0xFF21423C),
    subtleDivider = DarkBorder,
)

val LocalPrayColors = staticCompositionLocalOf { PastelExtendedColors }

private val PastelColorScheme = lightColorScheme(
    primary = PastelPrimary,
    onPrimary = PastelOnPrimary,
    primaryContainer = PastelSageContainer,
    onPrimaryContainer = PastelTextPrimary,
    secondary = PastelSecondary,
    onSecondary = PastelOnSecondary,
    secondaryContainer = PastelSandContainer,
    onSecondaryContainer = PastelTextPrimary,
    tertiary = PastelTertiary,
    tertiaryContainer = PastelRoseContainer,
    background = PastelBackground,
    onBackground = PastelTextPrimary,
    surface = PastelSurface,
    onSurface = PastelTextPrimary,
    surfaceVariant = PastelSurfaceVariant,
    onSurfaceVariant = PastelTextSecondary,
    outline = PastelBorder,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = DarkTextPrimary,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSandContainer,
    onSecondaryContainer = DarkTextPrimary,
    tertiary = DarkTertiary,
    tertiaryContainer = DarkRoseContainer,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorder,
)

@Composable
fun PrayParationTheme(
    themeMode: AppThemeMode = AppThemeMode.PASTEL,
    language: AppLanguage = AppLanguage.INDONESIAN,
    content: @Composable () -> Unit,
) {
    val isDark = themeMode == AppThemeMode.DARK
    val colorScheme = if (isDark) DarkColorScheme else PastelColorScheme
    val extendedColors = if (isDark) DarkExtendedColors else PastelExtendedColors
    val strings = stringsFor(language)

    androidx.compose.runtime.CompositionLocalProvider(
        LocalPrayColors provides extendedColors,
        LocalAppStrings provides strings,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
