package com.example.gym.feature.dashboard.components

import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import com.example.gym.core.theme.CardioRed
import com.example.gym.core.theme.TextSecondary
import com.example.gym.domain.model.MuscleGroup

@Composable
fun BodyHighlightSilhouette(
    isFront: Boolean,
    highlightedMuscles: Set<MuscleGroup>,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "blink")
    val alphaAnim by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "blinkAlpha"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val scaleX = size.width / 727f
        val scaleY = size.height / 1280f

        scale(scaleX, scaleY, pivot = Offset.Zero) {
            val translateX = if (isFront) 0f else -718f
            translate(left = translateX, top = -95f) {
                val cosmeticPaths = if (isFront) MuscleMapPaths.frontCosmeticPaths else MuscleMapPaths.backCosmeticPaths
                val musclePaths = if (isFront) {
                    MuscleMapPaths.muscleGroupToFrontPaths.values.flatten()
                } else {
                    MuscleMapPaths.muscleGroupToBackPaths.values.flatten()
                }

                val baseFillColor = Color.White.copy(alpha = 0.12f)
                val baseStrokeColor = TextSecondary.copy(alpha = 0.45f)

                (cosmeticPaths + musclePaths).forEach { pathData ->
                    pathData.paths.forEach { path ->
                        drawPath(path = path, color = baseFillColor)
                        drawPath(path = path, color = baseStrokeColor, style = Stroke(width = 1.0f))
                    }
                }

                val musclesToDraw = if (isFront) {
                    MuscleMapPaths.muscleGroupToFrontPaths
                } else {
                    MuscleMapPaths.muscleGroupToBackPaths
                }

                musclesToDraw.forEach { (muscle, pathDataList) ->
                    val isHighlighted = highlightedMuscles.contains(muscle)

                    if (isHighlighted) {
                        val fillColor = CardioRed.copy(alpha = alphaAnim * 0.9f)
                        val strokeColor = CardioRed.copy(alpha = alphaAnim * 0.8f)

                        pathDataList.forEach { pathData ->
                            pathData.paths.forEach { path ->
                                drawPath(path = path, color = fillColor)
                                drawPath(path = path, color = strokeColor, style = Stroke(width = 1.2f))
                            }
                        }
                    }
                }
            }
        }
    }
}
