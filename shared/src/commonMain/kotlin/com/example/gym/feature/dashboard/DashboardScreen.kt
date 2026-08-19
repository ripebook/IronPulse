package com.example.gym.feature.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gym.core.theme.*
import com.example.gym.core.components.ResponsiveContainer
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.domain.model.StrengthWorkoutSnapshot
import com.example.gym.feature.dashboard.components.BodyHeatMap
import org.koin.compose.viewmodel.koinViewModel
import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings


@Composable
fun DashboardScreen(

    resetScrollKey: Int,
    onNavigateToStrength: () -> Unit,
    onNavigateToCardio: () -> Unit,
    onContinueActiveWorkout: (ActiveWorkoutSnapshot) -> Unit,
    viewModel: DashboardViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()
    var showDiscardDialog by remember { mutableStateOf(false) }

    LaunchedEffect(resetScrollKey) {
        if (resetScrollKey > 0) {
            scrollState.scrollTo(0)
        }
    }

    val strengthRoutinesText = remember(uiState.strengthRoutines, strings) {
        if (uiState.strengthRoutines.isEmpty()) {
            strings.noRoutines
        } else {
            uiState.strengthRoutines.joinToString(" · ") { it.name }
        }
    }

    val cardioRoutinesText = remember(uiState.cardioRoutines, strings) {
        if (uiState.cardioRoutines.isEmpty()) {
            strings.noRoutines
        } else {
            uiState.cardioRoutines.joinToString(" · ") { it.name }
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { paddingValues ->
        ResponsiveContainer(
            modifier = Modifier.padding(paddingValues),
            horizontalPaddingEnabled = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding)
            ) {
            Spacer(Modifier.height(16.dp))

            GreetingSection(userName = uiState.userName, strings = strings)

            uiState.activeWorkout?.let { active ->
                Spacer(Modifier.height(16.dp))
                ActiveWorkoutCard(
                    snapshot = active,
                    onContinue = { onContinueActiveWorkout(active) },
                    onDiscard = { showDiscardDialog = true },
                    strings = strings
                )
            }

            Spacer(Modifier.height(20.dp))

            ProgressSection(
                totalWorkouts = uiState.progress.totalWorkouts,
                currentStreak = uiState.progress.currentStreak,
                isStreakActiveToday = uiState.progress.isStreakActiveToday,
                thisWeekWorkouts = uiState.progress.thisWeekWorkouts,
                strings = strings
            )

            Spacer(Modifier.height(24.dp))

            BodyHeatMap(
                muscleStatus = uiState.muscleStatus,
                plannedFocus = uiState.plannedFocus,
                isShowingRecovery = uiState.isShowingRecovery
            )

            Spacer(Modifier.height(24.dp))

            SectionHeader(title = strings.sectionStrength, subtitle = strings.sectionStrengthSubtitle)
            Spacer(Modifier.height(12.dp))
            StrengthAccessCard(
                routinesText = strengthRoutinesText,
                onClick = onNavigateToStrength
            )

            Spacer(Modifier.height(24.dp))

            SectionHeader(title = strings.sectionCardio, subtitle = strings.sectionCardioSubtitle)
            Spacer(Modifier.height(12.dp))
            CardioAccessCard(
                routinesText = cardioRoutinesText,
                onClick = onNavigateToCardio
            )

            Spacer(modifier = Modifier.navigationBarsPadding().height(100.dp))
        }
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text(if (strings is Strings.English) "Discard active workout?" else "¿Descartar entrenamiento activo?") },
            text = {
                Text(
                    if (strings is Strings.English) {
                        "Your current progress and timer will be removed."
                    } else {
                        "Se eliminarán el progreso y el temporizador actuales."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    viewModel.discardActiveWorkout()
                }) {
                    Text(if (strings is Strings.English) "Discard" else "Descartar", color = CardioRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}
}

@Composable
private fun ActiveWorkoutCard(
    snapshot: ActiveWorkoutSnapshot,
    onContinue: () -> Unit,
    onDiscard: () -> Unit,
    strings: Strings
) {
    val kind = if (snapshot is StrengthWorkoutSnapshot) {
        if (strings is Strings.English) "Strength" else "Fuerza"
    } else {
        "Cardio"
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.7f)),
        colors = CardDefaults.cardColors(containerColor = DarkCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (strings is Strings.English) "ACTIVE WORKOUT" else "ENTRENAMIENTO ACTIVO",
                style = MaterialTheme.typography.labelMedium,
                color = GymGreen,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = snapshot.routineName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = kind,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onContinue, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings is Strings.English) "Continue" else "Continuar")
                }
                OutlinedButton(onClick = onDiscard) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (strings is Strings.English) "Discard" else "Descartar")
                }
            }
        }
    }
}


@Composable
private fun GreetingSection(userName: String, strings: com.example.gym.core.util.Strings) {
    Column {
        Text(
            text = strings.greetingHello.replace("%s", userName),
            style = MaterialTheme.typography.headlineLarge,

            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = strings.greetingReady,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}


@Composable
private fun ProgressSection(
    totalWorkouts: Int,
    currentStreak: Int,
    isStreakActiveToday: Boolean,
    thisWeekWorkouts: Int,
    strings: com.example.gym.core.util.Strings
) {
    val streakColor = when {
        currentStreak > 0 && isStreakActiveToday -> CardioRed
        currentStreak > 0 -> GymBlue
        else -> TextSecondary.copy(alpha = 0.4f)
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.LocalFireDepartment,
            value = "$currentStreak",
            label = strings.statStreak,
            color = streakColor
        )
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.AutoMirrored.Filled.TrendingUp,
            value = "$thisWeekWorkouts",
            label = strings.statWeek,
            color = GymGreen
        )
        StatCard(
            modifier = Modifier.weight(1f),
            icon = Icons.Filled.Star,
            value = "$totalWorkouts",
            label = strings.statTotal,
            color = GymBlue
        )
    }
}


@Composable
private fun StatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    value: String,
    label: String,
    color: Color
) {
    Card(
        modifier = modifier,
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                fontSize = 8.sp.toNonScalingSp()
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column {
        Text(
            text = ":: ${title.uppercase()}",
            style = MaterialTheme.typography.headlineSmall,
            color = GymGreen,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun StrengthAccessCard(
    routinesText: String,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymGreen),
        colors = CardDefaults.cardColors(containerColor = DarkCard)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    tint = GymGreen,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(GymGreen)
                        )
                        Text(
                            text = if (strings is Strings.English) "TRAIN STRENGTH" else "ENTRENAR FUERZA",
                            style = MaterialTheme.typography.titleMedium,

                            color = GymGreen,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = routinesText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun CardioAccessCard(
    routinesText: String,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymOrange),
        colors = CardDefaults.cardColors(containerColor = DarkCard)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                    contentDescription = null,
                    tint = GymOrange,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(GymOrange)
                        )
                        Text(
                            text = if (strings is Strings.English) "TRAIN CARDIO" else "ENTRENAR CARDIO",
                            style = MaterialTheme.typography.titleMedium,

                            color = GymOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = routinesText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
