package id.ac.unimal.unimalone.design

import android.os.Build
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import id.ac.unimal.unimalone.domain.ThemeMode

// Quiet Swiss Campus Utility Palette (Linear / Things 3 / Readwise calibrated neutrals)
// Primary = pure high-contrast Carbon Ink; Secondary = surgical Unimal Emerald signal
private val LightColors = lightColorScheme(
    primary = Color(0xFF111113),             // Carbon ink buttons & active emphasis
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4F4F5),    // Quiet neutral well
    onPrimaryContainer = Color(0xFF111113),
    secondary = Color(0xFF0B6E4F),           // Surgical Unimal Emerald signal
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6F4EF),
    onSecondaryContainer = Color(0xFF06402E),
    tertiary = Color(0xFF9A6518),            // Quiet amber/bookmark accent
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBF1DF),
    onTertiaryContainer = Color(0xFF472C04),
    background = Color(0xFFFFFFFF),          // Pure crisp porcelain canvas
    onBackground = Color(0xFF09090B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF09090B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F8),
    surfaceContainer = Color(0xFFF4F4F5),
    surfaceContainerHigh = Color(0xFFEBEBEE),
    surfaceContainerHighest = Color(0xFFE4E4E7),
    outline = Color(0xFF71717A),
    outlineVariant = Color(0xFFEAEAEF),      // Whisper-thin hairline
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFAFAFA),             // Crisp chalk ink in dark mode
    onPrimary = Color(0xFF09090B),
    primaryContainer = Color(0xFF1C1C20),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFF34D399),           // Crisp emerald signal on dark carbon
    onSecondary = Color(0xFF042F21),
    secondaryContainer = Color(0xFF0C2E22),
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = Color(0xFFFBBF24),            // Warm bookmark amber
    onTertiary = Color(0xFF422006),
    tertiaryContainer = Color(0xFF362409),
    onTertiaryContainer = Color(0xFFFDE68A),
    background = Color(0xFF09090B),          // True deep carbon
    onBackground = Color(0xFFFAFAFA),
    surface = Color(0xFF09090B),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF18181B),
    onSurfaceVariant = Color(0xFFA1A1AA),
    surfaceContainerLowest = Color(0xFF09090B),
    surfaceContainerLow = Color(0xFF121215),
    surfaceContainer = Color(0xFF18181B),
    surfaceContainerHigh = Color(0xFF222226),
    surfaceContainerHighest = Color(0xFF2A2A2F),
    outline = Color(0xFF71717A),
    outlineVariant = Color(0xFF232329),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF3F1313),
    onErrorContainer = Color(0xFFFECACA)
)

private val AmoledColors = DarkColors.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0B0B0D),
    surfaceContainer = Color(0xFF121215),
    surfaceContainerHigh = Color(0xFF1A1A1E),
    surfaceContainerHighest = Color(0xFF232327),
    outlineVariant = Color(0xFF1F1F24)
)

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

private val LightSemantic = SemanticColors(
    success = Color(0xFF0B6E4F),
    successContainer = Color(0xFFE6F4EF),
    onSuccessContainer = Color(0xFF06402E),
    warning = Color(0xFF9A6518),
    warningContainer = Color(0xFFFBF1DF),
    onWarningContainer = Color(0xFF5A3908),
    infoBlue = Color(0xFF2563EB),
    infoBlueContainer = Color(0xFFEFF6FF),
    onInfoBlueContainer = Color(0xFF1E3A8A),
    neutralBadge = Color(0xFFF4F4F5),
    onNeutralBadge = Color(0xFF3F3F46),
    hairline = Color(0xFFEAEAEF)
)

private val DarkSemantic = SemanticColors(
    success = Color(0xFF34D399),
    successContainer = Color(0xFF0C2E22),
    onSuccessContainer = Color(0xFFA7F3D0),
    warning = Color(0xFFFBBF24),
    warningContainer = Color(0xFF362409),
    onWarningContainer = Color(0xFFFDE68A),
    infoBlue = Color(0xFF60A5FA),
    infoBlueContainer = Color(0xFF11213D),
    onInfoBlueContainer = Color(0xFFBFDBFE),
    neutralBadge = Color(0xFF18181B),
    onNeutralBadge = Color(0xFFD4D4D8),
    hairline = Color(0xFF232329)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemantic }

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

// Quiet natural sentence-case section label (replaces robotic ALL-CAPS mono spam)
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
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

object UnimalMotion {
    const val SpatialFastDamping = 0.88f
    const val SpatialDefaultDamping = 0.90f
    const val SpatialStiffness = 440f
    const val SpatialFastStiffness = 580f
    const val EnterDurationMs = 200
    const val ExitDurationMs = 150
}

@Composable
fun UnimalOneTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }

    val context = LocalContext.current
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val safeDensity = remember(density.density, density.fontScale) {
        Density(
            density = density.density,
            fontScale = density.fontScale.coerceIn(0.85f, 1.30f)
        )
    }
    val adaptiveTypography = remember(config.screenWidthDp) {
        buildAdaptiveTypography(config.screenWidthDp)
    }

    val colorScheme: ColorScheme = when {
        themeMode == ThemeMode.AMOLED -> AmoledColors
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        useDark -> DarkColors
        else -> LightColors
    }

    val semantic = if (useDark) DarkSemantic else LightSemantic

    CompositionLocalProvider(
        LocalSemanticColors provides semantic,
        LocalDensity provides safeDensity
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = adaptiveTypography,
            shapes = UnimalShapes,
            content = content
        )
    }
}
