package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.FontScalePreference
import com.example.data.model.ThemePreference

@Immutable
data class VignetteExtendedColors(
    val emerald: Color,
    val emeraldSurface: Color,
    val onEmeraldSurface: Color,
    val crimson: Color,
    val crimsonSurface: Color,
    val onCrimsonSurface: Color,
    val amber: Color,
    val amberSurface: Color,
    val onAmberSurface: Color,
    val subtleBorder: Color,
    val mutedText: Color,
    val isDark: Boolean
)

val LocalVignetteColors = staticCompositionLocalOf {
    VignetteExtendedColors(
        emerald = Emerald600,
        emeraldSurface = Emerald50,
        onEmeraldSurface = Emerald900,
        crimson = Crimson600,
        crimsonSurface = Crimson50,
        onCrimsonSurface = Crimson600,
        amber = Amber600,
        amberSurface = Amber50,
        onAmberSurface = Amber600,
        subtleBorder = Slate200,
        mutedText = Slate500,
        isDark = false
    )
}

private val VignetteLightColorScheme = lightColorScheme(
    primary = Emerald600,
    onPrimary = PureWhite,
    primaryContainer = Emerald50,
    onPrimaryContainer = Emerald900,
    secondary = Slate700,
    onSecondary = PureWhite,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate900,
    tertiary = Amber600,
    onTertiary = PureWhite,
    tertiaryContainer = Amber50,
    onTertiaryContainer = Amber600,
    error = Crimson600,
    onError = PureWhite,
    errorContainer = Crimson50,
    onErrorContainer = Crimson600,
    background = PureWhite,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = Slate50,
    onSurfaceVariant = Slate600,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Slate200,
    outline = Slate300,
    outlineVariant = Slate200
)

private val VignetteDarkColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = Emerald950,
    primaryContainer = Emerald900,
    onPrimaryContainer = Emerald100,
    secondary = Slate300,
    onSecondary = Slate900,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate100,
    tertiary = Amber400,
    onTertiary = Amber950,
    tertiaryContainer = Amber950,
    onTertiaryContainer = Amber400,
    error = Crimson400,
    onError = Crimson950,
    errorContainer = Crimson950,
    onErrorContainer = Crimson400,
    background = Slate950,
    onBackground = Slate50,
    surface = Slate950,
    onSurface = Slate50,
    surfaceVariant = Slate900,
    onSurfaceVariant = Slate400,
    surfaceContainerLowest = Slate950,
    surfaceContainerLow = Slate900,
    surfaceContainer = Slate800,
    surfaceContainerHigh = Slate700,
    outline = Slate700,
    outlineVariant = Slate800
)

private val VignetteOledColorScheme = darkColorScheme(
    primary = Emerald500,
    onPrimary = OledBlack,
    primaryContainer = Emerald950,
    onPrimaryContainer = Emerald400,
    secondary = Slate300,
    onSecondary = OledBlack,
    secondaryContainer = OledSurfaceElevated,
    onSecondaryContainer = Slate100,
    tertiary = Amber400,
    onTertiary = OledBlack,
    tertiaryContainer = Amber950,
    onTertiaryContainer = Amber400,
    error = Crimson400,
    onError = OledBlack,
    errorContainer = Crimson950,
    onErrorContainer = Crimson400,
    background = OledBlack,
    onBackground = Slate50,
    surface = OledBlack,
    onSurface = Slate50,
    surfaceVariant = OledSurface,
    onSurfaceVariant = Slate400,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledSurface,
    surfaceContainer = OledSurfaceElevated,
    surfaceContainerHigh = OledSurfaceHigh,
    outline = OledBorder,
    outlineVariant = OledSurfaceHigh
)

private val VignetteShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun VignetteTheme(
    themePreference: ThemePreference = ThemePreference.LIGHT,
    fontScalePreference: FontScalePreference = FontScalePreference.DEFAULT,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkIcons = when (themePreference) {
        ThemePreference.LIGHT -> true
        ThemePreference.DARK, ThemePreference.OLED_BLACK -> false
        ThemePreference.SYSTEM -> !systemDark
    }

    val colorScheme = when (themePreference) {
        ThemePreference.LIGHT -> VignetteLightColorScheme
        ThemePreference.DARK -> VignetteDarkColorScheme
        ThemePreference.OLED_BLACK -> VignetteOledColorScheme
        ThemePreference.SYSTEM -> if (systemDark) VignetteDarkColorScheme else VignetteLightColorScheme
    }

    val extendedColors = when (themePreference) {
        ThemePreference.LIGHT -> VignetteExtendedColors(
            emerald = Emerald600,
            emeraldSurface = Emerald50,
            onEmeraldSurface = Emerald900,
            crimson = Crimson600,
            crimsonSurface = Crimson50,
            onCrimsonSurface = Crimson600,
            amber = Amber600,
            amberSurface = Amber50,
            onAmberSurface = Amber600,
            subtleBorder = Slate200,
            mutedText = Slate500,
            isDark = false
        )
        ThemePreference.OLED_BLACK -> VignetteExtendedColors(
            emerald = Emerald500,
            emeraldSurface = Emerald950,
            onEmeraldSurface = Emerald400,
            crimson = Crimson400,
            crimsonSurface = Crimson950,
            onCrimsonSurface = Crimson400,
            amber = Amber400,
            amberSurface = Amber950,
            onAmberSurface = Amber400,
            subtleBorder = OledBorder,
            mutedText = Slate400,
            isDark = true
        )
        ThemePreference.DARK, ThemePreference.SYSTEM -> {
            val isDark = themePreference == ThemePreference.DARK || systemDark
            if (isDark) {
                VignetteExtendedColors(
                    emerald = Emerald500,
                    emeraldSurface = Emerald950,
                    onEmeraldSurface = Emerald400,
                    crimson = Crimson400,
                    crimsonSurface = Crimson950,
                    onCrimsonSurface = Crimson400,
                    amber = Amber400,
                    amberSurface = Amber950,
                    onAmberSurface = Amber400,
                    subtleBorder = Slate800,
                    mutedText = Slate400,
                    isDark = true
                )
            } else {
                VignetteExtendedColors(
                    emerald = Emerald600,
                    emeraldSurface = Emerald50,
                    onEmeraldSurface = Emerald900,
                    crimson = Crimson600,
                    crimsonSurface = Crimson50,
                    onCrimsonSurface = Crimson600,
                    amber = Amber600,
                    amberSurface = Amber50,
                    onAmberSurface = Amber600,
                    subtleBorder = Slate200,
                    mutedText = Slate500,
                    isDark = false
                )
            }
        }
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = useDarkIcons
                    isAppearanceLightNavigationBars = useDarkIcons
                }
            }
        }
    }

    CompositionLocalProvider(LocalVignetteColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildVignetteTypography(fontScalePreference.scaleFactor),
            shapes = VignetteShapes,
            content = content
        )
    }
}
