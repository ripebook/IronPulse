package com.example.gym.feature.settings

import com.example.gym.core.util.LocalStrings
import com.example.gym.core.util.Strings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.gym.core.components.ResponsiveContainer
import com.example.gym.core.theme.*
import com.example.gym.domain.model.CardioExerciseType
import org.koin.compose.viewmodel.koinViewModel

fun CardioExerciseType.toLocalizedName(strings: Strings): String = when (this) {
    CardioExerciseType.WARMUP -> if (strings is Strings.English) "Warmup" else "Calentamiento"
    CardioExerciseType.WORK -> if (strings is Strings.English) "Work" else "Trabajo"
    CardioExerciseType.REST -> strings.statsRest
    CardioExerciseType.COOLDOWN -> if (strings is Strings.English) "Cooldown" else "Enfriamiento"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditCardioScreen(
    routineId: String?,
    onBack: (String?) -> Unit,
    viewModel: CreateEditCardioViewModel = koinViewModel()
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
                        text = if (uiState.isEditing) (if (strings is Strings.English) "Edit Cardio Routine" else "Editar Rutina Cardio") else (if (strings is Strings.English) "New Cardio Routine" else "Nueva Rutina Cardio"),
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
                        border = BorderStroke(1.dp, GymOrange),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent,
                            contentColor = GymOrange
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
                        placeholder = { Text(if (strings is Strings.English) "e.g. HIIT Fat Burn, HIIT 15 min..." else "Ej. HIIT Quemagrasa, HIIT 15 min...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = androidx.compose.ui.graphics.RectangleShape
                    )
                }

                item {

                    val totalDurationMin = uiState.exercises.sumOf { it.durationSeconds } / 60
                    val totalDurationSec = uiState.exercises.sumOf { it.durationSeconds } % 60
                    Surface(
                        color = DarkCard,
                        border = BorderStroke(1.dp, GymOrange),
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "${if (strings is Strings.English) "Estimated total duration:" else "Duración total estimada:"} $totalDurationMin ${strings.statsMin} ${if (totalDurationSec > 0) "$totalDurationSec ${strings.statsSec}" else ""}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                        )
                    }
                }

                itemsIndexed(uiState.exercises, key = { _, exercise -> exercise.id }) { index, exercise ->
                    CardioExerciseEditCard(
                        exercise = exercise,
                        isFirst = index == 0,
                        isLast = index == uiState.exercises.lastIndex,
                        onMoveUp = { viewModel.moveExerciseUp(exercise.id) },
                        onMoveDown = { viewModel.moveExerciseDown(exercise.id) },
                        onUpdate = { updated ->
                            viewModel.updateExercise(exercise.id) { updated }
                        },
                        onDelete = {
                            viewModel.removeExercise(exercise.id)
                        }
                    )
                }

                item {
                    Button(
                        onClick = { viewModel.addExercise() },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        shape = androidx.compose.ui.graphics.RectangleShape,
                        border = BorderStroke(1.dp, GymOrange),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkSurface,
                            contentColor = GymOrange
                        )
                    ) {
                        Icon(Icons.Filled.Add, if (strings is Strings.English) "Add Interval" else "Agregar intervalo")
                        Spacer(Modifier.width(8.dp))
                        Text(if (strings is Strings.English) "Add Interval" else "Agregar Intervalo")
                    }
                }
            }
        }
    }
}
}

@Composable
private fun CardioExerciseEditCard(
    exercise: EditableCardioExercise,
    isFirst: Boolean,
    isLast: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onUpdate: (EditableCardioExercise) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalStrings.current
    var dropdownExpanded by remember { mutableStateOf(false) }
    var optionsMenuExpanded by remember { mutableStateOf(false) }

    Card(
        shape = androidx.compose.ui.graphics.RectangleShape,
        border = BorderStroke(1.dp, GymOrange.copy(alpha = 0.3f)),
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
                OutlinedTextField(
                    value = exercise.name,
                    onValueChange = { onUpdate(exercise.copy(name = it)) },
                    label = { Text(if (strings is Strings.English) "Name" else "Nombre") },
                    placeholder = {
                        Text(
                            exercise.type.toLocalizedName(strings)
                        )
                    },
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {

                Box(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dropdownExpanded = true }
                    ) {
                        OutlinedTextField(
                            value = exercise.type.toLocalizedName(strings),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(if (strings is Strings.English) "Interval Type" else "Tipo de intervalo") },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = false,
                            shape = androidx.compose.ui.graphics.RectangleShape,
                            colors = OutlinedTextFieldDefaults.colors(
                                disabledTextColor = TextPrimary,
                                disabledBorderColor = GymOrange.copy(alpha = 0.5f),
                                disabledLabelColor = TextSecondary
                            )
                        )
                    }
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        CardioExerciseType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.toLocalizedName(strings)) },
                                onClick = {
                                    onUpdate(exercise.copy(type = type))
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                CardioDurationStepper(
                    value = exercise.durationSeconds,
                    label = if (strings is Strings.English) "Duration" else "Duración",
                    onValueChange = { onUpdate(exercise.copy(durationSeconds = it)) },
                    range = 5..3600,
                    step = 5,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun CardioDurationStepper(
    value: Int,
    label: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 5..3600,
    step: Int = 5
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
                    .border(1.dp, if (isDecrementEnabled) GymOrange else TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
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
                    tint = if (isDecrementEnabled) GymOrange else TextSecondary.copy(alpha = 0.3f)
                )
            }

            val displayValue = if (value >= 60) {
                val mins = value / 60
                val secs = value % 60
                if (secs > 0) "${mins}M ${secs}S" else "${mins}M"
            } else {
                "${value}S"
            }

            Text(
                text = displayValue,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.widthIn(min = 60.dp),
                textAlign = TextAlign.Center
            )
            val isIncrementEnabled = value + step <= range.last
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .border(1.dp, if (isIncrementEnabled) GymOrange else TextSecondary.copy(alpha = 0.3f), androidx.compose.ui.graphics.RectangleShape)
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
                    tint = if (isIncrementEnabled) GymOrange else TextSecondary.copy(alpha = 0.3f)
                )
            }
        }
    }
}
