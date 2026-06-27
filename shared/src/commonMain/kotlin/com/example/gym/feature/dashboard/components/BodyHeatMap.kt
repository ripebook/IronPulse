package com.example.gym.feature.dashboard.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import com.example.gym.core.theme.*
import com.example.gym.domain.model.MuscleGroup
import com.example.gym.domain.model.toLocalizedName
import com.example.gym.feature.dashboard.MuscleRecoveryStatus
import com.example.gym.core.util.LocalStrings

@Composable
fun BodyHeatMap(
    muscleStatus: Map<MuscleGroup, MuscleRecoveryStatus>,
    plannedFocus: Set<MuscleGroup>,
    isShowingRecovery: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val dimensions = LocalGymDimensions.current
    val borderColor = if (isShowingRecovery) CardioRed.copy(alpha = 0.4f) else GymBlue.copy(alpha = 0.4f)
    
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (isShowingRecovery) strings.heatMapTitleRecovery else strings.heatMapTitleFocus,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isShowingRecovery) GymOrange else GymBlue,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Start
            )
            Text(
                text = if (isShowingRecovery)
                    strings.heatMapSubtitleRecovery
                    else strings.heatMapSubtitleFocus,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                textAlign = TextAlign.Start
            )


            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isShowingRecovery) {
                    GuideIndicator(color = Color(0xFFE53935), text = strings.guideFatigued)
                    GuideIndicator(color = Color(0xFFFFB300), text = strings.guideRecovering)
                    GuideIndicator(color = Color.White.copy(alpha = 0.2f), text = strings.guideReady)
                } else {
                    GuideIndicator(color = GymBlue, text = strings.guideIncluded)
                    GuideIndicator(color = Color.White.copy(alpha = 0.2f), text = strings.guideNotIncluded)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dimensions.heatMapSilhouetteHeight + 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.viewFront,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp.toNonScalingSp(),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Box(modifier = Modifier.width(dimensions.heatMapSilhouetteWidth).height(dimensions.heatMapSilhouetteHeight)) {
                            BodySilhouette(
                                isFront = true,
                                muscleStatus = muscleStatus,
                                plannedFocus = plannedFocus,
                                isShowingRecovery = isShowingRecovery
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = strings.viewBack,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp.toNonScalingSp(),
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Box(modifier = Modifier.width(dimensions.heatMapSilhouetteWidth).height(dimensions.heatMapSilhouetteHeight)) {
                            BodySilhouette(
                                isFront = false,
                                muscleStatus = muscleStatus,
                                plannedFocus = plannedFocus,

                                isShowingRecovery = isShowingRecovery
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            MuscleStatusList(
                muscleStatus = muscleStatus,
                plannedFocus = plannedFocus,
                isShowingRecovery = isShowingRecovery
            )
        }
    }
}

@Composable
private fun GuideIndicator(color: Color, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, androidx.compose.ui.graphics.RectangleShape)
        )
        Text(
            text = text,
            fontSize = 9.sp.toNonScalingSp(),
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun BodySilhouette(
    isFront: Boolean,
    muscleStatus: Map<MuscleGroup, MuscleRecoveryStatus>,
    plannedFocus: Set<MuscleGroup>,
    isShowingRecovery: Boolean,
    modifier: Modifier = Modifier
) {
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
                    val isHighlighted = if (isShowingRecovery) {
                        (muscleStatus[muscle] ?: MuscleRecoveryStatus.RECOVERED) != MuscleRecoveryStatus.RECOVERED
                    } else {
                        plannedFocus.contains(muscle)
                    }

                    if (isHighlighted) {
                        val fillColor = if (isShowingRecovery) {
                            val status = muscleStatus[muscle] ?: MuscleRecoveryStatus.RECOVERED
                            when (status) {
                                MuscleRecoveryStatus.FATIGUED -> CardioRed
                                MuscleRecoveryStatus.RECOVERING -> GymOrange
                                MuscleRecoveryStatus.RECOVERED -> Color.Transparent
                            }
                        } else {
                            GymBlue.copy(alpha = 0.9f)
                        }

                        val strokeColor = if (isShowingRecovery) {
                            val status = muscleStatus[muscle] ?: MuscleRecoveryStatus.RECOVERED
                            when (status) {
                                MuscleRecoveryStatus.FATIGUED -> CardioRed.copy(alpha = 0.8f)
                                MuscleRecoveryStatus.RECOVERING -> GymOrange.copy(alpha = 0.8f)
                                MuscleRecoveryStatus.RECOVERED -> Color.Transparent
                            }
                        } else {
                            GymBlue.copy(alpha = 0.8f)
                        }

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

@Composable
private fun MuscleStatusList(
    muscleStatus: Map<MuscleGroup, MuscleRecoveryStatus>,
    plannedFocus: Set<MuscleGroup>,
    isShowingRecovery: Boolean
) {
    val strings = LocalStrings.current
    val sortedMuscles = remember(muscleStatus, plannedFocus, isShowingRecovery) {
        if (isShowingRecovery) {
            MuscleGroup.entries.sortedWith(
                compareBy<MuscleGroup> {
                    val status = muscleStatus[it] ?: MuscleRecoveryStatus.RECOVERED
                    when (status) {
                        MuscleRecoveryStatus.FATIGUED -> 0
                        MuscleRecoveryStatus.RECOVERING -> 1
                        MuscleRecoveryStatus.RECOVERED -> 2
                    }
                }.thenBy { it.name }
            )
        } else {
            MuscleGroup.entries.sortedWith(
                compareBy<MuscleGroup> { if (plannedFocus.contains(it)) 0 else 1 }.thenBy { it.name }
            )
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = strings.statusDetailTitle,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 4.dp)
        )

        val chunks = sortedMuscles.chunked(3)
        chunks.forEach { rowMuscles ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowMuscles.forEach { muscle ->
                    val dotColor = if (isShowingRecovery) {
                        val status = muscleStatus[muscle] ?: MuscleRecoveryStatus.RECOVERED
                        when (status) {
                            MuscleRecoveryStatus.FATIGUED -> CardioRed
                            MuscleRecoveryStatus.RECOVERING -> GymOrange
                            MuscleRecoveryStatus.RECOVERED -> TextSecondary.copy(alpha = 0.3f)
                        }
                    } else {
                        if (plannedFocus.contains(muscle)) GymBlue else TextSecondary.copy(alpha = 0.3f)
                    }

                    val statusText = if (isShowingRecovery) {
                        val status = muscleStatus[muscle] ?: MuscleRecoveryStatus.RECOVERED
                        when (status) {
                            MuscleRecoveryStatus.FATIGUED -> strings.statusTrained
                            MuscleRecoveryStatus.RECOVERING -> strings.statusRecovering
                            MuscleRecoveryStatus.RECOVERED -> strings.statusReady
                        }
                    } else {
                        if (plannedFocus.contains(muscle)) strings.statusPlanned else strings.statusInactive
                    }

                    val isTrainedOrPlanned = if (isShowingRecovery) {
                        val status = muscleStatus[muscle] ?: MuscleRecoveryStatus.RECOVERED
                        status != MuscleRecoveryStatus.RECOVERED
                    } else {
                        plannedFocus.contains(muscle)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .background(DarkCardElevated, androidx.compose.ui.graphics.RectangleShape)
                            .border(BorderStroke(1.dp, dotColor.copy(alpha = 0.25f)), androidx.compose.ui.graphics.RectangleShape)
                            .padding(vertical = 6.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.Center) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .background(dotColor, androidx.compose.ui.graphics.RectangleShape)
                                )
                                Text(
                                    text = muscle.toLocalizedName(strings),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isTrainedOrPlanned) TextPrimary else TextSecondary.copy(alpha = 0.5f),
                                    maxLines = 1,
                                    fontSize = 10.sp.toNonScalingSp()
                                )
                            }
                            Text(
                                text = statusText.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = dotColor.copy(alpha = 0.8f),
                                fontSize = 7.sp.toNonScalingSp(),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 9.dp)
                            )
                        }
                    }
                }
                if (rowMuscles.size < 3) {
                    repeat(3 - rowMuscles.size) {
                        Box(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

