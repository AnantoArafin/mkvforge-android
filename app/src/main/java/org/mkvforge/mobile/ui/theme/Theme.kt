// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.theme

import android.app.Activity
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import org.mkvforge.mobile.model.ThemeMode
import org.mkvforge.mobile.model.ThemePalette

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

/** Lite mode: simpler visuals and fewer animations. */
val LocalLiteMode = staticCompositionLocalOf { false }

private data class Accent(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

private fun c(hex: Long) = Color(hex)

private fun Accent.applyTo(base: ColorScheme): ColorScheme = base.copy(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
    surfaceTint = primary,
    inversePrimary = primaryContainer,
)

private fun paletteAccents(palette: ThemePalette): Pair<Accent, Accent> = when (palette) {
    ThemePalette.Lime, ThemePalette.Slate -> Pair(
        Accent(c(0xFF476800), c(0xFFFFFFFF), c(0xFFC9F47F), c(0xFF122000), c(0xFF8B5000), c(0xFFFFFFFF), c(0xFFFFDCC4), c(0xFF2F1400), c(0xFF006685), c(0xFFFFFFFF), c(0xFFBCEAFF), c(0xFF001F2B)),
        Accent(c(0xFFBDF25A), c(0xFF142300), c(0xFF2E4A00), c(0xFFD8FF90), c(0xFFFFB486), c(0xFF4D2500), c(0xFF673600), c(0xFFFFDCC5), c(0xFF83D5FF), c(0xFF003549), c(0xFF004D68), c(0xFFC3E8FF)),
    )
    ThemePalette.Ocean -> Pair(
        Accent(c(0xFF006783), c(0xFFFFFFFF), c(0xFFBCE9FF), c(0xFF001F2B), c(0xFF476800), c(0xFFFFFFFF), c(0xFFD4EE8B), c(0xFF142000), c(0xFF3F5C8A), c(0xFFFFFFFF), c(0xFFD7E3FF), c(0xFF0A1B35)),
        Accent(c(0xFF7AD7FF), c(0xFF003545), c(0xFF00506A), c(0xFFC4E7FF), c(0xFFBDF25A), c(0xFF142300), c(0xFF2E4A00), c(0xFFD8FF90), c(0xFFA9C7FF), c(0xFF0A3260), c(0xFF234A7A), c(0xFFD7E3FF)),
    )
    ThemePalette.Violet -> Pair(
        Accent(c(0xFF7D3CB0), c(0xFFFFFFFF), c(0xFFF0DBFF), c(0xFF2C0051), c(0xFF006B5B), c(0xFFFFFFFF), c(0xFF9BF2DC), c(0xFF00201B), c(0xFF9C4051), c(0xFFFFFFFF), c(0xFFFFD9DE), c(0xFF40000F)),
        Accent(c(0xFFD8B4FE), c(0xFF3B0A63), c(0xFF54198A), c(0xFFF0DBFF), c(0xFF7FDCC5), c(0xFF00382E), c(0xFF005144), c(0xFF9BF2DC), c(0xFFFFB2BD), c(0xFF5E1022), c(0xFF7D2939), c(0xFFFFD9DE)),
    )
    ThemePalette.Rose -> Pair(
        Accent(c(0xFFA83A5A), c(0xFFFFFFFF), c(0xFFFFD9E1), c(0xFF400014), c(0xFF755B00), c(0xFFFFFFFF), c(0xFFFFE082), c(0xFF241A00), c(0xFF47617C), c(0xFFFFFFFF), c(0xFFD0E4FF), c(0xFF001D36)),
        Accent(c(0xFFFFB1C1), c(0xFF65002A), c(0xFF8B1F40), c(0xFFFFD9E1), c(0xFFE6C349), c(0xFF3D2E00), c(0xFF574300), c(0xFFFFE082), c(0xFFAFC9E8), c(0xFF17324C), c(0xFF304964), c(0xFFD0E4FF)),
    )
    ThemePalette.Amber -> Pair(
        Accent(c(0xFF7A5600), c(0xFFFFFFFF), c(0xFFFFDEA6), c(0xFF271900), c(0xFF006A6A), c(0xFFFFFFFF), c(0xFF9CF1EF), c(0xFF002020), c(0xFF8C4A60), c(0xFFFFFFFF), c(0xFFFFD9E3), c(0xFF3A071D)),
        Accent(c(0xFFFFCC66), c(0xFF402D00), c(0xFF5C3D00), c(0xFFFFDEA6), c(0xFF7ED7D5), c(0xFF003736), c(0xFF00504F), c(0xFF9CF1EF), c(0xFFFFB1CA), c(0xFF541E33), c(0xFF70354A), c(0xFFFFD9E3)),
    )
}

@Composable
fun MkvTheme(
    themeMode: ThemeMode = ThemeMode.System,
    dynamicColor: Boolean = false,
    palette: ThemePalette = ThemePalette.Slate,
    liteMode: Boolean = false,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val context = LocalContext.current
    val colors = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        palette == ThemePalette.Slate || palette == ThemePalette.Lime -> if (dark) DarkColors else LightColors
        else -> {
            val (light, darkAccent) = paletteAccents(palette)
            (if (dark) darkAccent else light).applyTo(if (dark) DarkColors else LightColors)
        }
    }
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
    CompositionLocalProvider(LocalMkvDarkTheme provides dark, LocalLiteMode provides liteMode) {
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
