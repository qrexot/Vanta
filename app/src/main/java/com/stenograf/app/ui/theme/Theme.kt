package com.stenograf.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.stenograf.app.R
import com.stenograf.app.data.prefs.ThemeMode

// One variable font keeps Cyrillic and Latin headings on the same baseline.
@OptIn(ExperimentalTextApi::class)
private val VantaSansFontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            R.font.manrope, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
        )
    }
)

val VantaSerifFontFamily = FontFamily(
    Font(R.font.ibm_plex_serif_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_serif_semibold, FontWeight.SemiBold)
)

@Immutable
data class StenografColors(
    val isDark: Boolean,
    val bg: Color,
    val surfaceRecessed: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val liveRed: Color,
    val liveRedSoft: Color,
    val destructive: Color,
    val destructiveSoft: Color,
    val onDestructive: Color,
    val warning: Color,
    val warningSoft: Color,
    val onWarning: Color,
    val success: Color,
    val successSoft: Color,
    val highlightWord: Color
)

private val DarkPalette = StenografColors(
    isDark = true,
    bg = Color(0xFF101212),
    surfaceRecessed = Color(0xFF0B0D0D),
    surface = Color(0xFF1A1D1D),
    surfaceElevated = Color(0xFF222625),
    surfaceHighlight = Color(0xFF2B302F),
    border = Color(0xFF2C3130),
    borderStrong = Color(0xFF414A47),
    textPrimary = Color(0xFFF3F6F4),
    textSecondary = Color(0xFFB6BFBC),
    textMuted = Color(0xFF929F9B),
    accent = Color(0xFF79E2BA),
    onAccent = Color(0xFF09291F),
    accentSoft = Color(0x2079E2BA),
    liveRed = Color(0xFFFF796B),
    liveRedSoft = Color(0x20FF796B),
    destructive = Color(0xFFFF8075),
    destructiveSoft = Color(0x21FF8075),
    onDestructive = Color(0xFF350904),
    warning = Color(0xFFF5C375),
    warningSoft = Color(0x20F5C375),
    onWarning = Color(0xFF271904),
    success = Color(0xFF84D6B1),
    successSoft = Color(0x1F84D6B1),
    highlightWord = Color(0x4779E2BA)
)

private val LightPalette = StenografColors(
    isDark = false,
    bg = Color(0xFFF6F7F5),
    surfaceRecessed = Color(0xFFEDEFEC),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceHighlight = Color(0xFFE4E9E6),
    border = Color(0xFFDDE3DF),
    borderStrong = Color(0xFFC4CDC8),
    textPrimary = Color(0xFF14201D),
    textSecondary = Color(0xFF495952),
    textMuted = Color(0xFF606F69),
    accent = Color(0xFF006B50),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x16006B50),
    liveRed = Color(0xFFBD3028),
    liveRedSoft = Color(0x16BD3028),
    destructive = Color(0xFFB42D25),
    destructiveSoft = Color(0x15BD3028),
    onDestructive = Color(0xFFFFFFFF),
    warning = Color(0xFF875000),
    warningSoft = Color(0x18BB7500),
    onWarning = Color(0xFFFFFFFF),
    success = Color(0xFF10674A),
    successSoft = Color(0x1610674A),
    highlightWord = Color(0x3300966A)
)

@Immutable
object VantaType {
    val body = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 21.5.sp
    )
    val cardTitle = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.15).sp
    )
    val bodySmall = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    )
    val pageTitle = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.85).sp
    )
    val docTitle = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 23.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.55).sp
    )
    val sheetTitle = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp
    )
    val rowLabel = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = (-0.1).sp
    )
    val sectionLabel = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.15.sp
    )
    val monoMetric = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    )
    val monoBadge = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
    val heroTimer = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 50.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    )

    fun transcriptStyle(
        serif: Boolean = false,
        sizeTier: Int = 1,
        teleprompter: Boolean = false
    ): TextStyle {
        val family = if (serif) VantaSerifFontFamily else VantaSansFontFamily
        val (size, lineHeight) = when {
            teleprompter && sizeTier <= 0 -> 21.sp to 31.sp
            teleprompter && sizeTier == 1 -> 24.sp to 35.sp
            teleprompter -> 28.sp to 41.sp
            sizeTier <= 0 -> 15.sp to 21.sp
            sizeTier == 1 -> 17.sp to 26.sp
            else -> 20.sp to 28.5.sp
        }
        return TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = size,
            lineHeight = lineHeight,
            textDirection = TextDirection.Content
        )
    }
}

val LocalStenografColors = staticCompositionLocalOf { DarkPalette }

private fun StenografColors.toMaterial3(): ColorScheme {
    return if (isDark) {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = accentSoft,
            onSecondaryContainer = accent,
            surfaceTint = Color.Transparent,
            primaryContainer = surfaceElevated,
            onPrimaryContainer = accent,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceElevated,
            surfaceContainerLowest = surfaceRecessed,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = borderStrong,
            outlineVariant = border,
            error = destructive,
            onError = onDestructive
        )
    } else {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = accent,
            onSecondary = onAccent,
            secondaryContainer = accentSoft,
            onSecondaryContainer = accent,
            surfaceTint = Color.Transparent,
            primaryContainer = surfaceElevated,
            onPrimaryContainer = accent,
            surfaceContainer = surface,
            surfaceContainerHigh = surfaceElevated,
            surfaceContainerLowest = surfaceRecessed,
            background = bg,
            onBackground = textPrimary,
            surface = surface,
            onSurface = textPrimary,
            surfaceVariant = surfaceElevated,
            onSurfaceVariant = textSecondary,
            outline = borderStrong,
            outlineVariant = border,
            error = destructive,
            onError = onDestructive
        )
    }
}

private val StenografTypography = Typography(
    headlineMedium = VantaType.pageTitle,
    titleLarge = VantaType.sheetTitle,
    titleMedium = VantaType.cardTitle,
    bodyLarge = VantaType.body,
    bodyMedium = VantaType.body,
    bodySmall = VantaType.bodySmall,
    labelLarge = VantaType.rowLabel,
    labelMedium = VantaType.sectionLabel,
    labelSmall = VantaType.monoBadge
)

@Composable
fun StenografTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (isDark) DarkPalette else LightPalette
    CompositionLocalProvider(LocalStenografColors provides palette) {
        MaterialTheme(
            colorScheme = palette.toMaterial3(),
            typography = StenografTypography,
            content = content
        )
    }
}
