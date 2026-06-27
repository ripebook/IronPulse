package com.example.gym.core.theme

import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class GymDimensions(
    val screenHorizontalPadding: Dp,
    val cardInternalPadding: Dp,
    val spacingSmall: Dp,
    val spacingMedium: Dp,
    val spacingLarge: Dp,
    val iconSizeSmall: Dp,
    val iconSizeMedium: Dp,
    val heatMapSilhouetteWidth: Dp,
    val heatMapSilhouetteHeight: Dp,
    val circularTimerSize: Dp,
    val bottomBarMaxWidth: Dp,
    val maxContentWidth: Dp
) {
    companion object {
        fun compact(): GymDimensions = GymDimensions(
            screenHorizontalPadding = 16.dp,
            cardInternalPadding = 12.dp,
            spacingSmall = 8.dp,
            spacingMedium = 16.dp,
            spacingLarge = 24.dp,
            iconSizeSmall = 18.dp,
            iconSizeMedium = 24.dp,
            heatMapSilhouetteWidth = 75.dp,
            heatMapSilhouetteHeight = 150.dp,
            circularTimerSize = 180.dp,
            bottomBarMaxWidth = 260.dp,
            maxContentWidth = Dp.Unspecified
        )

        fun medium(): GymDimensions = GymDimensions(
            screenHorizontalPadding = 20.dp,
            cardInternalPadding = 16.dp,
            spacingSmall = 10.dp,
            spacingMedium = 20.dp,
            spacingLarge = 28.dp,
            iconSizeSmall = 20.dp,
            iconSizeMedium = 28.dp,
            heatMapSilhouetteWidth = 90.dp,
            heatMapSilhouetteHeight = 180.dp,
            circularTimerSize = 220.dp,
            bottomBarMaxWidth = 300.dp,
            maxContentWidth = 600.dp
        )

        fun expanded(): GymDimensions = GymDimensions(
            screenHorizontalPadding = 24.dp,
            cardInternalPadding = 20.dp,
            spacingSmall = 12.dp,
            spacingMedium = 24.dp,
            spacingLarge = 32.dp,
            iconSizeSmall = 22.dp,
            iconSizeMedium = 32.dp,
            heatMapSilhouetteWidth = 110.dp,
            heatMapSilhouetteHeight = 220.dp,
            circularTimerSize = 260.dp,
            bottomBarMaxWidth = 360.dp,
            maxContentWidth = 600.dp
        )
    }
}

val LocalGymDimensions = staticCompositionLocalOf { GymDimensions.compact() }

@Composable
fun rememberGymDimensions(windowWidthSizeClass: WindowWidthSizeClass): GymDimensions {
    return remember(windowWidthSizeClass) {
        when (windowWidthSizeClass) {
            WindowWidthSizeClass.Compact -> GymDimensions.compact()
            WindowWidthSizeClass.Medium -> GymDimensions.medium()
            WindowWidthSizeClass.Expanded -> GymDimensions.expanded()
            else -> GymDimensions.compact()
        }
    }
}

@Composable
@ReadOnlyComposable
fun TextUnit.toNonScalingSp(): TextUnit {
    if (!isSp) return this
    val density = LocalDensity.current
    return (value / density.fontScale).sp
}

@Composable
@ReadOnlyComposable
fun Dp.toNonScalingSp(): TextUnit {
    val density = LocalDensity.current
    return with(density) { this@toNonScalingSp.toSp() / density.fontScale }
}
