package com.example.gym.feature.strength

import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings
import androidx.compose.ui.platform.LocalDensity
import com.example.gym.core.components.ResponsiveContainer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gym.core.theme.*
import com.example.gym.domain.model.Exercise
import com.example.gym.domain.model.ExerciseSet
import com.example.gym.domain.model.toSpanishName
import com.example.gym.domain.model.MuscleGroup
import com.example.gym.domain.model.SetStatus
import com.example.gym.domain.model.summarizeStrengthWorkout
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import com.example.gym.feature.dashboard.components.BodyHighlightSilhouette
import com.example.gym.core.util.BackHandler
import com.example.gym.core.util.formatDuration
import com.example.gym.core.util.KeepScreenOn
import com.example.gym.core.util.getStringData
import com.example.gym.core.util.saveStringDataAtomically
import com.example.gym.core.util.rememberTimerNotificationPermissionController
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthWorkoutScreen(
    routineId: String,
    onBack: () -> Unit,
    viewModel: StrengthWorkoutViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()


    LaunchedEffect(routineId) {
        viewModel.loadRoutine(routineId)
    }

    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.refreshTimerDisplay()
            delay(1_000L)
        }
    }

    var showExitDialog by remember { mutableStateOf(false) }
    val notificationPermission = rememberTimerNotificationPermissionController()
    var permissionExplained by remember {
        mutableStateOf(getStringData("timer_notification_permission_explained") == "true")
    }
    var pendingTimerAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val runWithTimerPermission: ((() -> Unit) -> Unit) = { action ->
        if (notificationPermission.permissionRequired && !permissionExplained) {
            pendingTimerAction = action
        } else {
            action()
        }
    }

    KeepScreenOn(
        uiState.isRestTimerRunning ||
            uiState.activeTimedExerciseId != null && !uiState.isTimedExercisePaused
    )

    BackHandler(enabled = true) {
        if (uiState.isFinished) {
            onBack()
        } else if (showExitDialog) {
            showExitDialog = false
        } else {
            showExitDialog = true
        }
    }

    val routine = uiState.routine
    val currentDay = routine?.days?.getOrNull(uiState.currentDayIndex)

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
                TextButton(onClick = viewModel::confirmReplacement) {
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
                        "Your progress is still available. Retry saving now or return home and try again later."
                    } else {
                        "Tu progreso sigue disponible. Reintenta guardarlo ahora o vuelve a Inicio para intentarlo después."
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

    if (uiState.isFinished) {
        val summary = remember(routine, uiState.currentDayIndex, uiState.setStatuses) {
            routine?.let { summarizeStrengthWorkout(it, uiState.currentDayIndex, uiState.setStatuses) }
        }
        StrengthFinishedContent(
            routineName = routine?.name ?: "",
            dayName = currentDay?.name ?: "",
            completedSetsCount = summary?.setsCompleted ?: 0,
            partialSetsCount = summary?.setsPartial ?: 0,
            skippedSetsCount = summary?.setsSkipped ?: 0,
            totalSetsCount = summary?.totalSets ?: 0,
            onDone = onBack
        )
    } else {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = routine?.name ?: (if (strings is Strings.English) "Loading..." else "Cargando..."),
                                style = MaterialTheme.typography.titleMedium
                            )
                            currentDay?.let {
                                Text(
                                    text = "${if (strings is Strings.English) "Day" else "Día"} ${it.dayNumber}: ${it.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { showExitDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, if (strings is Strings.English) "Back" else "Volver")
                        }
                    },
                    actions = {

                        RestTimerBadge(
                            seconds = uiState.restTimerSeconds,
                            isRunning = uiState.isRestTimerRunning,
                            onReset = { viewModel.resetRestTimer() }
                        )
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
                ) {
                routine?.let {
                    val isDayChangeEnabled = uiState.setStatuses.values.all { it.isEmpty() }
                    DayNavigator(
                        currentDay = uiState.currentDayIndex + 1,
                        totalDays = it.days.size,
                        currentDayName = currentDay?.name ?: "",
                        isChangeEnabled = isDayChangeEnabled,
                        onPrevious = { viewModel.previousDay() },
                        onNext = { viewModel.nextDay() }
                    )
                    Spacer(Modifier.height(16.dp))
                }

                val routineProgress = remember(uiState.setStatuses, currentDay) {
                    if (currentDay == null) 0f
                    else {
                        val exercises = currentDay.exercises
                        val totalSets = exercises.sumOf { it.sets.size }
                        if (totalSets == 0) 0f
                        else {
                            var totalScore = 0f
                            for (exercise in exercises) {
                                val exerciseStatuses = uiState.setStatuses[exercise.id] ?: emptyMap()
                                for (set in exercise.sets) {
                                    val status = exerciseStatuses[set.setNumber]
                                    val score = when (status) {
                                        SetStatus.COMPLETED -> 1.0f
                                        SetStatus.PARTIAL -> 0.5f
                                        SetStatus.SKIPPED -> 0.0f
                                        null -> 0.0f
                                    }
                                    totalScore += score
                                }
                            }
                            totalScore / totalSets
                        }
                    }
                }

                val hasAnyProcessed = remember(uiState.setStatuses, currentDay) {
                    currentDay?.exercises?.any { ex ->
                        val statuses = uiState.setStatuses[ex.id]
                        statuses != null && statuses.isNotEmpty()
                    } ?: false
                }

                MoodFaceIndicator(
                    progress = routineProgress,
                    hasAnyProcessed = hasAnyProcessed,
                    modifier = Modifier.padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding)
                )

                Spacer(Modifier.height(16.dp))

                if (uiState.isLoading) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else {


                    val groupedItems = remember(currentDay?.exercises) {
                        groupWorkoutExercises(currentDay?.exercises ?: emptyList())
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp)
                    ) {
                        items(groupedItems.size, key = { idx ->
                            when (val item = groupedItems[idx]) {
                                is WorkoutGroupItem.Single -> item.exercise.id
                                is WorkoutGroupItem.Superset -> item.groupId
                            }
                        }) { idx ->
                            when (val item = groupedItems[idx]) {
                                is WorkoutGroupItem.Single -> {
                                    val exercise = item.exercise
                                    val completedSets = uiState.completedSets[exercise.id] ?: emptySet()
                                    val enabledSets = uiState.enabledSets[exercise.id] ?: emptySet()
                                    val exerciseStatuses = uiState.setStatuses[exercise.id] ?: emptyMap()
                                    if (exercise.isTimed) {
                                        TimedExerciseCard(
                                            exercise = exercise,
                                            completedSets = completedSets,
                                            enabledSets = enabledSets,
                                            setStatuses = exerciseStatuses,
                                            showBodyHighlight = uiState.showBodyHighlight,
                                            uiState = uiState,
                                            onStart = { runWithTimerPermission { viewModel.startTimedExercise(exercise.id) } },
                                            onStop = { viewModel.stopTimedExercise() },
                                            onPause = { viewModel.pauseTimedExercise() },
                                            onResume = { viewModel.resumeTimedExercise() },
                                            onSkip = { viewModel.skipTimedExercise(exercise.id) }
                                        )
                                    } else if (exercise.sets.any { it.isDropSet }) {
                                        DropSetCard(
                                            exercise = exercise,
                                            setStatuses = exerciseStatuses,
                                            enabledSets = enabledSets,
                                            showBodyHighlight = uiState.showBodyHighlight,
                                            onSetToggle = { setNum ->
                                                if (!exerciseStatuses.containsKey(setNum)) {
                                                    runWithTimerPermission { viewModel.completeSet(exercise.id, setNum) }
                                                }
                                            },
                                            onSetReset = { setNum ->
                                                viewModel.uncompleteSet(exercise.id, setNum)
                                            },
                                            onSetStatusChange = { setNum, newStatus ->
                                                runWithTimerPermission { viewModel.markSetStatus(exercise.id, setNum, newStatus) }
                                            }
                                        )
                                    } else {
                                        ExerciseCard(
                                            exercise = exercise,
                                            setStatuses = exerciseStatuses,
                                            enabledSets = enabledSets,
                                            showBodyHighlight = uiState.showBodyHighlight,
                                            onSetToggle = { setNum ->
                                                if (!exerciseStatuses.containsKey(setNum)) {
                                                    runWithTimerPermission { viewModel.completeSet(exercise.id, setNum) }
                                                }
                                            },
                                            onSetReset = { setNum ->
                                                viewModel.uncompleteSet(exercise.id, setNum)
                                            },
                                            onSetStatusChange = { setNum, newStatus ->
                                                runWithTimerPermission { viewModel.markSetStatus(exercise.id, setNum, newStatus) }
                                            }
                                        )
                                    }
                                }
                                is WorkoutGroupItem.Superset -> {
                                    val enabledSetsMap = uiState.enabledSets
                                    SupersetCard(
                                        groupId = item.groupId,
                                        exercises = item.exercises,
                                        setStatusesMap = uiState.setStatuses,
                                        enabledSetsMap = enabledSetsMap,
                                        showBodyHighlight = uiState.showBodyHighlight,
                                        onSetToggle = { exerciseId, setNum ->
                                            val statuses = uiState.setStatuses[exerciseId] ?: emptyMap()
                                            if (!statuses.containsKey(setNum)) {
                                                runWithTimerPermission { viewModel.completeSet(exerciseId, setNum) }
                                            }
                                        },
                                        onSetReset = { exerciseId, setNum ->
                                            viewModel.uncompleteSet(exerciseId, setNum)
                                        },
                                        onSetStatusChange = { exerciseId, setNum, newStatus ->
                                            runWithTimerPermission { viewModel.markSetStatus(exerciseId, setNum, newStatus) }
                                        }
                                    )
                                }
                            }
                        }
                    }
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
                        viewModel.discardWorkout()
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

        if (pendingTimerAction != null) {
            AlertDialog(
                onDismissRequest = {
                    permissionExplained = true
                    saveStringDataAtomically("timer_notification_permission_explained", "true")
                    pendingTimerAction?.invoke()
                    pendingTimerAction = null
                },
                title = {
                    Text(if (strings is Strings.English) "Timer notifications" else "Notificaciones del temporizador")
                },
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
                        pendingTimerAction?.invoke()
                        pendingTimerAction = null
                    }) {
                        Text(if (strings is Strings.English) "Continue" else "Continuar")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        permissionExplained = true
                        saveStringDataAtomically("timer_notification_permission_explained", "true")
                        pendingTimerAction?.invoke()
                        pendingTimerAction = null
                    }) {
                        Text(if (strings is Strings.English) "Not now" else "Ahora no")
                    }
                }
            )
        }
    }
}

@Composable
private fun StrengthFinishedContent(
    routineName: String,
    dayName: String,
    completedSetsCount: Int,
    partialSetsCount: Int,
    skippedSetsCount: Int,
    totalSetsCount: Int,
    onDone: () -> Unit
) {
    val strings = LocalStrings.current
    val progress = if (totalSetsCount == 0) 0f else (completedSetsCount * 1.0f + partialSetsCount * 0.5f) / totalSetsCount

    val face = when {
        progress >= 0.8f -> "[^_^]"
        progress >= 0.4f -> "[-_-]"
        else -> "[T_T]"
    }

    val color = when {
        progress >= 0.8f -> GymGreen
        progress >= 0.4f -> WarningAmber
        else -> GymBlue
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(64.dp)
            )
            Text(
                text = if (strings is Strings.English) "Day Completed" else "Día Completado",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = routineName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (dayName.isNotEmpty()) {
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = color,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(Modifier.height(16.dp))

            // ASCII Mood Face
            Text(
                text = face,
                color = color,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold
            )

            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .border(1.dp, color.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
                    .padding(1.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(progress)
                        .background(color)
                )
            }

            Text(
                text = "${(progress * 100).toInt()}% ${if (strings is Strings.English) "PERFORMANCE" else "RENDIMIENTO"}",
                color = color,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )

            // Summary Info
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (strings is Strings.English) "$completedSetsCount of $totalSetsCount sets completed" else "$completedSetsCount de $totalSetsCount series completadas",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
                if (partialSetsCount > 0) {
                    Text(
                        text = if (strings is Strings.English) "$partialSetsCount sets partially completed" else "$partialSetsCount series parcialmente completadas",
                        color = WarningAmber,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (skippedSetsCount > 0) {
                    Text(
                        text = if (strings is Strings.English) "$skippedSetsCount sets skipped" else "$skippedSetsCount series saltadas",
                        color = GymBlue,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onDone,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = androidx.compose.ui.graphics.RectangleShape,
                border = BorderStroke(1.dp, color),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DarkSurface,
                    contentColor = color
                )
            ) {
                Text(if (strings is Strings.English) "BACK TO HOME" else "VOLVER AL INICIO", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun RestTimerBadge(
    seconds: Int,
    isRunning: Boolean,
    onReset: () -> Unit
) {
    val strings = LocalStrings.current
    if (isRunning || seconds > 0) {
        val timerColor by animateColorAsState(
            targetValue = when {
                seconds <= 10 -> CardioRed
                seconds <= 30 -> WarningAmber
                else -> GymGreen
            },
            label = "timerColor"
        )

        Surface(
            modifier = Modifier
                .padding(end = 8.dp)
                .clickable { onReset() },
            shape = androidx.compose.ui.graphics.RectangleShape,
            border = BorderStroke(1.dp, timerColor),
            color = DarkSurface
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Timer,
                    contentDescription = strings.statsRest,
                    tint = timerColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = formatDuration(seconds),
                    style = MaterialTheme.typography.labelLarge,
                    color = timerColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private sealed class WorkoutGroupItem {
    data class Single(val exercise: Exercise) : WorkoutGroupItem()
    data class Superset(val groupId: String, val exercises: List<Exercise>) : WorkoutGroupItem()
}

private fun groupWorkoutExercises(exercises: List<Exercise>): List<WorkoutGroupItem> {
    val items = mutableListOf<WorkoutGroupItem>()
    var i = 0
    while (i < exercises.size) {
        val ex = exercises[i]
        if (ex.supersetGroupId != null) {
            val groupId = ex.supersetGroupId
            val group = mutableListOf(ex)
            var j = i + 1
            while (j < exercises.size && exercises[j].supersetGroupId == groupId) {
                group.add(exercises[j])
                j++
            }
            items.add(WorkoutGroupItem.Superset(groupId, group))
            i = j
        } else {
            items.add(WorkoutGroupItem.Single(ex))
            i++
        }
    }
    return items
}

@Composable
private fun SupersetCard(
    groupId: String,
    exercises: List<Exercise>,
    setStatusesMap: Map<String, Map<Int, SetStatus>>,
    enabledSetsMap: Map<String, Set<Int>>,
    showBodyHighlight: Boolean,
    onSetToggle: (String, Int) -> Unit,
    onSetReset: (String, Int) -> Unit,
    onSetStatusChange: (String, Int, SetStatus) -> Unit
) {
    val strings = LocalStrings.current
    val allSetsAcrossExercises = exercises.flatMap { ex ->
        val statuses = setStatusesMap[ex.id] ?: emptyMap()
        ex.sets.map { set -> statuses[set.setNumber] }
    }
    val isAllSkipped = allSetsAcrossExercises.isNotEmpty() && allSetsAcrossExercises.all { it == SetStatus.SKIPPED }
    val cardBorderColor = if (isAllSkipped) GymBlue.copy(alpha = 0.5f) else GymGreen
    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, cardBorderColor),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        modifier = Modifier.fillMaxWidth().then(if (isAllSkipped) Modifier.alpha(0.6f) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            val firstExercise = exercises.firstOrNull()
            if (firstExercise != null) {
                val firstStatuses = setStatusesMap[firstExercise.id] ?: emptyMap()
                val isFirstAllSkipped = firstStatuses.isNotEmpty() && firstStatuses.size == firstExercise.sets.size && firstStatuses.values.all { it == SetStatus.SKIPPED }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (isFirstAllSkipped && !isAllSkipped) Modifier.alpha(0.6f) else Modifier)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = if (strings is Strings.English) "Superset" else "Súper-serie",
                                tint = if (isAllSkipped) GymBlue else GymGreen,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (strings is Strings.English) "SUPERSET" else "SÚPER-SERIE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAllSkipped) GymBlue else GymGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = firstExercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isFirstAllSkipped) GymBlue.copy(alpha = 0.6f) else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (firstExercise.notes.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = firstExercise.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = firstExercise.muscleGroup.toSpanishName().uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isFirstAllSkipped) GymBlue else GymGreen
                        )
                    }

                    if (showBodyHighlight) {
                        val muscles = exercises.map { it.muscleGroup }.toSet()
                        Row(
                            modifier = Modifier.padding(start = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                                BodyHighlightSilhouette(
                                    isFront = true,
                                    highlightedMuscles = muscles
                                )
                            }
                            Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                                BodyHighlightSilhouette(
                                    isFront = false,
                                    highlightedMuscles = muscles
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                val isFirstAllSkippedContainer = firstStatuses.isNotEmpty() && firstStatuses.size == firstExercise.sets.size && firstStatuses.values.all { it == SetStatus.SKIPPED }
                Column(
                    modifier = Modifier.then(if (isFirstAllSkippedContainer && !isAllSkipped) Modifier.alpha(0.6f) else Modifier)
                ) {
                    firstExercise.sets.forEach { set ->
                        val status = firstStatuses[set.setNumber]
                        val isEnabled = enabledSetsMap[firstExercise.id]?.contains(set.setNumber) == true
                        SetRow(
                            set = set,
                            status = status,
                            isEnabled = isEnabled,
                            onToggle = { onSetToggle(firstExercise.id, set.setNumber) },
                            onReset = { onSetReset(firstExercise.id, set.setNumber) },
                            onStatusChange = { newStatus -> onSetStatusChange(firstExercise.id, set.setNumber, newStatus) }
                        )
                        if (set != firstExercise.sets.last()) {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }

            if (exercises.size > 1) {
                exercises.subList(1, exercises.size).forEach { exercise ->
                    val exerciseStatuses = setStatusesMap[exercise.id] ?: emptyMap()
                    val isExerciseAllSkipped = exerciseStatuses.isNotEmpty() && exerciseStatuses.size == exercise.sets.size && exerciseStatuses.values.all { it == SetStatus.SKIPPED }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = GymGreen.copy(alpha = 0.2f)
                    )

                    Column(
                        modifier = Modifier.then(if (isExerciseAllSkipped && !isAllSkipped) Modifier.alpha(0.6f) else Modifier)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isExerciseAllSkipped) GymBlue.copy(alpha = 0.6f) else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (exercise.notes.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = exercise.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = exercise.muscleGroup.toSpanishName().uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isExerciseAllSkipped) GymBlue else GymGreen
                        )

                        Spacer(Modifier.height(12.dp))

                        exercise.sets.forEach { set ->
                            val status = exerciseStatuses[set.setNumber]
                            val isEnabled = enabledSetsMap[exercise.id]?.contains(set.setNumber) == true
                            SetRow(
                                set = set,
                                status = status,
                                isEnabled = isEnabled,
                                onToggle = { onSetToggle(exercise.id, set.setNumber) },
                                onReset = { onSetReset(exercise.id, set.setNumber) },
                                onStatusChange = { newStatus -> onSetStatusChange(exercise.id, set.setNumber, newStatus) }
                            )
                            if (set != exercise.sets.last()) {
                                Spacer(Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DropSetCard(
    exercise: Exercise,
    setStatuses: Map<Int, SetStatus>,
    enabledSets: Set<Int>,
    showBodyHighlight: Boolean,
    onSetToggle: (Int) -> Unit,
    onSetReset: (Int) -> Unit,
    onSetStatusChange: (Int, SetStatus) -> Unit
) {
    val isAllSkipped = setStatuses.isNotEmpty() && setStatuses.size == exercise.sets.size && setStatuses.values.all { it == SetStatus.SKIPPED }
    val borderColor = if (isAllSkipped) GymBlue.copy(alpha = 0.5f) else GymOrange
    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        modifier = Modifier.fillMaxWidth().then(if (isAllSkipped) Modifier.alpha(0.6f) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = "Serie Drop",
                            tint = if (isAllSkipped) GymBlue else GymOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "DROP-SET",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAllSkipped) GymBlue else GymOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isAllSkipped) GymBlue.copy(alpha = 0.6f) else TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (exercise.notes.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = exercise.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = exercise.muscleGroup.toSpanishName().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isAllSkipped) GymBlue else GymOrange
                    )
                }

                if (showBodyHighlight) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                            BodyHighlightSilhouette(
                                isFront = true,
                                highlightedMuscles = setOf(exercise.muscleGroup)
                            )
                        }
                        Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                            BodyHighlightSilhouette(
                                isFront = false,
                                highlightedMuscles = setOf(exercise.muscleGroup)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            exercise.sets.forEach { set ->
                val status = setStatuses[set.setNumber]
                val isEnabled = enabledSets.contains(set.setNumber)
                SetRow(
                    set = set,
                    status = status,
                    isEnabled = isEnabled,
                    onToggle = { onSetToggle(set.setNumber) },
                    onReset = { onSetReset(set.setNumber) },
                    onStatusChange = { newStatus -> onSetStatusChange(set.setNumber, newStatus) }
                )
                if (set != exercise.sets.last()) {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun ExerciseCard(
    exercise: Exercise,
    setStatuses: Map<Int, SetStatus>,
    enabledSets: Set<Int>,
    showBodyHighlight: Boolean,
    onSetToggle: (Int) -> Unit,
    onSetReset: (Int) -> Unit,
    onSetStatusChange: (Int, SetStatus) -> Unit
) {
    val isAllSkipped = setStatuses.isNotEmpty() && setStatuses.size == exercise.sets.size && setStatuses.values.all { it == SetStatus.SKIPPED }
    val borderColor = if (isAllSkipped) GymBlue.copy(alpha = 0.5f) else GymGreen.copy(alpha = 0.5f)
    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        modifier = Modifier.then(if (isAllSkipped) Modifier.alpha(0.6f) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (exercise.notes.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = exercise.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = exercise.muscleGroup.toSpanishName().uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = GymGreen
                    )
                }

                if (showBodyHighlight) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                            BodyHighlightSilhouette(
                                isFront = true,
                                highlightedMuscles = setOf(exercise.muscleGroup)
                            )
                        }
                        Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                            BodyHighlightSilhouette(
                                isFront = false,
                                highlightedMuscles = setOf(exercise.muscleGroup)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            exercise.sets.forEach { set ->
                val status = setStatuses[set.setNumber]
                val isEnabled = enabledSets.contains(set.setNumber)
                SetRow(
                    set = set,
                    status = status,
                    isEnabled = isEnabled,
                    onToggle = { onSetToggle(set.setNumber) },
                    onReset = { onSetReset(set.setNumber) },
                    onStatusChange = { newStatus -> onSetStatusChange(set.setNumber, newStatus) }
                )
                if (set != exercise.sets.last()) {
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun SetRow(
    set: ExerciseSet,
    status: SetStatus?,
    isEnabled: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onStatusChange: (SetStatus) -> Unit
) {
    val strings = LocalStrings.current
    val isCompleted = status == SetStatus.COMPLETED
    val isPartial = status == SetStatus.PARTIAL
    val isSkipped = status == SetStatus.SKIPPED

    val bgColor by animateColorAsState(
        targetValue = when {
            isCompleted -> GymGreen.copy(alpha = 0.08f)
            isPartial -> WarningAmber.copy(alpha = 0.08f)
            isSkipped -> GymBlue.copy(alpha = 0.04f)
            !isEnabled -> Color.Transparent
            else -> Color.Transparent
        },
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "setBgColor"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.ui.graphics.RectangleShape)
            .background(bgColor)
            .then(
                when {
                    isCompleted -> Modifier.border(1.dp, GymGreen, androidx.compose.ui.graphics.RectangleShape)
                    isPartial -> Modifier.border(1.dp, WarningAmber, androidx.compose.ui.graphics.RectangleShape)
                    isSkipped -> Modifier.border(1.dp, GymBlue.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
                    isEnabled -> Modifier.border(1.dp, GymGreen.copy(alpha = 0.2f), androidx.compose.ui.graphics.RectangleShape)
                    else -> Modifier.border(1.dp, TextSecondary.copy(alpha = 0.1f), androidx.compose.ui.graphics.RectangleShape)
                }
            )
            .clickable(enabled = isEnabled && status == null) { onToggle() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .then(
                    when {
                        isCompleted -> Modifier
                            .background(GymGreen, androidx.compose.ui.graphics.RectangleShape)
                            .padding(3.dp)
                            .background(DarkCard, androidx.compose.ui.graphics.RectangleShape)
                            .padding(2.dp)
                            .background(GymGreen, androidx.compose.ui.graphics.RectangleShape)
                        isPartial -> Modifier
                            .border(1.dp, WarningAmber, androidx.compose.ui.graphics.RectangleShape)
                            .background(WarningAmber.copy(alpha = 0.2f), androidx.compose.ui.graphics.RectangleShape)
                        isSkipped -> Modifier
                            .border(1.dp, GymBlue.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
                        isEnabled -> Modifier.border(1.dp, GymGreen, androidx.compose.ui.graphics.RectangleShape)
                        else -> Modifier.border(1.dp, TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            when {
                isPartial -> {
                    Icon(
                        imageVector = Icons.Filled.Remove,
                        contentDescription = "Parcial",
                        tint = WarningAmber,
                        modifier = Modifier.size(12.dp)
                    )
                }
                isSkipped -> {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Saltada",
                        tint = GymBlue,
                        modifier = Modifier.size(12.dp)
                    )
                }
                !isEnabled -> {
                    Icon(
                        Icons.Filled.Lock,
                        contentDescription = if (strings is Strings.English) "Locked" else "Bloqueada",
                        tint = TextSecondary.copy(alpha = 0.3f),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        val labelText = "${if (strings is Strings.English) "SET" else "SERIE"} ${set.setNumber}"
        val labelColor = when {
            isSkipped -> GymBlue.copy(alpha = 0.4f)
            isEnabled -> TextPrimary
            else -> TextSecondary.copy(alpha = 0.4f)
        }
        val labelWeight = FontWeight.Medium

        Text(
            text = labelText,
            style = MaterialTheme.typography.bodyMedium,
            color = labelColor,
            fontWeight = labelWeight,
            modifier = Modifier.width(84.dp)
        )

        Text(
            text = if (set.targetReps == 0) (if (strings is Strings.English) "TO FAILURE" else "AL FALLO") else "${set.targetReps} REPS",
            style = MaterialTheme.typography.bodyMedium,
            color = when {
                isSkipped -> GymBlue.copy(alpha = 0.4f)
                isEnabled -> TextPrimary
                else -> TextSecondary.copy(alpha = 0.4f)
            },
            modifier = Modifier.weight(1f)
        )

        if (isEnabled) {
            var menuExpanded by remember { mutableStateOf(false) }
            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = "Opciones de serie",
                        tint = TextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    modifier = Modifier
                        .background(DarkCard)
                        .border(1.dp, GymGreen.copy(alpha = 0.4f), androidx.compose.ui.graphics.RectangleShape)
                ) {
                    DropdownMenuItem(
                        text = { Text("No completada (Parcial)", color = WarningAmber) },
                        onClick = {
                            onStatusChange(SetStatus.PARTIAL)
                            menuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("No realizada (Saltada)", color = GymBlue) },
                        onClick = {
                            onStatusChange(SetStatus.SKIPPED)
                            menuExpanded = false
                        }
                    )
                    if (status != null) {
                        DropdownMenuItem(
                            text = { Text("Desmarcar / Reiniciar", color = TextSecondary) },
                            onClick = {
                                onReset()
                                menuExpanded = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayNavigator(
    currentDay: Int,
    totalDays: Int,
    currentDayName: String,
    isChangeEnabled: Boolean,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        color = DarkSurface,
        border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                enabled = isChangeEnabled && currentDay > 1
            ) {
                Icon(Icons.Filled.ChevronLeft, "Día anterior", tint = if (isChangeEnabled && currentDay > 1) GymGreen else TextSecondary.copy(alpha = 0.3f))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "DÍA $currentDay DE $totalDays",
                    style = MaterialTheme.typography.titleSmall,
                    color = GymGreen,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currentDayName.uppercase(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            IconButton(
                onClick = onNext,
                enabled = isChangeEnabled && currentDay < totalDays
            ) {
                Icon(Icons.Filled.ChevronRight, "Día siguiente", tint = if (isChangeEnabled && currentDay < totalDays) GymGreen else TextSecondary.copy(alpha = 0.3f))
            }
        }
    }
}

@Composable
private fun MoodFaceIndicator(
    progress: Float,
    hasAnyProcessed: Boolean,
    modifier: Modifier = Modifier
) {
    val face = when {
        !hasAnyProcessed -> "[•_•]"
        progress >= 0.8f -> "[^_^]"
        progress >= 0.4f -> "[-_-]"
        else -> "[T_T]"
    }
    
    val color = when {
        !hasAnyProcessed -> TextSecondary
        progress >= 0.8f -> GymGreen
        progress >= 0.4f -> WarningAmber
        else -> GymBlue
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, color.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
            .padding(vertical = 12.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = face,
            color = color,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TimedExerciseCard(
    exercise: Exercise,
    completedSets: Set<Int>,
    enabledSets: Set<Int>,
    setStatuses: Map<Int, SetStatus>,
    showBodyHighlight: Boolean,
    uiState: StrengthWorkoutUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkip: () -> Unit
) {
    val strings = LocalStrings.current
    val isActive = uiState.activeTimedExerciseId == exercise.id
    val isEnabled = enabledSets.isNotEmpty()
    val isAllSkipped = setStatuses.isNotEmpty() && setStatuses.size == exercise.sets.size && setStatuses.values.all { it == SetStatus.SKIPPED }

    val borderColor by animateColorAsState(
        targetValue = when {
            isAllSkipped -> GymBlue.copy(alpha = 0.5f)
            isActive && uiState.isActiveTimedOnRest -> WarningAmber
            isActive -> GymGreen
            else -> GymGreen.copy(alpha = 0.5f)
        },
        label = "timedCardBorderColor"
    )

    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        modifier = Modifier.fillMaxWidth().then(if (isAllSkipped) Modifier.alpha(0.6f) else Modifier)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            if (!isActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(if (!isEnabled || isAllSkipped) Modifier.alpha(0.5f) else Modifier)
                    ) {
                        Text(
                            text = exercise.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isAllSkipped) GymBlue.copy(alpha = 0.6f) else TextPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (exercise.notes.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = exercise.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!isEnabled && !isAllSkipped) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Bloqueado",
                                    tint = TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                            }
                            Text(
                                text = "${exercise.muscleGroup.toSpanishName().uppercase()} • CON TIEMPO",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAllSkipped) GymBlue else if (isEnabled) GymGreen else TextSecondary
                            )
                        }
                    }

                    if (showBodyHighlight) {
                        Row(
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .then(if (!isEnabled || isAllSkipped) Modifier.alpha(0.5f) else Modifier),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                                BodyHighlightSilhouette(
                                    isFront = true,
                                    highlightedMuscles = setOf(exercise.muscleGroup)
                                )
                            }
                            Box(modifier = Modifier.width(35.dp).height(70.dp)) {
                                BodyHighlightSilhouette(
                                    isFront = false,
                                    highlightedMuscles = setOf(exercise.muscleGroup)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = if (strings is Strings.English) "SETS TO PERFORM:" else "SERIES A REALIZAR:",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.then(if (!isEnabled || isAllSkipped) Modifier.alpha(0.5f) else Modifier)
                )

                Spacer(Modifier.height(8.dp))

                exercise.sets.forEach { set ->
                    val status = setStatuses[set.setNumber]
                    val isSetCompleted = status == SetStatus.COMPLETED
                    val isSetPartial = status == SetStatus.PARTIAL
                    val isSetSkipped = status == SetStatus.SKIPPED
                    
                    val textColor = when {
                        isSetSkipped -> GymBlue.copy(alpha = 0.4f)
                        isSetCompleted -> GymGreen
                        isSetPartial -> WarningAmber
                        isEnabled -> TextPrimary
                        else -> TextSecondary.copy(alpha = 0.4f)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .then(if (!isEnabled) Modifier.alpha(0.5f) else Modifier),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .then(
                                    when {
                                        isSetCompleted -> Modifier
                                            .background(GymGreen, androidx.compose.ui.graphics.RectangleShape)
                                            .padding(3.dp)
                                            .background(DarkCard, androidx.compose.ui.graphics.RectangleShape)
                                            .padding(2.dp)
                                            .background(GymGreen, androidx.compose.ui.graphics.RectangleShape)
                                        isSetPartial -> Modifier
                                            .border(1.dp, WarningAmber, androidx.compose.ui.graphics.RectangleShape)
                                            .background(WarningAmber.copy(alpha = 0.2f), androidx.compose.ui.graphics.RectangleShape)
                                        isSetSkipped -> Modifier
                                            .border(1.dp, GymBlue.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
                                        else -> Modifier.border(1.dp, TextSecondary.copy(alpha = 0.5f), androidx.compose.ui.graphics.RectangleShape)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSetPartial) {
                                Icon(Icons.Filled.Remove, null, tint = WarningAmber, modifier = Modifier.size(10.dp))
                            } else if (isSetSkipped) {
                                Icon(Icons.Filled.Close, null, tint = GymBlue, modifier = Modifier.size(10.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Serie ${set.setNumber}: ${set.targetReps} segs",
                            color = textColor,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onStart,
                        enabled = isEnabled && !isAllSkipped,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, if (isEnabled && !isAllSkipped) GymGreen else TextSecondary.copy(alpha = 0.3f)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = if (isEnabled && !isAllSkipped) GymGreen else TextSecondary.copy(alpha = 0.3f),
                            disabledContainerColor = DarkSurface,
                            disabledContentColor = TextSecondary.copy(alpha = 0.3f)
                        )
                    ) {
                        Text(if (strings is Strings.English) "START TIMER" else "INICIAR TEMPORIZADOR", fontWeight = FontWeight.Bold)
                    }

                    if (isEnabled && !isAllSkipped) {
                        Button(
                            onClick = onSkip,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = androidx.compose.ui.graphics.RectangleShape,
                            border = BorderStroke(1.dp, GymBlue),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkSurface,
                                contentColor = GymBlue
                            )
                        ) {
                            Text(if (strings is Strings.English) "SKIP EXERCISE" else "SALTAR EJERCICIO", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                val isRest = uiState.isActiveTimedOnRest
                val currentSet = uiState.activeTimedSetNumber
                val secondsRemaining = uiState.activeTimedSeconds
                val totalSeconds = uiState.activeTimedTotal.coerceAtLeast(1)
                val progress = secondsRemaining.toFloat() / totalSeconds.toFloat()
                val isPaused = uiState.isTimedExercisePaused

                val stateLabel = if (isRest) {
                    if (isPaused) (if (strings is Strings.English) "REST (PAUSED)" else "DESCANSO (PAUSADO)") else (if (strings is Strings.English) "REST" else "DESCANSO")
                } else {
                    if (isPaused) (if (strings is Strings.English) "EXERCISE: SET $currentSet (PAUSED)" else "EJERCICIO: SERIE $currentSet (PAUSADO)") else (if (strings is Strings.English) "EXERCISE: SET $currentSet" else "EJERCICIO: SERIE $currentSet")
                }
                val stateColor = if (isRest) WarningAmber else GymGreen

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = exercise.name.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = stateColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(24.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        val maxFontSize = with(LocalDensity.current) {
                            (maxWidth * 0.35f).toSp()
                        }
                        val timerFontSize = if (maxFontSize.value < 72f) maxFontSize else 72.sp
                        Text(
                            text = "$secondsRemaining",
                            style = MaterialTheme.typography.displayLarge.copy(fontSize = timerFontSize),
                            color = stateColor,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "segundos restantes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(16.dp))

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = stateColor,
                        trackColor = stateColor.copy(alpha = 0.2f),
                        strokeCap = androidx.compose.ui.graphics.StrokeCap.Square
                    )
                }

                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { if (isPaused) onResume() else onPause() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, if (isPaused) GymGreen else WarningAmber),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = if (isPaused) GymGreen else WarningAmber
                        )
                    ) {
                        Text(if (isPaused) (if (strings is Strings.English) "RESUME" else "REANUDAR") else (if (strings is Strings.English) "PAUSE" else "PAUSAR"), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onStop,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, ErrorRed),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = ErrorRed
                        )
                    ) {
                        Text(if (strings is Strings.English) "STOP" else "DETENER", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
