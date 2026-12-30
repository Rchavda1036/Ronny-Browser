package com.ronnyapps.ronnybrowser.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.data.repository.AccentPreset
import com.ronnyapps.ronnybrowser.data.repository.AppThemeId

data class RonnyExtendedColors(
    val themeId: AppThemeId,
    val isDark: Boolean,
    val accentPrimary: Color,
    val onAccentPrimary: Color,
    val accentSecondary: Color,
    val surfaceElevated: Color,
    val surfacePill: Color,
    val borderSubtle: Color,
    val incognitoBg: Color,
    val incognitoSurface: Color,
    val incognitoAccent: Color,
    val onIncognitoBg: Color,
    val warningAccent: Color
)

val LocalRonnyColors = staticCompositionLocalOf {
    RonnyExtendedColors(
        themeId = AppThemeId.AMOLED_OBSIDIAN,
        isDark = true,
        accentPrimary = Color(0xFFE2E8F0),
        onAccentPrimary = Color(0xFF050507),
        accentSecondary = Color(0xFF94A3B8),
        surfaceElevated = Color(0xFF12141A),
        surfacePill = Color(0xFF1A1D26),
        borderSubtle = Color.White.copy(alpha = 0.08f),
        incognitoBg = Color(0xFF0F0B18),
        incognitoSurface = Color(0xFF1A1428),
        incognitoAccent = Color(0xFFC084FC),
        onIncognitoBg = Color(0xFFF4F1FA),
        warningAccent = Color(0xFFF59E0B)
    )
}

private val RonnyTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 13.5.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp)
)

fun contrastInkFor(background: Color): Color {
    return if (background.luminance() > 0.44f) Color(0xFF0A0C10) else Color(0xFFF8FAFC)
}

@Composable
fun RonnyBrowserTheme(
    themeId: AppThemeId,
    accentPreset: AccentPreset,
    content: @Composable () -> Unit
) {
    val bg = Color(themeId.backgroundHex)
    val surf = Color(themeId.surfaceHex)
    val surfContainer = Color(themeId.surfaceContainerHex)
    val surfHigh = Color(themeId.surfaceHighHex)
    val onBg = Color(themeId.onBackgroundHex)
    val onSurfVar = Color(themeId.onSurfaceVariantHex)
    val outline = Color(themeId.outlineHex)
    val outlineVar = if (themeId.isDark) onBg.copy(alpha = 0.08f) else onBg.copy(alpha = 0.09f)

    val primary = if (themeId.isDark) Color(accentPreset.darkPrimaryHex) else Color(accentPreset.lightPrimaryHex)
    val onPrimary = contrastInkFor(primary)
    val secondary = Color(accentPreset.secondaryHex)
    val onSecondary = contrastInkFor(secondary)

    val colorScheme = if (themeId.isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.18f),
            onPrimaryContainer = onBg,
            secondary = secondary,
            onSecondary = onSecondary,
            background = bg,
            onBackground = onBg,
            surface = surf,
            onSurface = onBg,
            surfaceVariant = surfHigh,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surf,
            surfaceContainer = surfContainer,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHigh,
            outline = outline,
            outlineVariant = outlineVar,
            error = Color(0xFFF87171),
            onError = Color(0xFF1A0505)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = onBg,
            secondary = secondary,
            onSecondary = onSecondary,
            background = bg,
            onBackground = onBg,
            surface = surf,
            onSurface = onBg,
            surfaceVariant = surfHigh,
            onSurfaceVariant = onSurfVar,
            surfaceContainerLowest = surf,
            surfaceContainerLow = surfContainer,
            surfaceContainer = surfContainer,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = outline,
            outline = outline,
            outlineVariant = outlineVar,
            error = Color(0xFFDC2626),
            onError = Color(0xFFFFFFFF)
        )
    }

    val extended = RonnyExtendedColors(
        themeId = themeId,
        isDark = themeId.isDark,
        accentPrimary = primary,
        onAccentPrimary = onPrimary,
        accentSecondary = secondary,
        surfaceElevated = surfContainer,
        surfacePill = surfHigh,
        borderSubtle = outlineVar,
        incognitoBg = if (themeId.isDark) Color(0xFF0E0A17) else Color(0xFF1B1528),
        incognitoSurface = if (themeId.isDark) Color(0xFF191326) else Color(0xFF281F3B),
        incognitoAccent = Color(0xFFC084FC),
        onIncognitoBg = Color(0xFFF4F1FA),
        warningAccent = if (themeId.isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
    )

    CompositionLocalProvider(LocalRonnyColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RonnyTypography,
            content = content
        )
    }
}
