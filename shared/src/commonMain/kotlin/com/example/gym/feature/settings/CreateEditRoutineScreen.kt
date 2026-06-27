package com.example.gym.feature.settings

import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings
import com.example.gym.domain.model.toLocalizedName
import com.example.gym.core.components.ResponsiveContainer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.gym.core.theme.*
import com.example.gym.domain.model.MuscleGroup
import com.example.gym.domain.model.toSpanishName
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditRoutineScreen(
    routineId: String?,
    onBack: (String?) -> Unit,
    viewModel: CreateEditRoutineViewModel = koinViewModel()
) {
    val strings = LocalStrings.current
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(routineId) {
        viewModel.loadRoutine(routineId)
    }

    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) {
            onBack(if (uiState.isEditing) strings.notificationUpdated else strings.notificationSaved)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.isEditing) (if (strings is Strings.English) "Edit Strength Routine" else "Editar Rutina") else (if (strings is Strings.English) "New Strength Routine" else "Nueva Rutina"),
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = { onBack(null) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, if (strings is Strings.English) "Back" else "Volver")
                    }
                },
                actions = {
                    Button(
                        onClick = { viewModel.saveRoutine() },
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, GymGreen),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.Transparent,
                            contentColor = GymGreen
                        )
                    ) {
                        Text(strings.saveButton, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { paddingValues ->
        ResponsiveContainer(
            modifier = Modifier.padding(paddingValues),
            horizontalPaddingEnabled = false
        ) {
            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                val currentDayIndex = uiState.selectedDayIndex
                val currentDay = uiState.days.getOrNull(currentDayIndex)
                val groupedItems = remember(currentDay?.exercises) {
                    groupExercises(currentDay?.exercises ?: emptyList())
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .imePadding()
                        .padding(horizontal = LocalGymDimensions.current.screenHorizontalPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 100.dp)
                ) {
                item {
                    Spacer(Modifier.height(16.dp))

                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = { viewModel.updateRoutineName(it) },
                        label = { Text(if (strings is Strings.English) "Routine Name" else "Nombre de la rutina") },
                        placeholder = { Text(if (strings is Strings.English) "e.g. Push Pull Legs, Strength..." else "Ej. Push Pull Legs, Fuerza...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.ui.graphics.RectangleShape
                    )
                }

                item {

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.days.forEachIndexed { index, day ->
                                val isSelected = uiState.selectedDayIndex == index
                                val containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                val contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant

                                Surface(
                                    onClick = { viewModel.selectDay(index) },
                                    shape = androidx.compose.ui.graphics.RectangleShape,
                                    border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.5f)),
                                    color = containerColor,
                                    contentColor = contentColor,
                                    modifier = Modifier.height(38.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = day.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { viewModel.addDay() },
                            modifier = Modifier
                                .padding(start = 8.dp)
                                .background(GymGreen, androidx.compose.ui.graphics.RectangleShape)
                                .size(36.dp)
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = if (strings is Strings.English) "Add Day" else "Agregar Día",
                                tint = DarkSurface
                            )
                        }
                    }
                }

                if (currentDay != null) {
                    item {

                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = currentDay.name,
                                onValueChange = { viewModel.updateDayName(currentDayIndex, it) },
                                label = { Text(if (strings is Strings.English) "Day Name" else "Nombre del día") },
                                modifier = Modifier.weight(1f),
                                shape = androidx.compose.ui.graphics.RectangleShape
                            )

                            if (uiState.days.size > 1) {
                                IconButton(
                                    onClick = { viewModel.removeDay(currentDayIndex) },
                                    modifier = Modifier
                                        .padding(top = 6.dp)
                                        .background(ErrorRed, androidx.compose.ui.graphics.RectangleShape)
                                        .size(36.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = if (strings is Strings.English) "Delete Day" else "Eliminar Día",
                                        tint = DarkSurface
                                    )
                                }
                            }
                        }
                    }


                    items(groupedItems.size, key = { idx ->
                        when (val item = groupedItems[idx]) {
                            is ExerciseGroupItem.Single -> item.exercise.id
                            is ExerciseGroupItem.Superset -> item.groupId
                        }
                    }) { idx ->
                        when (val item = groupedItems[idx]) {
                            is ExerciseGroupItem.Single -> {
                                Card(
                                    shape = androidx.compose.ui.graphics.RectangleShape,
                                    border = BorderStroke(1.dp, GymGreen.copy(alpha = 0.3f)),
                                    colors = CardDefaults.cardColors(
                                        containerColor = DarkCard
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(modifier = Modifier.padding(16.dp)) {
                                        ExerciseEditContent(
                                            exercise = item.exercise,
                                            isFirst = item.originalIndex == 0,
                                            isLast = item.originalIndex == currentDay.exercises.lastIndex,
                                            inSuperset = false,
                                            isLastInSuperset = false,
                                            onMoveUp = { viewModel.moveExerciseUp(item.exercise.id) },
                                            onMoveDown = { viewModel.moveExerciseDown(item.exercise.id) },
                                            onUpdate = { updated ->
                                                viewModel.updateExerciseInCurrentDay(item.exercise.id) { updated }
                                            },
                                            onDelete = { viewModel.removeExerciseFromCurrentDay(item.exercise.id) },
                                            onLinkNext = { viewModel.linkExerciseWithNext(item.exercise.id) },
                                            onUnlink = { viewModel.unlinkExerciseFromSuperset(item.exercise.id) },
                                            viewModel = viewModel
                                        )
                                    }
                                }
                            }
                            is ExerciseGroupItem.Superset -> {
                                SupersetEditCard(
                                    exercisesWithIndex = item.exercisesWithIndex,
                                    totalExercisesCount = currentDay.exercises.size,
                                    viewModel = viewModel
                                )
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = { viewModel.addExerciseToCurrentDay() },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            shape = androidx.compose.ui.graphics.RectangleShape,
                            border = BorderStroke(1.dp, GymGreen),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DarkSurface,
                                contentColor = GymGreen
                            )
                        ) {
                            Icon(Icons.Filled.Add, if (strings is Strings.English) "Add Exercise" else "Agregar ejercicio")
                            Spacer(Modifier.width(8.dp))
                            Text(if (strings is Strings.English) "Add Exercise" else "Agregar Ejercicio")
                        }
                    }
                }
            }
            }
        }
    }
}

private sealed class ExerciseGroupItem {
    data class Single(val exercise: EditableExercise, val originalIndex: Int) : ExerciseGroupItem()
    data class Superset(val groupId: String, val exercisesWithIndex: List<Pair<EditableExercise, Int>>) : ExerciseGroupItem()
}

private fun groupExercises(exercises: List<EditableExercise>): List<ExerciseGroupItem> {
    val items = mutableListOf<ExerciseGroupItem>()
    var i = 0
    while (i < exercises.size) {
        val ex = exercises[i]
        if (ex.supersetGroupId != null) {
            val groupId = ex.supersetGroupId
            val group = mutableListOf(ex to i)
            var j = i + 1
            while (j < exercises.size && exercises[j].supersetGroupId == groupId) {
                group.add(exercises[j] to j)
                j++
            }
            items.add(ExerciseGroupItem.Superset(groupId, group))
            i = j
        } else {
            items.add(ExerciseGroupItem.Single(ex, i))
            i++
        }
    }
    return items
}

@Composable
private fun SupersetEditCard(
    exercisesWithIndex: List<Pair<EditableExercise, Int>>,
    totalExercisesCount: Int,
    viewModel: CreateEditRoutineViewModel
) {
    val strings = LocalStrings.current
    Card(

        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymGreen),
        colors = CardDefaults.cardColors(
            containerColor = DarkCard
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Link,
                    contentDescription = if (strings is Strings.English) "Superset" else "Súper-serie",
                    tint = GymGreen,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (strings is Strings.English) "SUPERSET" else "SÚPER-SERIE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = GymGreen
                )
            }
            Spacer(Modifier.height(12.dp))
            exercisesWithIndex.forEachIndexed { idx, (exercise, dayIdx) ->
                ExerciseEditContent(
                    exercise = exercise,
                    isFirst = dayIdx == 0,
                    isLast = dayIdx == totalExercisesCount - 1,
                    inSuperset = true,
                    isLastInSuperset = idx == exercisesWithIndex.lastIndex,
                    onMoveUp = { viewModel.moveExerciseUp(exercise.id) },
                    onMoveDown = { viewModel.moveExerciseDown(exercise.id) },
                    onUpdate = { updated ->
                        viewModel.updateExerciseInCurrentDay(exercise.id) { updated }
                    },
                    onDelete = { viewModel.removeExerciseFromCurrentDay(exercise.id) },
                    onLinkNext = { viewModel.linkExerciseWithNext(exercise.id) },
                    onUnlink = { viewModel.unlinkExerciseFromSuperset(exercise.id) },
                    viewModel = viewModel
                )
                if (idx < exercisesWithIndex.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 16.dp),
                        color = GymGreen.copy(alpha = 0.2f)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExerciseEditContent(
    exercise: EditableExercise,
    isFirst: Boolean,
    isLast: Boolean,
    inSuperset: Boolean,
    isLastInSuperset: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUpdate: (EditableExercise) -> Unit,
    onDelete: () -> Unit,
    onLinkNext: () -> Unit,
    onUnlink: () -> Unit,
    viewModel: CreateEditRoutineViewModel
) {
    val strings = LocalStrings.current
    var dropdownExpanded by remember { mutableStateOf(false) }
    var optionsMenuExpanded by remember { mutableStateOf(false) }

    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = exercise.name,
                onValueChange = { onUpdate(exercise.copy(name = it)) },
                label = { Text(if (strings is Strings.English) "Exercise Name" else "Nombre del ejercicio") },
                placeholder = { Text("Ej. Sentadilla, Press...") },
                modifier = Modifier.weight(1f),
                shape = androidx.compose.ui.graphics.RectangleShape
            )

            Box(modifier = Modifier.padding(top = 6.dp)) {
                IconButton(onClick = { optionsMenuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = if (strings is Strings.English) "Exercise options" else "Opciones de ejercicio"
                    )
                }
                DropdownMenu(
                    expanded = optionsMenuExpanded,
                    onDismissRequest = { optionsMenuExpanded = false }
                ) {
                    if (!isFirst) {
                        DropdownMenuItem(
                            text = { Text(if (strings is Strings.English) "Move Up" else "Subir ejercicio") },
                            onClick = {
                                onMoveUp()
                                optionsMenuExpanded = false
                            }
                        )
                    }
                    if (!isLast) {
                        DropdownMenuItem(
                            text = { Text(if (strings is Strings.English) "Move Down" else "Bajar ejercicio") },
                            onClick = {
                                onMoveDown()
                                optionsMenuExpanded = false
                            }
                        )
                    }
                    if (!inSuperset && !isLast) {
                        DropdownMenuItem(
                            text = { Text(if (strings is Strings.English) "Link with next (Superset)" else "Vincular con siguiente (Súper-serie)") },
                            onClick = {
                                onLinkNext()
                                optionsMenuExpanded = false
                            }
                        )
                    }
                    if (inSuperset) {
                        DropdownMenuItem(
                            text = { Text(if (strings is Strings.English) "Unlink from superset" else "Desvincular de súper-serie") },
                            onClick = {
                                onUnlink()
                                optionsMenuExpanded = false
                            }
                        )
                    }
                    if (!exercise.isTimed && !exercise.sets.drop(1).any { it.isDropSet }) {
                        DropdownMenuItem(
                            text = { Text(if (exercise.hasIndividualReps) (if (strings is Strings.English) "Use global reps" else "Usar reps globales") else (if (strings is Strings.English) "Edit reps per set" else "Editar reps por serie")) },
                            onClick = {
                                viewModel.toggleIndividualReps(exercise.id)
                                optionsMenuExpanded = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(if (exercise.isTimed) (if (strings is Strings.English) "Change to standard reps" else "Cambiar a repeticiones estándar") else (if (strings is Strings.English) "Change to timed exercise" else "Cambiar a ejercicio con tiempo")) },
                        onClick = {
                            onUpdate(exercise.copy(isTimed = !exercise.isTimed))
                            optionsMenuExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(if (strings is Strings.English) "Delete exercise" else "Eliminar ejercicio", color = CardioRed) },
                        onClick = {
                            onDelete()
                            optionsMenuExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { dropdownExpanded = true }
            ) {
                OutlinedTextField(
                    value = exercise.muscleGroup.toLocalizedName(strings),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (strings is Strings.English) "Muscle Group" else "Grupo muscular") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                    shape = androidx.compose.ui.graphics.RectangleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledTextColor = TextPrimary,
                        disabledBorderColor = GymGreen.copy(alpha = 0.5f),
                        disabledLabelColor = TextSecondary
                    )
                )
            }
            DropdownMenu(
                expanded = dropdownExpanded,
                onDismissRequest = { dropdownExpanded = false }
            ) {
                MuscleGroup.entries.forEach { group ->
                    DropdownMenuItem(
                        text = { Text(group.toSpanishName()) },
                        onClick = {
                            onUpdate(exercise.copy(muscleGroup = group))
                            dropdownExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = exercise.notes,
            onValueChange = { onUpdate(exercise.copy(notes = it)) },
            label = { Text(if (strings is Strings.English) "Notes / Exercise description" else "Notas / Descripción del ejercicio") },
            placeholder = { Text("Ej. Mantener codos a 45 grados...") },
            modifier = Modifier.fillMaxWidth(),
            shape = androidx.compose.ui.graphics.RectangleShape,
            maxLines = 2
        )

        Spacer(Modifier.height(16.dp))

        val showRest = !inSuperset || isLastInSuperset
        val showDropSetSwitch = !inSuperset && !exercise.isTimed

        val isTimed = exercise.isTimed
        val isDropSet = if (showDropSetSwitch) exercise.sets.drop(1).any { it.isDropSet } else false
        val hasIndividual = exercise.hasIndividualReps
        val totalSets = exercise.sets.size
        val repsVal = exercise.sets.firstOrNull()?.targetReps ?: 10

        if (!isDropSet && !isTimed && !hasIndividual) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CounterStepper(
                    value = totalSets,
                    label = strings.statsSets,
                    onValueChange = { viewModel.updateSetsCount(exercise.id, it) },
                    range = 1..10,
                    modifier = Modifier.weight(1f)
                )

                CounterStepper(
                    value = repsVal,
                    label = "Reps",
                    onValueChange = { viewModel.updateAllSetsReps(exercise.id, it) },
                    range = 0..50,
                    modifier = Modifier.weight(1f)
                )

                if (showRest) {
                    CounterStepper(
                        value = exercise.restSeconds,
                        label = strings.statsRest,
                        onValueChange = { onUpdate(exercise.copy(restSeconds = it)) },
                        range = 15..600,
                        step = 15,
                        suffix = "s",
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CounterStepper(
                    value = totalSets,
                    label = strings.statsSets,
                    onValueChange = { viewModel.updateSetsCount(exercise.id, it) },
                    range = 1..10,
                    modifier = Modifier.weight(1f)
                )

                if (showRest) {
                    CounterStepper(
                        value = exercise.restSeconds,
                        label = if (isTimed) "Descanso" else "Descanso final",
                        onValueChange = { onUpdate(exercise.copy(restSeconds = it)) },
                        range = 15..600,
                        step = 15,
                        suffix = "s",
                        modifier = Modifier.weight(1.2f)
                    )
                }
            }
        }

        if (showDropSetSwitch) {
            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Convertir en Drop-set",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                CyberpunkSwitch(
                    checked = isDropSet,
                    onCheckedChange = { checked ->
                        viewModel.toggleConvertDropSet(exercise.id, checked)
                    },
                    activeColor = GymGreen
                )
            }
        }

        if ((showDropSetSwitch && isDropSet) || isTimed || hasIndividual) {
            Spacer(Modifier.height(16.dp))

            Text(
                text = if (isTimed) (if (strings is Strings.English) "Seconds per Set" else "Segundos por Serie") else (if (strings is Strings.English) "Reps per Set" else "Repeticiones por Serie"),
                style = MaterialTheme.typography.labelSmall,
                color = GymGreen,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))

            exercise.sets.forEachIndexed { idx, set ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${if (strings is Strings.English) "Set" else "Serie"} ${idx + 1}",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Normal
                    )

                    MicroRepsStepper(
                        value = set.targetReps,
                        onValueChange = { viewModel.updateSetReps(exercise.id, set.id, it) },
                        range = if (isTimed) 5..600 else 1..50,
                        suffix = if (isTimed) "segs" else "reps"
                    )
                }
            }
        }
    }
}

@Composable
private fun MicroRepsStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    range: IntRange = 0..100,
    suffix: String = "reps"
) {
    val strings = LocalStrings.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val isDecEnabled = value > range.first
        val isIncEnabled = value < range.last
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(1.dp, if (isDecEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
                .background(if (isDecEnabled) DarkCardElevated else DarkSurface)
                .clickable(enabled = isDecEnabled) { onValueChange(value - 1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Remove, "Restar Reps", modifier = Modifier.size(10.dp), tint = if (isDecEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f))
        }
        Text(
            text = if (value == 0 && suffix == "reps") (if (strings is Strings.English) "Failure" else "Fallo") else "$value $suffix",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
            modifier = Modifier.widthIn(min = 48.dp),
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .border(1.dp, if (isIncEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
                .background(if (isIncEnabled) DarkCardElevated else DarkSurface)
                .clickable(enabled = isIncEnabled) { onValueChange(value + 1) },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Add, "Sumar Reps", modifier = Modifier.size(10.dp), tint = if (isIncEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f))
        }
    }
}

@Composable
private fun CounterStepper(
    value: Int,
    label: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 1..100,
    step: Int = 1,
    suffix: String = ""
) {
    val strings = LocalStrings.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            val isDecrementEnabled = value - step >= range.first
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(1.dp, if (isDecrementEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
                    .background(if (isDecrementEnabled) DarkCardElevated else DarkSurface)
                    .clickable(enabled = isDecrementEnabled) {
                        onValueChange(value - step)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = if (strings is Strings.English) "Subtract" else "Restar",
                    modifier = Modifier.size(12.dp),
                    tint = if (isDecrementEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f)
                )
            }
            Text(
                text = if (value == 0 && label == "Reps") (if (strings is Strings.English) "Failure" else "Fallo") else "$value$suffix",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.widthIn(min = 40.dp),
                textAlign = TextAlign.Center
            )
            val isIncrementEnabled = value + step <= range.last
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(1.dp, if (isIncrementEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
                    .background(if (isIncrementEnabled) DarkCardElevated else DarkSurface)
                    .clickable(enabled = isIncrementEnabled) {
                        onValueChange(value + step)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = if (strings is Strings.English) "Add" else "Sumar",
                    modifier = Modifier.size(12.dp),
                    tint = if (isIncrementEnabled) GymGreen else TextSecondary.copy(alpha = 0.3f)
                )
            }
        }
    }
}

@Composable
private fun CyberpunkSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    activeColor: Color = GymGreen,
    inactiveColor: Color = TextSecondary.copy(alpha = 0.5f)
) {
    val interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val clickModifier = if (onCheckedChange != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { onCheckedChange(!checked) }
        )
    } else {
        Modifier
    }

    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 22.dp else 0.dp,
        label = "thumbOffset"
    )

    Box(
        modifier = modifier
            .then(clickModifier)
            .size(width = 44.dp, height = 24.dp)
            .border(1.dp, if (checked) activeColor else inactiveColor, androidx.compose.ui.graphics.RectangleShape)
            .background(Color.Transparent)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(16.dp)
                .offset(x = thumbOffset)
                .background(if (checked) activeColor else inactiveColor, androidx.compose.ui.graphics.RectangleShape)
        )
    }
}
