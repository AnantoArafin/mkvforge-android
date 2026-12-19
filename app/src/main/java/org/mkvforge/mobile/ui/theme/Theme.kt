// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import org.mkvforge.mobile.model.ThemeMode

val Lime = Color(0xFFBDF25A)
val Ink = Color(0xFF0A0F13)
val Tangerine = Color(0xFFFF8A4C)
val Aqua = Color(0xFF5AD1FF)
val Plum = Color(0xFFD8B4FE)
val Rose = Color(0xFFFF8FA3)

private val DarkColors: ColorScheme = darkColorScheme(
    primary = Lime,
    onPrimary = Color(0xFF142300),
    primaryContainer = Color(0xFF2E4A00),
    onPrimaryContainer = Color(0xFFD8FF90),
    inversePrimary = Color(0xFF4B6A00),
    secondary = Color(0xFFFFB486),
    onSecondary = Color(0xFF4D2500),
    secondaryContainer = Color(0xFF673600),
    onSecondaryContainer = Color(0xFFFFDCC5),
    tertiary = Color(0xFF83D5FF),
    onTertiary = Color(0xFF003549),
    tertiaryContainer = Color(0xFF004D68),
    onTertiaryContainer = Color(0xFFC3E8FF),
    background = Ink,
    onBackground = Color(0xFFE7EEF2),
    surface = Ink,
    onSurface = Color(0xFFE7EEF2),
    surfaceVariant = Color(0xFF1A242C),
    onSurfaceVariant = Color(0xFFB9C6CF),
    surfaceTint = Lime,
    inverseSurface = Color(0xFFDCE4E8),
    inverseOnSurface = Color(0xFF283136),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF84929C),
    outlineVariant = Color(0xFF33414A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2F3A41),
    surfaceDim = Color(0xFF0A0F13),
    surfaceContainerLowest = Color(0xFF060A0D),
    surfaceContainerLow = Color(0xFF10171C),
    surfaceContainer = Color(0xFF141D23),
    surfaceContainerHigh = Color(0xFF1B262E),
    surfaceContainerHighest = Color(0xFF25323B),
)

private val LightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF476800),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC9F47F),
    onPrimaryContainer = Color(0xFF122000),
    inversePrimary = Color(0xFFB0DD68),
    secondary = Color(0xFF8B5000),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCC4),
    onSecondaryContainer = Color(0xFF2F1400),
    tertiary = Color(0xFF006685),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBCEAFF),
    onTertiaryContainer = Color(0xFF001F2B),
    background = Color(0xFFF7F8EE),
    onBackground = Color(0xFF181D14),
    surface = Color(0xFFF7F8EE),
    onSurface = Color(0xFF181D14),
    surfaceVariant = Color(0xFFE1E7D5),
    onSurfaceVariant = Color(0xFF434B3A),
    surfaceTint = Color(0xFF476800),
    inverseSurface = Color(0xFF2D322A),
    inverseOnSurface = Color(0xFFEFF1E5),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF737B6B),
    outlineVariant = Color(0xFFC3C9B7),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF7F8EE),
    surfaceDim = Color(0xFFD7DBD0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F3E7),
    surfaceContainer = Color(0xFFEBEEE0),
    surfaceContainerHigh = Color(0xFFE5E9D9),
    surfaceContainerHighest = Color(0xFFDFE4D1),
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 52.sp,
        lineHeight = 54.sp,
        letterSpacing = (-1.6).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 42.sp,
        lineHeight = 44.sp,
        letterSpacing = (-1.2).sp,
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 27.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.2.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
        letterSpacing = 0.3.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp,
    ),
)

val LocalMkvDarkTheme = staticCompositionLocalOf { true }

@Composable
fun MkvTheme(
    themeMode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val colors = if (dark) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            (view.context as? Activity)?.window?.let { window ->
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalMkvDarkTheme provides dark) {
        // Expressive theme: bold tonal color roles, very round shape scale and a heavy display
        // type scale. Material 3 1.4 exposes these tokens through MaterialTheme; the dedicated
        // MaterialExpressiveTheme wrapper only became public in Material 3 1.5 (AGP 9.1+).
        MaterialTheme(
            colorScheme = colors,
            shapes = AppShapes,
            typography = AppTypography,
            content = content,
        )
    }
}
