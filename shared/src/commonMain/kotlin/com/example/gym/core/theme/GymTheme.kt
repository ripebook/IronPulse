package com.example.gym.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass

private val DarkColorScheme = darkColorScheme(
    primary = GymGreen,
    onPrimary = DarkSurface,
    primaryContainer = GymGreenDark,
    onPrimaryContainer = TextPrimary,
    secondary = GymBlue,
    onSecondary = DarkSurface,
    secondaryContainer = GymBlueDark,
    onSecondaryContainer = TextPrimary,
    tertiary = GymOrange,
    onTertiary = DarkSurface,
    tertiaryContainer = GymOrangeLight,
    onTertiaryContainer = TextPrimary,
    background = DarkSurface,
    onBackground = TextPrimary,
    surface = DarkSurfaceVariant,
    onSurface = TextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed,
    onError = TextPrimary,
    outline = TextSecondary,
    outlineVariant = DarkCardElevated
)

private val LightColorScheme = darkColorScheme(
    primary = GymGreen,
    onPrimary = DarkSurface,
    primaryContainer = GymGreenDark,
    onPrimaryContainer = TextPrimary,
    secondary = GymBlue,
    onSecondary = DarkSurface,
    secondaryContainer = GymBlueDark,
    onSecondaryContainer = TextPrimary,
    tertiary = GymOrange,
    onTertiary = DarkSurface,
    tertiaryContainer = GymOrangeLight,
    onTertiaryContainer = TextPrimary,
    background = DarkSurface,
    onBackground = TextPrimary,
    surface = DarkSurfaceVariant,
    onSurface = TextPrimary,
    surfaceVariant = DarkCard,
    onSurfaceVariant = TextSecondary,
    error = ErrorRed,
    onError = TextPrimary,
    outline = TextSecondary,
    outlineVariant = DarkCardElevated
)

@Composable
fun GymTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = DarkColorScheme
    val currentDensity = LocalDensity.current
    val cappedDensity = remember(currentDensity) {
        Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceAtMost(1.3f)
        )
    }

    CompositionLocalProvider(LocalDensity provides cappedDensity) {
        BoxWithConstraints {
            val widthSizeClass = when {
                maxWidth < 600.dp -> WindowWidthSizeClass.Compact
                maxWidth < 840.dp -> WindowWidthSizeClass.Medium
                else -> WindowWidthSizeClass.Expanded
            }
            val dimensions = rememberGymDimensions(widthSizeClass)
            
            CompositionLocalProvider(LocalGymDimensions provides dimensions) {
                MaterialTheme(
                    colorScheme = colorScheme,
                    typography = GymTypography,
                    shapes = GymShapes,
                    content = content
                )
            }
        }
    }
}
