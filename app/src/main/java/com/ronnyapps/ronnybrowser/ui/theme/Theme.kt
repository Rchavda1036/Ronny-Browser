package com.ronnyapps.ronnybrowser.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/**
 * Subtle top-to-bottom specular hairline border (`onSurface` 0.12 -> 0.04) giving elevated cards,
 * sheets, and floating docks a precision machined rim across all 10 light & dark themes.
 */
fun Modifier.ronnySpecularBorder(
    shape: Shape,
    width: Dp = 0.75.dp,
    accentGlow: Color? = null
): Modifier = composed {
    val onSurface = MaterialTheme.colorScheme.onSurface
    val brush = if (accentGlow != null) {
        Brush.verticalGradient(
            listOf(accentGlow.copy(alpha = 0.46f), accentGlow.copy(alpha = 0.16f))
        )
    } else {
        Brush.verticalGradient(
            listOf(onSurface.copy(alpha = 0.12f), onSurface.copy(alpha = 0.04f))
        )
    }
    this.border(width = width, brush = brush, shape = shape)
}

@Composable
fun RonnyBrowserTheme(
    themeId: AppThemeId,
    accentPreset: AccentPreset,
    tactileHapticsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    // Smooth 360ms crossfades on theme / accent changes
    val bg by animateColorAsState(Color(themeId.backgroundHex), RonnyMotion.ColorCrossfade, label = "theme_bg")
    val surf by animateColorAsState(Color(themeId.surfaceHex), RonnyMotion.ColorCrossfade, label = "theme_surf")
    val surfContainer by animateColorAsState(Color(themeId.surfaceContainerHex), RonnyMotion.ColorCrossfade, label = "theme_surf_c")
    val surfHigh by animateColorAsState(Color(themeId.surfaceHighHex), RonnyMotion.ColorCrossfade, label = "theme_surf_h")
    val onBg by animateColorAsState(Color(themeId.onBackgroundHex), RonnyMotion.ColorCrossfade, label = "theme_on_bg")
    val onSurfVar by animateColorAsState(Color(themeId.onSurfaceVariantHex), RonnyMotion.ColorCrossfade, label = "theme_on_sv")
    val outline by animateColorAsState(Color(themeId.outlineHex), RonnyMotion.ColorCrossfade, label = "theme_out")
    val outlineVar = if (themeId.isDark) onBg.copy(alpha = 0.08f) else onBg.copy(alpha = 0.09f)

    val rawPrimary = if (themeId.isDark) Color(accentPreset.darkPrimaryHex) else Color(accentPreset.lightPrimaryHex)
    val primary by animateColorAsState(rawPrimary, RonnyMotion.ColorCrossfade, label = "theme_primary")
    val onPrimary = contrastInkFor(primary)
    val secondary by animateColorAsState(Color(accentPreset.secondaryHex), RonnyMotion.ColorCrossfade, label = "theme_sec")
    val onSecondary = contrastInkFor(secondary)

    val haptics = rememberRonnyHaptics(enabled = tactileHapticsEnabled)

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

    CompositionLocalProvider(
        LocalRonnyColors provides extended,
        LocalRonnyHaptics provides haptics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RonnyTypography,
            content = content
        )
    }
}
