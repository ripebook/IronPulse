package com.example.gym.feature.cardio

import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings
import androidx.compose.ui.platform.LocalDensity
import com.example.gym.core.components.ResponsiveContainer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gym.core.theme.*
import com.example.gym.domain.model.CardioExerciseType
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.core.util.BackHandler
import com.example.gym.core.util.formatDuration
import com.example.gym.core.util.KeepScreenOn
import com.example.gym.core.util.getStringData
import com.example.gym.core.util.saveStringDataAtomically
import com.example.gym.core.util.rememberTimerNotificationPermissionController
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun CardioSelectionScreen(
    onBack: () -> Unit,
    onStartWorkout: (routineId: String) -> Unit,
    viewModel: CardioViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()
    val notificationPermission = rememberTimerNotificationPermissionController()
    var permissionExplained by remember {
        mutableStateOf(getStringData("timer_notification_permission_explained") == "true")
    }
    var pendingRoutineId by remember { mutableStateOf<String?>(null) }
    CardioSelectionContent(
        routines = uiState.availableRoutines,
        isLoading = uiState.isLoading,
        onSelectRoutine = { routineId ->
            if (notificationPermission.permissionRequired && !permissionExplained) {
                pendingRoutineId = routineId
            } else {
                onStartWorkout(routineId)
            }
        },
        onBack = onBack
    )

    if (pendingRoutineId != null) {
        AlertDialog(
            onDismissRequest = {
                permissionExplained = true
                saveStringDataAtomically("timer_notification_permission_explained", "true")
                pendingRoutineId?.let(onStartWorkout)
                pendingRoutineId = null
            },
            title = { Text(if (strings is Strings.English) "Timer notifications" else "Notificaciones del temporizador") },
            text = {
                Text(
                    if (strings is Strings.English) {
                        "Allow notifications so IronPulse can show the active timer and alert you when it finishes in the background."
                    } else {
                        "Permite las notificaciones para ver el temporizador activo y recibir el aviso cuando termine en segundo plano."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    permissionExplained = true
                    saveStringDataAtomically("timer_notification_permission_explained", "true")
                    notificationPermission.requestPermission()
                    pendingRoutineId?.let(onStartWorkout)
                    pendingRoutineId = null
                }) {
                    Text(if (strings is Strings.English) "Continue" else "Continuar")
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    permissionExplained = true
                    saveStringDataAtomically("timer_notification_permission_explained", "true")
                    pendingRoutineId?.let(onStartWorkout)
                    pendingRoutineId = null
                }) {
                    Text(if (strings is Strings.English) "Not now" else "Ahora no")
                }
            }
        )
    }
}

@Composable
fun CardioWorkoutScreen(
    routineId: String,
    onBack: () -> Unit,
    viewModel: CardioViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()

    KeepScreenOn(uiState.isWorkoutStarted)

    LaunchedEffect(routineId) {
        viewModel.selectRoutine(routineId)
    }

    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.refreshTimerDisplay()
            delay(1_000L)
        }
    }

    if (uiState.replacementRequired) {
        AlertDialog(
            onDismissRequest = {
                viewModel.dismissReplacement()
                onBack()
            },
            title = { Text(if (strings is Strings.English) "Replace active workout?" else "¿Reemplazar entrenamiento activo?") },
            text = {
                Text(
                    if (strings is Strings.English) {
                        "Starting this routine will discard the active workout and its timer."
                    } else {
                        "Iniciar esta rutina descartará el entrenamiento activo y su temporizador."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmReplacement() }) {
                    Text(if (strings is Strings.English) "Replace" else "Reemplazar", color = CardioRed)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.dismissReplacement()
                    onBack()
                }) {
                    Text(strings.cancelButton)
                }
            }
        )
        return
    }

    if (uiState.persistenceError != null) {
        AlertDialog(
            onDismissRequest = onBack,
            title = { Text(if (strings is Strings.English) "Workout not saved" else "No se guardó el entrenamiento") },
            text = {
                Text(
                    if (strings is Strings.English) {
                        "Your completed intervals are still available. Retry saving now or return home and try again later."
                    } else {
                        "Tus intervalos completados siguen disponibles. Reintenta guardarlos ahora o vuelve a Inicio para intentarlo después."
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::retryCompletion) {
                    Text(if (strings is Strings.English) "Retry" else "Reintentar")
                }
            },
            dismissButton = {
                TextButton(onClick = onBack) {
                    Text(if (strings is Strings.English) "Later" else "Después")
                }
            }
        )
    }

    when {
        uiState.isFinished -> CardioFinishedContent(
            routineName = uiState.selectedRoutine?.name.orEmpty(),
            onDone = {
                viewModel.resetSelection()
                onBack()
            }
        )
        uiState.isWorkoutStarted -> CardioWorkoutContent(
            uiState = uiState,
            onPause = viewModel::togglePause,
            onAddFiveSeconds = viewModel::addFiveSeconds,
            onSkipWarmup = viewModel::skipWarmup,
            onChangeExercise = viewModel::changeExercise,
            onFinish = viewModel::finishWorkout,
            onBack = {
                viewModel.discardWorkout()
                onBack()
            }
        )
        else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardioSelectionContent(
    routines: List<CardioRoutine>,
    isLoading: Boolean,
    onSelectRoutine: (String) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (strings is Strings.English) "Select Cardio" else "Selecciona Cardio") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, if (strings is Strings.English) "Back" else "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        ResponsiveContainer(
            modifier = Modifier.padding(paddingValues),
            horizontalPaddingEnabled = false
        ) {
            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                if (routines.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.DirectionsRun,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(64.dp)
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (strings is Strings.English) "You don't have cardio routines" else "No tienes rutinas de cardio",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (strings is Strings.English) "Go to Settings to create or import cardio routines." else "Ve a Ajustes para crear o importar rutinas de cardio.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        items(routines, key = { routine -> routine.id }) { routine ->
                            CardioRoutineCard(
                                routine = routine,
                                onClick = { onSelectRoutine(routine.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CardioRoutineCard(
    routine: CardioRoutine,
    onClick: () -> Unit
) {
    val strings = LocalStrings.current
    val icon = when {
        routine.name.contains("HIIT", ignoreCase = true) -> Icons.Filled.LocalFireDepartment
        routine.name.contains("Tabata", ignoreCase = true) -> Icons.Filled.Bolt
        else -> Icons.AutoMirrored.Filled.DirectionsRun
    }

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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = GymOrange,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = routine.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    val totalMin = routine.totalDurationSeconds / 60
                    val exerciseCount = routine.exercises.count {
                        it.type == CardioExerciseType.WORK
                    }
                    Text(
                        text = "${totalMin} ${strings.statsMin.uppercase()} // ${exerciseCount} ${if (strings is Strings.English) "INTERVALS" else "INTERVALOS"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = if (strings is Strings.English) "Start" else "Iniciar",
                    tint = GymOrange,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CardioWorkoutContent(
    uiState: CardioUiState,
    onPause: () -> Unit,
    onAddFiveSeconds: () -> Unit,
    onSkipWarmup: () -> Unit,
    onChangeExercise: () -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalStrings.current
    val currentExercise = uiState.currentExercise
    var showExitDialog by remember { mutableStateOf(false) }
    var showFinishConfirmationDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = true) {
        if (showExitDialog || showFinishConfirmationDialog) {
            showExitDialog = false
            showFinishConfirmationDialog = false
        } else {
            showExitDialog = true
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progress,
        animationSpec = tween(durationMillis = 300),
        label = "progress"
    )

    val progressColor = when (currentExercise?.type) {
        CardioExerciseType.WARMUP -> GymOrange
        CardioExerciseType.WORK -> CardioRed
        CardioExerciseType.REST -> GymGreen
        CardioExerciseType.COOLDOWN -> GymBlue
        null -> GymGreen
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(uiState.selectedRoutine?.name ?: "") },
                navigationIcon = {
                    IconButton(onClick = { showExitDialog = true }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, if (strings is Strings.English) "Back" else "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        ResponsiveContainer(
            modifier = Modifier.padding(paddingValues),
            horizontalPaddingEnabled = false
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
            Spacer(Modifier.height(8.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = currentExercise?.name ?: "",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    lineHeight = 36.sp
                )
                Spacer(Modifier.height(4.dp))
                val phaseText = when (currentExercise?.type) {
                    CardioExerciseType.WARMUP -> if (strings is Strings.English) "Warmup" else "Calentamiento"
                    CardioExerciseType.WORK -> if (strings is Strings.English) "Work" else "Trabajo"
                    CardioExerciseType.REST -> strings.statsRest
                    CardioExerciseType.COOLDOWN -> if (strings is Strings.English) "Cooldown" else "Enfriamiento"
                    null -> ""
                }
                Text(
                    text = phaseText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(LocalGymDimensions.current.circularTimerSize)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 12.dp.toPx()
                    val radius = (size.minDimension - strokeWidth) / 2
                    val topLeft = Offset(
                        (size.width - radius * 2) / 2,
                        (size.height - radius * 2) / 2
                    )
                    val arcSize = Size(radius * 2, radius * 2)

                    drawArc(
                        color = progressColor.copy(alpha = 0.15f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )

                    drawArc(
                        color = progressColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(0.8f),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxFontSize = with(LocalDensity.current) {
                            (maxWidth * 0.28f).toSp()
                        }
                        val baseFontSize = MaterialTheme.typography.displayMedium.fontSize
                        val timerFontSize = if (maxFontSize.value < baseFontSize.value) maxFontSize else baseFontSize
                        Text(
                            text = formatDuration(uiState.remainingSeconds),
                            style = MaterialTheme.typography.displayMedium.copy(fontSize = timerFontSize),
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = "${if (strings is Strings.English) "OF" else "DE"} ${formatDuration(currentExercise?.durationSeconds ?: 0)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            val nextExercise = uiState.selectedRoutine?.exercises?.getOrNull(uiState.currentExerciseIndex + 1)
            if (nextExercise != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Text(
                        text = if (strings is Strings.English) "NEXT" else "SIGUIENTE",
                        style = MaterialTheme.typography.labelSmall,
                        color = progressColor,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = nextExercise.name.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Spacer(Modifier.height(44.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${if (strings is Strings.English) "EXERCISE" else "EJERCICIO"} ${uiState.currentExerciseIndex + 1} ${if (strings is Strings.English) "OF" else "DE"} ${uiState.totalExercises}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { uiState.overallProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                    color = progressColor,
                    trackColor = DarkSurfaceVariant,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    Button(
                        onClick = onPause,
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, progressColor),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = progressColor
                        ),
                        modifier = Modifier.size(56.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = if (uiState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = if (uiState.isPaused) (if (strings is Strings.English) "Resume" else "Reanudar") else (if (strings is Strings.English) "Pause" else "Pausar"),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.width(24.dp))

                    Button(
                        onClick = onChangeExercise,
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, TextSecondary),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = TextSecondary
                        ),
                        modifier = Modifier.size(44.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = if (strings is Strings.English) "Next" else "Siguiente",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onAddFiveSeconds,
                        modifier = Modifier.height(36.dp),
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, progressColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = progressColor)
                    ) {
                        Text("+5S")
                    }

                    if (currentExercise?.type == CardioExerciseType.WARMUP) {
                        Spacer(Modifier.width(12.dp))
                        OutlinedButton(
                            onClick = onSkipWarmup,
                            modifier = Modifier.height(36.dp),
                            shape = androidx.compose.ui.graphics.RectangleShape,
                            border = BorderStroke(1.dp, progressColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = progressColor)
                        ) {
                            Icon(Icons.Filled.FastForward, if (strings is Strings.English) "Skip" else "Saltar", Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (strings is Strings.English) "SKIP WARMUP" else "SALTAR CALENTAMIENTO")
                        }
                    }
                }

                Button(
                    onClick = { showFinishConfirmationDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = androidx.compose.ui.graphics.RectangleShape,
                    border = BorderStroke(1.dp, CardioRed),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkSurface,
                        contentColor = CardioRed
                    )
                ) {
                    Icon(Icons.Filled.Stop, if (strings is Strings.English) "Finish" else "Finalizar", Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (strings is Strings.English) "FINISH ROUTINE" else "FINALIZAR RUTINA", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(strings.exitRoutineDialogTitle) },
            text = { Text(strings.exitRoutineDialogDesc) },

            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onBack()
                }) {
                    Text(strings.exitButton, color = CardioRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }

    if (showFinishConfirmationDialog) {
        AlertDialog(
            onDismissRequest = { showFinishConfirmationDialog = false },
            title = { Text(if (strings is Strings.English) "Finish Routine" else "Finalizar rutina") },
            text = { Text(if (strings is Strings.English) "Are you sure you want to finish the current routine?" else "¿Estás seguro de que quieres finalizar la rutina actual?") },
            confirmButton = {
                TextButton(onClick = {
                    showFinishConfirmationDialog = false
                    onFinish()
                }) {
                    Text(if (strings is Strings.English) "Finish" else "Finalizar", color = CardioRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishConfirmationDialog = false }) {
                    Text(strings.cancelButton)
                }
            }
        )
    }
}
}


@Composable
private fun CardioFinishedContent(
    routineName: String,
    onDone: () -> Unit
) {
    val strings = LocalStrings.current
    val dimensions = LocalGymDimensions.current
    ResponsiveContainer(
        horizontalPaddingEnabled = false
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(dimensions.spacingLarge)
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (strings is Strings.English) "Routine Completed" else "Rutina Completada",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = routineName,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(32.dp))
                Button(
                    onClick = onDone,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = androidx.compose.ui.graphics.RectangleShape,
                    border = BorderStroke(1.dp, GymGreen),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DarkSurface,
                        contentColor = GymGreen
                    )
                ) {
                    Text(if (strings is Strings.English) "BACK TO HOME" else "VOLVER AL INICIO", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
