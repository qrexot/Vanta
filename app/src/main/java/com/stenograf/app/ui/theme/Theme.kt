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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.stenograf.app.R
import com.stenograf.app.data.prefs.ThemeMode

private val VantaSansFontFamily = FontFamily.SansSerif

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
    bg = Color(0xFF0C1016),
    surfaceRecessed = Color(0xFF080B10),
    surface = Color(0xFF141A22),
    surfaceElevated = Color(0xFF1B232E),
    surfaceHighlight = Color(0xFF232D3B),
    border = Color(0xFF1E2733),
    borderStrong = Color(0xFF2E3B4D),
    textPrimary = Color(0xFFF2F5F9),
    textSecondary = Color(0xFF8C9BB0),
    textMuted = Color(0xFF5D6C80),
    accent = Color(0xFF4DA3FF),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x1F4DA3FF),
    liveRed = Color(0xFFFF5454),
    liveRedSoft = Color(0x22FF5454),
    destructive = Color(0xFFF25555),
    destructiveSoft = Color(0x20F25555),
    onDestructive = Color(0xFFFFFFFF),
    warning = Color(0xFFF5A524),
    warningSoft = Color(0x20F5A524),
    onWarning = Color(0xFF1B1302),
    success = Color(0xFF34D399),
    successSoft = Color(0x1D34D399),
    highlightWord = Color(0x474DA3FF)
)

private val LightPalette = StenografColors(
    isDark = false,
    bg = Color(0xFFF4F6F9),
    surfaceRecessed = Color(0xFFEBEEF3),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceHighlight = Color(0xFFE7ECF3),
    border = Color(0xFFE3E7EE),
    borderStrong = Color(0xFFCCD4DF),
    textPrimary = Color(0xFF141A22),
    textSecondary = Color(0xFF5D6878),
    textMuted = Color(0xFF8B95A5),
    accent = Color(0xFF257CE0),
    onAccent = Color(0xFFFFFFFF),
    accentSoft = Color(0x17257CE0),
    liveRed = Color(0xFFE53935),
    liveRedSoft = Color(0x16E53935),
    destructive = Color(0xFFD93025),
    destructiveSoft = Color(0x15D93025),
    onDestructive = Color(0xFFFFFFFF),
    warning = Color(0xFFD97706),
    warningSoft = Color(0x16D97706),
    onWarning = Color(0xFFFFFFFF),
    success = Color(0xFF169956),
    successSoft = Color(0x16169956),
    highlightWord = Color(0x2E257CE0)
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
        fontSize = 15.5.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.15).sp
    )
    val bodySmall = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.5.sp
    )
    val pageTitle = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.35).sp
    )
    val docTitle = TextStyle(
        fontFamily = VantaSansFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.25).sp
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
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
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
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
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
            sizeTier == 1 -> 17.sp to 24.5.sp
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
