package com.example.gym.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GymTypography,
        shapes = GymShapes,
        content = content
    )
}
