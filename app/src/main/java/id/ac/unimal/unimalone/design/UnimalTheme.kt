/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.design

/**
 * Palet warna adaptif light/dark, semantic tokens, tipografi, dan preset motion buat identitas visual app biar keliatan segar gak kayak template generik.
 */

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.R
import id.ac.unimal.unimalone.domain.ColorPalette
import id.ac.unimal.unimalone.domain.ThemeMode

@Immutable
data class SemanticColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val infoBlue: Color,
    val infoBlueContainer: Color,
    val onInfoBlueContainer: Color,
    val neutralBadge: Color,
    val onNeutralBadge: Color,
    val hairline: Color
)

@Immutable
private data class PaletteAccentTokens(
    val lightPrimary: Color,
    val lightOnPrimary: Color,
    val lightPrimaryContainer: Color,
    val lightOnPrimaryContainer: Color,
    val lightSecondary: Color,
    val lightOnSecondary: Color,
    val lightSecondaryContainer: Color,
    val lightOnSecondaryContainer: Color,
    val lightTertiary: Color,
    val lightOnTertiary: Color,
    val lightTertiaryContainer: Color,
    val lightOnTertiaryContainer: Color,
    val darkPrimary: Color,
    val darkOnPrimary: Color,
    val darkPrimaryContainer: Color,
    val darkOnPrimaryContainer: Color,
    val darkSecondary: Color,
    val darkOnSecondary: Color,
    val darkSecondaryContainer: Color,
    val darkOnSecondaryContainer: Color,
    val darkTertiary: Color,
    val darkOnTertiary: Color,
    val darkTertiaryContainer: Color,
    val darkOnTertiaryContainer: Color,
    val lightBgTint: Color,
    val lightSurfaceLow: Color,
    val lightSurface: Color,
    val lightSurfaceHigh: Color,
    val lightSurfaceHighest: Color,
    val lightHairline: Color,
    val darkBgTint: Color,
    val darkSurfaceLow: Color,
    val darkSurface: Color,
    val darkSurfaceHigh: Color,
    val darkSurfaceHighest: Color,
    val darkHairline: Color,
    val swatch: Color
)

val QuietCarbonInk = Color(0xFF111113)
val UnimalEmeraldBrand = Color(0xFF0B6E4F)

private val QuietLightCanvas = Color(0xFFFFFFFF)
private val QuietLightWell = Color(0xFFF4F4F5)
private val QuietLightWellHigh = Color(0xFFEAEAEF)
private val QuietLightWellHighest = Color(0xFFE0E0E6)
private val QuietLightHairline = Color(0xFFEAEAEF)
private val QuietLightInk = QuietCarbonInk
private val QuietLightSecondary = Color(0xFF52525B)
private val QuietLightMuted = Color(0xFF61616A) // 6.13:1 on white, 5.58:1 on #F4F4F5, 5.11:1 on #EAEAEF, 4.66:1 on #E0E0E6

private val QuietDarkCanvas = Color(0xFF09090B)
private val QuietDarkWell = Color(0xFF141417)
private val QuietDarkWellHigh = Color(0xFF232329)
private val QuietDarkWellHighest = Color(0xFF2C2C34)
private val QuietDarkHairline = Color(0xFF232329)
private val QuietDarkInk = Color(0xFFFAFAFA)
private val QuietDarkSecondary = Color(0xFFA1A1AA)
private val QuietDarkMuted = Color(0xFF8E8E98) // 6.08:1 on #09090B, 5.67:1 on #141417 (WCAG AA pass)

private val QuietAmoledCanvas = Color(0xFF000000)
private val QuietAmoledWell = Color(0xFF0E0E11)
private val QuietAmoledElevated = Color(0xFF16161A)
private val QuietAmoledHairline = Color(0xFF222227)

private val PaletteMap: Map<ColorPalette, PaletteAccentTokens> = mapOf(
    ColorPalette.EMERALD to PaletteAccentTokens(
        lightPrimary = QuietLightInk,
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = QuietLightWell,
        lightOnPrimaryContainer = QuietLightInk,
        lightSecondary = Color(0xFF0B6E4F),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFE6F4EF),
        lightOnSecondaryContainer = Color(0xFF06402E),
        lightTertiary = Color(0xFF9A6700),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFFBF1DF),
        lightOnTertiaryContainer = Color(0xFF5A3908),
        darkPrimary = QuietDarkInk,
        darkOnPrimary = QuietDarkCanvas,
        darkPrimaryContainer = QuietDarkWellHigh,
        darkOnPrimaryContainer = QuietDarkInk,
        darkSecondary = Color(0xFF34D399),
        darkOnSecondary = QuietDarkCanvas,
        darkSecondaryContainer = Color(0xFF0C2E22),
        darkOnSecondaryContainer = Color(0xFFA7F3D0),
        darkTertiary = Color(0xFFFBBF24),
        darkOnTertiary = QuietDarkCanvas,
        darkTertiaryContainer = Color(0xFF362409),
        darkOnTertiaryContainer = Color(0xFFFDE68A),
        lightBgTint = QuietLightCanvas,
        lightSurfaceLow = QuietLightWell,
        lightSurface = QuietLightWell,
        lightSurfaceHigh = QuietLightWellHigh,
        lightSurfaceHighest = QuietLightWellHighest,
        lightHairline = QuietLightHairline,
        darkBgTint = QuietDarkCanvas,
        darkSurfaceLow = QuietDarkWell,
        darkSurface = QuietDarkWell,
        darkSurfaceHigh = QuietDarkWellHigh,
        darkSurfaceHighest = QuietDarkWellHighest,
        darkHairline = QuietDarkHairline,
        swatch = Color(0xFF0B6E4F)
    ),
    ColorPalette.OCEAN to PaletteAccentTokens(
        lightPrimary = Color(0xFF0C4A6E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFD7ECFA),
        lightOnPrimaryContainer = Color(0xFF082F49),
        lightSecondary = Color(0xFF0369A1), // 5.93:1 on white, 5.40:1 on #F4F4F5
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFE0F2FE),
        lightOnSecondaryContainer = Color(0xFF075985),
        lightTertiary = Color(0xFF0F766E),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFCCFBF1),
        lightOnTertiaryContainer = Color(0xFF134E4A),
        darkPrimary = Color(0xFF7DD3FC),
        darkOnPrimary = Color(0xFF082F49),
        darkPrimaryContainer = Color(0xFF0F3650),
        darkOnPrimaryContainer = Color(0xFFE0F2FE),
        darkSecondary = Color(0xFF38BDF8),
        darkOnSecondary = Color(0xFF062C42),
        darkSecondaryContainer = Color(0xFF0E2F44),
        darkOnSecondaryContainer = Color(0xFFBAE6FD),
        darkTertiary = Color(0xFF2DD4BF),
        darkOnTertiary = Color(0xFF042F2E),
        darkTertiaryContainer = Color(0xFF0B3534),
        darkOnTertiaryContainer = Color(0xFF99F6E4),
        lightBgTint = Color(0xFFF8FBFD),
        lightSurfaceLow = Color(0xFFF0F5F9),
        lightSurface = Color(0xFFE7EFF5),
        lightSurfaceHigh = Color(0xFFDDE7EF),
        lightSurfaceHighest = Color(0xFFD1DFE9),
        lightHairline = Color(0xFFDCE5EC),
        darkBgTint = Color(0xFF090F14),
        darkSurfaceLow = Color(0xFF101920),
        darkSurface = Color(0xFF16212A),
        darkSurfaceHigh = Color(0xFF1F2D38),
        darkSurfaceHighest = Color(0xFF273744),
        darkHairline = Color(0xFF22303B),
        swatch = Color(0xFF0369A1)
    ),
    ColorPalette.INDIGO to PaletteAccentTokens(
        lightPrimary = Color(0xFF3730A3),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFE0E7FF),
        lightOnPrimaryContainer = Color(0xFF1E1B4B),
        lightSecondary = Color(0xFF4F46E5),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFEEF2FF),
        lightOnSecondaryContainer = Color(0xFF312E81),
        lightTertiary = Color(0xFF7C3AED),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFF3E8FF),
        lightOnTertiaryContainer = Color(0xFF4C1D95),
        darkPrimary = Color(0xFFA5B4FC),
        darkOnPrimary = Color(0xFF1E1B4B),
        darkPrimaryContainer = Color(0xFF27245B),
        darkOnPrimaryContainer = Color(0xFFE0E7FF),
        darkSecondary = Color(0xFF818CF8),
        darkOnSecondary = Color(0xFF1A1745),
        darkSecondaryContainer = Color(0xFF232152),
        darkOnSecondaryContainer = Color(0xFFC7D2FE),
        darkTertiary = Color(0xFFC4B5FD),
        darkOnTertiary = Color(0xFF2E1065),
        darkTertiaryContainer = Color(0xFF311E59),
        darkOnTertiaryContainer = Color(0xFFEDE9FE),
        lightBgTint = Color(0xFFFAFAFD),
        lightSurfaceLow = Color(0xFFF3F3FA),
        lightSurface = Color(0xFFECECF6),
        lightSurfaceHigh = Color(0xFFE3E3F0),
        lightSurfaceHighest = Color(0xFFD9D9EA),
        lightHairline = Color(0xFFE1E1EE),
        darkBgTint = Color(0xFF0C0C14),
        darkSurfaceLow = Color(0xFF13131E),
        darkSurface = Color(0xFF1A1A28),
        darkSurfaceHigh = Color(0xFF242436),
        darkSurfaceHighest = Color(0xFF2E2E44),
        darkHairline = Color(0xFF272739),
        swatch = Color(0xFF4F46E5)
    ),
    ColorPalette.CRIMSON to PaletteAccentTokens(
        lightPrimary = Color(0xFF881337),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFFE4E6),
        lightOnPrimaryContainer = Color(0xFF4C0519),
        lightSecondary = Color(0xFFBE123C),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFFFF1F2),
        lightOnSecondaryContainer = Color(0xFF881337),
        lightTertiary = Color(0xFFB45309),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFFEF3C7),
        lightOnTertiaryContainer = Color(0xFF78350F),
        darkPrimary = Color(0xFFFDA4AF),
        darkOnPrimary = Color(0xFF4C0519),
        darkPrimaryContainer = Color(0xFF4C1425),
        darkOnPrimaryContainer = Color(0xFFFFE4E6),
        darkSecondary = Color(0xFFFB7185),
        darkOnSecondary = Color(0xFF420616),
        darkSecondaryContainer = Color(0xFF431322),
        darkOnSecondaryContainer = Color(0xFFFECDD3),
        darkTertiary = Color(0xFFFCD34D),
        darkOnTertiary = Color(0xFF451A03),
        darkTertiaryContainer = Color(0xFF3A240B),
        darkOnTertiaryContainer = Color(0xFFFEF3C7),
        lightBgTint = Color(0xFFFCFAFA),
        lightSurfaceLow = Color(0xFFF7F2F3),
        lightSurface = Color(0xFFF1EAEB),
        lightSurfaceHigh = Color(0xFFE9DFE1),
        lightSurfaceHighest = Color(0xFFE0D4D7),
        lightHairline = Color(0xFFE8DFE1),
        darkBgTint = Color(0xFF120B0D),
        darkSurfaceLow = Color(0xFF1B1215),
        darkSurface = Color(0xFF23181C),
        darkSurfaceHigh = Color(0xFF2D2024),
        darkSurfaceHighest = Color(0xFF38282D),
        darkHairline = Color(0xFF312227),
        swatch = Color(0xFFBE123C)
    ),
    ColorPalette.AMBER to PaletteAccentTokens(
        lightPrimary = Color(0xFF92400E),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFFEF3C7),
        lightOnPrimaryContainer = Color(0xFF451A03),
        lightSecondary = Color(0xFFB45309),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFFFFBEB),
        lightOnSecondaryContainer = Color(0xFF78350F),
        lightTertiary = Color(0xFF0F766E),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFCCFBF1),
        lightOnTertiaryContainer = Color(0xFF115E59),
        darkPrimary = Color(0xFFFCD34D),
        darkOnPrimary = Color(0xFF3B1F04),
        darkPrimaryContainer = Color(0xFF452C0A),
        darkOnPrimaryContainer = Color(0xFFFEF3C7),
        darkSecondary = Color(0xFFFBBF24),
        darkOnSecondary = Color(0xFF3A1F03),
        darkSecondaryContainer = Color(0xFF3A250A),
        darkOnSecondaryContainer = Color(0xFFFDE68A),
        darkTertiary = Color(0xFF5EEAD4),
        darkOnTertiary = Color(0xFF042F2E),
        darkTertiaryContainer = Color(0xFF0E3533),
        darkOnTertiaryContainer = Color(0xFFCCFBF1),
        lightBgTint = Color(0xFFFCFBF8),
        lightSurfaceLow = Color(0xFFF6F3ED),
        lightSurface = Color(0xFFEFEBE2),
        lightSurfaceHigh = Color(0xFFE7E1D6),
        lightSurfaceHighest = Color(0xFFDDD5C8),
        lightHairline = Color(0xFFE6E0D5),
        darkBgTint = Color(0xFF110E09),
        darkSurfaceLow = Color(0xFF1A150F),
        darkSurface = Color(0xFF221C14),
        darkSurfaceHigh = Color(0xFF2C251B),
        darkSurfaceHighest = Color(0xFF372E22),
        darkHairline = Color(0xFF30281D),
        swatch = Color(0xFFB45309)
    ),
    ColorPalette.SAGE to PaletteAccentTokens(
        lightPrimary = Color(0xFF344E41),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFDDE8DF),
        lightOnPrimaryContainer = Color(0xFF17271F),
        lightSecondary = Color(0xFF466945), // 6.24:1 on white, 5.67:1 on #F4F4F5
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFE9F0E6),
        lightOnSecondaryContainer = Color(0xFF263B27),
        lightTertiary = Color(0xFF9C6644),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFF6EBE3),
        lightOnTertiaryContainer = Color(0xFF472B19),
        darkPrimary = Color(0xFFA3C9A8),
        darkOnPrimary = Color(0xFF15261B),
        darkPrimaryContainer = Color(0xFF243B2C),
        darkOnPrimaryContainer = Color(0xFFDDEEE0),
        darkSecondary = Color(0xFF84A98C),
        darkOnSecondary = Color(0xFF15241A),
        darkSecondaryContainer = Color(0xFF1F3025),
        darkOnSecondaryContainer = Color(0xFFCDE2D2),
        darkTertiary = Color(0xFFDDB892),
        darkOnTertiary = Color(0xFF3B2311),
        darkTertiaryContainer = Color(0xFF3A291C),
        darkOnTertiaryContainer = Color(0xFFF5DFC8),
        lightBgTint = Color(0xFFF9FAF7),
        lightSurfaceLow = Color(0xFFF1F4EE),
        lightSurface = Color(0xFFE9EEE5),
        lightSurfaceHigh = Color(0xFFDFE6DB),
        lightSurfaceHighest = Color(0xFFD5DDD0),
        lightHairline = Color(0xFFDCE2D8),
        darkBgTint = Color(0xFF0D110E),
        darkSurfaceLow = Color(0xFF141A15),
        darkSurface = Color(0xFF1B231C),
        darkSurfaceHigh = Color(0xFF242E25),
        darkSurfaceHighest = Color(0xFF2E3A2F),
        darkHairline = Color(0xFF273228),
        swatch = Color(0xFF466945)
    ),
    ColorPalette.PLUM to PaletteAccentTokens(
        lightPrimary = Color(0xFF6B21A8),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFF3E8FF),
        lightOnPrimaryContainer = Color(0xFF3B0764),
        lightSecondary = Color(0xFF9333EA),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFF5ECFE),
        lightOnSecondaryContainer = Color(0xFF581C87),
        lightTertiary = Color(0xFFBE185D),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFFCE7F3),
        lightOnTertiaryContainer = Color(0xFF701A3B),
        darkPrimary = Color(0xFFD8B4FE),
        darkOnPrimary = Color(0xFF3B0764),
        darkPrimaryContainer = Color(0xFF431863),
        darkOnPrimaryContainer = Color(0xFFF3E8FF),
        darkSecondary = Color(0xFFC084FC),
        darkOnSecondary = Color(0xFF330A57),
        darkSecondaryContainer = Color(0xFF361452),
        darkOnSecondaryContainer = Color(0xFFE9D5FF),
        darkTertiary = Color(0xFFF472B6),
        darkOnTertiary = Color(0xFF4A0D27),
        darkTertiaryContainer = Color(0xFF43152C),
        darkOnTertiaryContainer = Color(0xFFFCE7F3),
        lightBgTint = Color(0xFFFBFAFD),
        lightSurfaceLow = Color(0xFFF5F1FA),
        lightSurface = Color(0xFFEEE8F6),
        lightSurfaceHigh = Color(0xFFE5DDF0),
        lightSurfaceHighest = Color(0xFFDBD0EA),
        lightHairline = Color(0xFFE4DCEE),
        darkBgTint = Color(0xFF100B14),
        darkSurfaceLow = Color(0xFF17111D),
        darkSurface = Color(0xFF1F1727),
        darkSurfaceHigh = Color(0xFF281F32),
        darkSurfaceHighest = Color(0xFF32273E),
        darkHairline = Color(0xFF2B2136),
        swatch = Color(0xFF7E22CE)
    ),
    ColorPalette.SLATE to PaletteAccentTokens(
        lightPrimary = Color(0xFF111113),
        lightOnPrimary = Color(0xFFFFFFFF),
        lightPrimaryContainer = Color(0xFFF0F0F3),
        lightOnPrimaryContainer = Color(0xFF111113),
        lightSecondary = Color(0xFF3F3F46),
        lightOnSecondary = Color(0xFFFFFFFF),
        lightSecondaryContainer = Color(0xFFF4F4F5),
        lightOnSecondaryContainer = Color(0xFF18181B),
        lightTertiary = Color(0xFF0B6E4F),
        lightOnTertiary = Color(0xFFFFFFFF),
        lightTertiaryContainer = Color(0xFFE6F4EF),
        lightOnTertiaryContainer = Color(0xFF06402E),
        darkPrimary = Color(0xFFFAFAFA),
        darkOnPrimary = Color(0xFF09090B),
        darkPrimaryContainer = Color(0xFF1F1F24),
        darkOnPrimaryContainer = Color(0xFFFAFAFA),
        darkSecondary = Color(0xFFD4D4D8),
        darkOnSecondary = Color(0xFF18181B),
        darkSecondaryContainer = Color(0xFF27272A),
        darkOnSecondaryContainer = Color(0xFFF4F4F5),
        darkTertiary = Color(0xFF34D399),
        darkOnTertiary = Color(0xFF042F21),
        darkTertiaryContainer = Color(0xFF0C2E22),
        darkOnTertiaryContainer = Color(0xFFA7F3D0),
        lightBgTint = Color(0xFFFFFFFF),
        lightSurfaceLow = Color(0xFFF7F7F8),
        lightSurface = Color(0xFFF1F1F4),
        lightSurfaceHigh = Color(0xFFE9E9EE),
        lightSurfaceHighest = Color(0xFFE1E1E7),
        lightHairline = Color(0xFFEAEAEF),
        darkBgTint = Color(0xFF09090B),
        darkSurfaceLow = Color(0xFF121215),
        darkSurface = Color(0xFF18181B),
        darkSurfaceHigh = Color(0xFF222226),
        darkSurfaceHighest = Color(0xFF2A2A2F),
        darkHairline = Color(0xFF232329),
        swatch = Color(0xFF3F3F46)
    )
)

fun paletteSwatchColor(palette: ColorPalette): Color {
    return PaletteMap[palette]?.swatch ?: Color(0xFF0B6E4F)
}

fun paletteSecondarySwatchColor(palette: ColorPalette): Color {
    return PaletteMap[palette]?.lightTertiary ?: Color(0xFF9A6518)
}

/**
 * R-10 palette rule: [PaletteAccentTokens] fully drives primary/secondary/tertiary,
 * background/surface containers, and outlineVariant for its palette. EMERALD tokens
 * intentionally equal the Quiet constants, so the default look is unchanged.
 * Status semantics (success/warning/info/error) stay palette-independent so meaning
 * never changes hue family across palettes; the hairline follows outlineVariant.
 * `onBackground`/`onSurface` reuse the palette's on-primary-container ink (validated
 * by the contrast gate test); `onSurfaceVariant`/`outline` stay neutral Quiet grays.
 * Exposed internal for the R-10 contrast gate test.
 */
internal fun paletteColorScheme(
    palette: ColorPalette,
    dark: Boolean,
    amoled: Boolean = false,
    highContrast: Boolean = false
): ColorScheme {
    val tokens = PaletteMap[palette] ?: PaletteMap.getValue(ColorPalette.EMERALD)
    return if (dark) buildDarkScheme(tokens, amoled, highContrast) else buildLightScheme(tokens, highContrast)
}

private fun buildLightScheme(tokens: PaletteAccentTokens, highContrast: Boolean = false): ColorScheme = lightColorScheme(
    primary = tokens.lightPrimary,
    onPrimary = tokens.lightOnPrimary,
    primaryContainer = tokens.lightPrimaryContainer,
    onPrimaryContainer = tokens.lightOnPrimaryContainer,
    secondary = tokens.lightSecondary,
    onSecondary = tokens.lightOnSecondary,
    secondaryContainer = tokens.lightSecondaryContainer,
    onSecondaryContainer = tokens.lightOnSecondaryContainer,
    tertiary = tokens.lightTertiary,
    onTertiary = tokens.lightOnTertiary,
    tertiaryContainer = tokens.lightTertiaryContainer,
    onTertiaryContainer = tokens.lightOnTertiaryContainer,
    background = tokens.lightBgTint,
    onBackground = tokens.lightOnPrimaryContainer,
    surface = tokens.lightBgTint,
    onSurface = tokens.lightOnPrimaryContainer,
    surfaceVariant = tokens.lightSurfaceLow,
    onSurfaceVariant = QuietLightSecondary,
    surfaceContainerLowest = tokens.lightBgTint,
    surfaceContainerLow = tokens.lightSurfaceLow,
    surfaceContainer = tokens.lightSurface,
    surfaceContainerHigh = tokens.lightSurfaceHigh,
    surfaceContainerHighest = tokens.lightSurfaceHighest,
    outline = QuietLightMuted,
    outlineVariant = if (highContrast) QuietLightMuted else tokens.lightHairline,
    error = Color(0xFFB42318),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE4E2),
    onErrorContainer = Color(0xFF7A271A)
)

private fun buildDarkScheme(
    tokens: PaletteAccentTokens,
    amoled: Boolean,
    highContrast: Boolean = false
): ColorScheme = darkColorScheme(
    primary = tokens.darkPrimary,
    onPrimary = tokens.darkOnPrimary,
    primaryContainer = if (amoled) QuietAmoledElevated else tokens.darkPrimaryContainer,
    onPrimaryContainer = tokens.darkOnPrimaryContainer,
    secondary = tokens.darkSecondary,
    onSecondary = tokens.darkOnSecondary,
    secondaryContainer = tokens.darkSecondaryContainer,
    onSecondaryContainer = tokens.darkOnSecondaryContainer,
    tertiary = tokens.darkTertiary,
    onTertiary = tokens.darkOnTertiary,
    tertiaryContainer = tokens.darkTertiaryContainer,
    onTertiaryContainer = tokens.darkOnTertiaryContainer,
    background = if (amoled) QuietAmoledCanvas else tokens.darkBgTint,
    onBackground = tokens.darkOnPrimaryContainer,
    surface = if (amoled) QuietAmoledCanvas else tokens.darkBgTint,
    onSurface = tokens.darkOnPrimaryContainer,
    surfaceVariant = if (amoled) QuietAmoledWell else tokens.darkSurfaceLow,
    onSurfaceVariant = QuietDarkSecondary,
    surfaceContainerLowest = if (amoled) QuietAmoledCanvas else tokens.darkBgTint,
    surfaceContainerLow = if (amoled) QuietAmoledWell else tokens.darkSurfaceLow,
    surfaceContainer = if (amoled) QuietAmoledWell else tokens.darkSurface,
    surfaceContainerHigh = if (amoled) QuietAmoledElevated else tokens.darkSurfaceHigh,
    surfaceContainerHighest = if (amoled) QuietAmoledHairline else tokens.darkSurfaceHighest,
    outline = QuietDarkMuted,
    outlineVariant = if (amoled) QuietAmoledHairline else if (highContrast) QuietDarkMuted else tokens.darkHairline,
    error = Color(0xFFF87171),
    onError = QuietDarkCanvas,
    errorContainer = Color(0xFF3F1313),
    onErrorContainer = Color(0xFFFECACA)
)

private val DefaultLightSemantic = SemanticColors(
    success = Color(0xFF0B6E4F),
    successContainer = Color(0xFFE6F4EF),
    onSuccessContainer = Color(0xFF06402E),
    warning = Color(0xFF9A6700),
    warningContainer = Color(0xFFFBF1DF),
    onWarningContainer = Color(0xFF5A3908),
    infoBlue = Color(0xFF2563EB),
    infoBlueContainer = Color(0xFFEFF6FF),
    onInfoBlueContainer = Color(0xFF1E3A8A),
    neutralBadge = QuietLightWell,
    onNeutralBadge = QuietLightSecondary,
    hairline = QuietLightHairline
)

private fun buildSemanticColors(
    colorScheme: ColorScheme,
    useDark: Boolean,
    amoled: Boolean,
    highContrast: Boolean = false
): SemanticColors {
    return if (useDark) {
        SemanticColors(
            success = Color(0xFF34D399),
            successContainer = Color(0xFF0C2E22),
            onSuccessContainer = Color(0xFFA7F3D0),
            warning = Color(0xFFFBBF24),
            warningContainer = Color(0xFF362409),
            onWarningContainer = Color(0xFFFDE68A),
            infoBlue = Color(0xFF60A5FA),
            infoBlueContainer = Color(0xFF11213D),
            onInfoBlueContainer = Color(0xFFBFDBFE),
            neutralBadge = if (amoled) QuietAmoledWell else QuietDarkWell,
            onNeutralBadge = QuietDarkSecondary,
            hairline = if (highContrast) QuietDarkMuted else if (amoled) QuietAmoledHairline else QuietDarkHairline
        )
    } else {
        SemanticColors(
            success = Color(0xFF0B6E4F),
            successContainer = Color(0xFFE6F4EF),
            onSuccessContainer = Color(0xFF06402E),
            warning = Color(0xFF9A6700),
            warningContainer = Color(0xFFFBF1DF),
            onWarningContainer = Color(0xFF5A3908),
            infoBlue = Color(0xFF2563EB),
            infoBlueContainer = Color(0xFFEFF6FF),
            onInfoBlueContainer = Color(0xFF1E3A8A),
            neutralBadge = QuietLightWell,
            onNeutralBadge = QuietLightSecondary,
            hairline = if (highContrast) QuietLightMuted else QuietLightHairline
        )
    }
}

val LocalSemanticColors = staticCompositionLocalOf { DefaultLightSemantic }

/** True when the system animator duration scale is 0 (user disabled animations). */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * F22: locale aplikasi mengikuti `settings.language` (konfigurasi
 * terlokalisasi). Helper format statistik membaca locale dari sini agar
 * desimal ID konsisten (koma). Default US untuk pemanggil non-UI/ekspor.
 */
val LocalAppLocale = staticCompositionLocalOf { Locale.US }

val LoraFontFamily = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold)
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold)
)

val TabularNumericStyle = TextStyle(
    fontFeatureSettings = "tnum"
)

val OverlineStyle = TextStyle(
    fontFamily = PlusJakartaSansFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.5.sp,
    lineHeight = 16.sp,
    letterSpacing = (-0.05).sp
)

private fun buildAdaptiveTypography(screenWidthDp: Int): Typography {
    val isNarrow = screenWidthDp < 360
    val isWide = screenWidthDp >= 600
    return Typography(
        displaySmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = when {
                isNarrow -> 27.sp
                isWide -> 34.sp
                else -> 31.sp
            },
            lineHeight = when {
                isNarrow -> 32.sp
                isWide -> 40.sp
                else -> 36.sp
            },
            letterSpacing = (-0.8).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = when {
                isNarrow -> 22.sp
                isWide -> 26.sp
                else -> 24.sp
            },
            lineHeight = when {
                isNarrow -> 28.sp
                isWide -> 32.sp
                else -> 30.sp
            },
            letterSpacing = (-0.5).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isNarrow) 19.sp else 20.sp,
            lineHeight = if (isNarrow) 24.sp else 26.sp,
            letterSpacing = (-0.35).sp
        ),
        titleLarge = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isNarrow) 16.5.sp else 17.5.sp,
            lineHeight = 23.sp,
            letterSpacing = (-0.25).sp
        ),
        titleMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.15).sp
        ),
        titleSmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            letterSpacing = (-0.1).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isNarrow) 14.sp else 15.sp,
            lineHeight = if (isNarrow) 21.sp else 23.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = if (isNarrow) 13.5.sp else 14.sp,
            lineHeight = if (isNarrow) 19.sp else 20.sp
        ),
        bodySmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.5.sp,
            lineHeight = 17.sp
        ),
        labelLarge = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isNarrow) 12.5.sp else 13.sp,
            lineHeight = 17.sp,
            letterSpacing = (-0.05).sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            fontFeatureSettings = "tnum"
        )
    )
}

private val UnimalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(12.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

/**
 * G4: radius resmi tambahan di luar slot Shapes (skala resmi kini
 * 6/8/10/12/14/16/20/24dp). Nilai identik dengan literal yang digantikan
 * kolektif di seluruh UI (tanpa perubahan piksel pada migrasi 14/16/24);
 * nilai ganjil 7/9/18/22dp dipetakan ke token terdekat (<=2dp).
 * Satu-satunya literal tersisa yang disengaja: geometri puncak bar chart 2dp.
 */
object UnimalRadii {
    /** Kartu padat / kontainer kecil. */
    val dense = RoundedCornerShape(14.dp)

    /** Kartu konten utama. */
    val card = RoundedCornerShape(16.dp)

    /** Dialog & sheet. */
    val dialog = RoundedCornerShape(24.dp)
}

object UnimalMotion {
    const val SpatialFastDamping = 0.96f
    const val SpatialDefaultDamping = 1.0f
    const val SpatialStiffness = 500f
    const val SpatialFastStiffness = 650f
    const val EnterDurationMs = 190
    const val ExitDurationMs = 150
}

/**
 * Clamp fontScale (0.85..1.30) strictly for tight chrome (nav bar/rail, segmented controls, badges).
 * Body and reading content stay unclamped so accessibility scaling works naturally.
 */
@Composable
fun ClampedChromeDensity(content: @Composable () -> Unit) {
    val density = LocalDensity.current
    val safeDensity = remember(density.density, density.fontScale) {
        Density(
            density = density.density,
            fontScale = density.fontScale.coerceIn(0.85f, 1.30f)
        )
    }
    CompositionLocalProvider(LocalDensity provides safeDensity, content = content)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun UnimalOneTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: ColorPalette = ColorPalette.EMERALD,
    dynamicColor: Boolean = false,
    highContrast: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val useAmoled = themeMode == ThemeMode.AMOLED

    val context = LocalContext.current
    val view = LocalView.current
    val config = LocalConfiguration.current
    val adaptiveTypography = remember(config.screenWidthDp) {
        buildAdaptiveTypography(config.screenWidthDp)
    }

    val paletteTokens = remember(colorPalette) {
        PaletteMap[colorPalette] ?: PaletteMap.getValue(ColorPalette.EMERALD)
    }

    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f) == 0f
    }

    val colorScheme: ColorScheme = remember(themeMode, colorPalette, dynamicColor, highContrast, useDark, useAmoled, context) {
        val dynamicBase = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }.getOrNull()
        } else {
            null
        }
        when {
            dynamicBase != null && useAmoled -> dynamicBase.copy(
                background = QuietAmoledCanvas,
                surface = QuietAmoledCanvas,
                surfaceContainerLowest = QuietAmoledCanvas,
                surfaceContainerLow = QuietAmoledWell,
                surfaceContainer = QuietAmoledWell,
                surfaceContainerHigh = QuietAmoledElevated,
                surfaceContainerHighest = QuietAmoledHairline,
                outlineVariant = if (highContrast) dynamicBase.outline else QuietAmoledHairline
            )
            dynamicBase != null -> if (highContrast) dynamicBase.copy(outlineVariant = dynamicBase.outline) else dynamicBase
            useDark -> buildDarkScheme(paletteTokens, amoled = useAmoled, highContrast = highContrast)
            else -> buildLightScheme(paletteTokens, highContrast = highContrast)
        }
    }

    val semantic = remember(colorScheme, useDark, useAmoled, highContrast) {
        buildSemanticColors(colorScheme, useDark, useAmoled, highContrast)
    }

    if (!view.isInEditMode) {
        SideEffect {
            val window = context.findActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !useDark
            controller.isAppearanceLightNavigationBars = !useDark
        }
    }

    val appLocale = LocalConfiguration.current.locales.takeIf { !it.isEmpty }?.get(0) ?: Locale.US

    CompositionLocalProvider(
        LocalSemanticColors provides semantic,
        LocalReducedMotion provides reducedMotion,
        LocalAppLocale provides appLocale
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = adaptiveTypography,
            shapes = UnimalShapes,
            content = content
        )
    }
}
