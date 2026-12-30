package com.ronnyapps.ronnybrowser.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ronnyapps.ronnybrowser.data.repository.AccentPreset
import com.ronnyapps.ronnybrowser.data.repository.ThemeMode

data class RonnyExtendedColors(
    val accentPrimary: Color,
    val accentSecondary: Color,
    val surfaceElevated: Color,
    val surfacePill: Color,
    val borderSubtle: Color,
    val incognitoBg: Color,
    val incognitoAccent: Color,
    val isDark: Boolean,
    val isAmoled: Boolean
)

val LocalRonnyColors = staticCompositionLocalOf {
    RonnyExtendedColors(
        accentPrimary = Color(0xFF38BDF8),
        accentSecondary = Color(0xFF818CF8),
        surfaceElevated = Color(0xFF131A29),
        surfacePill = Color(0xFF1A2236),
        borderSubtle = Color(0x1FFFFFFF),
        incognitoBg = Color(0xFF141122),
        incognitoAccent = Color(0xFFC084FC),
        isDark = true,
        isAmoled = false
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
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 10.5.sp)
)

@Composable
fun RonnyBrowserTheme(
    themeMode: ThemeMode,
    accentPreset: AccentPreset,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val isAmoled = themeMode == ThemeMode.AMOLED

    val primary = Color(accentPreset.primaryHex)
    val secondary = Color(accentPreset.secondaryHex)

    val colorScheme = when {
        isAmoled -> darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF04070E),
            secondary = secondary,
            onSecondary = Color(0xFF04070E),
            background = Color(0xFF000000),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF05070C),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF10131C),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF232A3B),
            outlineVariant = Color(0xFF181D2B),
            error = Color(0xFFF87171)
        )
        isDark -> darkColorScheme(
            primary = primary,
            onPrimary = Color(0xFF06101D),
            secondary = secondary,
            onSecondary = Color(0xFF080D1B),
            background = Color(0xFF090D16),
            onBackground = Color(0xFFF1F5F9),
            surface = Color(0xFF0E1422),
            onSurface = Color(0xFFF1F5F9),
            surfaceVariant = Color(0xFF172033),
            onSurfaceVariant = Color(0xFF94A3B8),
            outline = Color(0xFF29354E),
            outlineVariant = Color(0xFF1C2538),
            error = Color(0xFFF87171)
        )
        else -> lightColorScheme(
            primary = primary,
            onPrimary = Color(0xFF06131F),
            secondary = secondary,
            onSecondary = Color(0xFFFFFFFF),
            background = Color(0xFFF4F6FB),
            onBackground = Color(0xFF0F172A),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE7ECF6),
            onSurfaceVariant = Color(0xFF475569),
            outline = Color(0xFFCBD5E1),
            outlineVariant = Color(0xFFE2E8F0),
            error = Color(0xFFDC2626)
        )
    }

    val extended = RonnyExtendedColors(
        accentPrimary = primary,
        accentSecondary = secondary,
        surfaceElevated = when {
            isAmoled -> Color(0xFF0A0D14)
            isDark -> Color(0xFF131B2C)
            else -> Color(0xFFFFFFFF)
        },
        surfacePill = when {
            isAmoled -> Color(0xFF121622)
            isDark -> Color(0xFF192338)
            else -> Color(0xFFE9EEF7)
        },
        borderSubtle = if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.08f),
        incognitoBg = if (isAmoled) Color(0xFF06040A) else Color(0xFF141022),
        incognitoAccent = Color(0xFFC084FC),
        isDark = isDark,
        isAmoled = isAmoled
    )

    CompositionLocalProvider(LocalRonnyColors provides extended) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RonnyTypography,
            content = content
        )
    }
}
