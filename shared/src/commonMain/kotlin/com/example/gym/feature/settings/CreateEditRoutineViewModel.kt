package com.example.gym.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.domain.model.*
import com.example.gym.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

data class EditableSet(
    val id: String = getRandomId(),
    val targetReps: Int = 10,
    val isDropSet: Boolean = false
)

data class EditableExercise(
    val id: String = getRandomId(),
    val name: String = "",
    val muscleGroup: MuscleGroup = MuscleGroup.CHEST,
    val sets: List<EditableSet> = emptyList(),
    val restSeconds: Int = 90,
    val supersetGroupId: String? = null,
    val notes: String = "",
    val isTimed: Boolean = false,
    val hasIndividualReps: Boolean = false
)

data class EditableDay(
    val id: String = getRandomId(),
    val dayNumber: Int,
    val name: String,
    val exercises: List<EditableExercise> = emptyList()
)

data class CreateEditRoutineUiState(
    val routineId: String? = null,
    val name: String = "",
    val days: List<EditableDay> = listOf(EditableDay(dayNumber = 1, name = "Día 1")),
    val selectedDayIndex: Int = 0,
    val isEditing: Boolean = false,
    val isSaved: Boolean = false,
    val isLoading: Boolean = false
)

private fun getRandomId() = "id-${currentTimeMillis()}-${(1000..9999).random()}"

class CreateEditRoutineViewModel(
    private val routineRepository: RoutineRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateEditRoutineUiState())
    val uiState: StateFlow<CreateEditRoutineUiState> = _uiState.asStateFlow()

    fun loadRoutine(routineId: String?) {
        if (routineId == null) {
            _uiState.update {
                CreateEditRoutineUiState(
                    name = "",
                    days = listOf(EditableDay(dayNumber = 1, name = "Día 1")),
                    isEditing = false
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val routine = routineRepository.getRoutineById(routineId).first()
            if (routine != null) {
                val editableDays = routine.days.map { day ->
                    EditableDay(
                        id = day.id,
                        dayNumber = day.dayNumber,
                        name = day.name,
                        exercises = day.exercises.map { exercise ->
                            EditableExercise(
                                id = exercise.id,
                                name = exercise.name,
                                muscleGroup = exercise.muscleGroup,
                                sets = exercise.sets.map { set ->
                                    EditableSet(
                                        id = set.id,
                                        targetReps = set.targetReps,
                                        isDropSet = set.isDropSet
                                    )
                                },
                                restSeconds = exercise.restSeconds,
                                supersetGroupId = exercise.supersetGroupId,
                                notes = exercise.notes,
                                isTimed = exercise.isTimed,
                                hasIndividualReps = exercise.sets.map { it.targetReps }.distinct().size > 1
                            )
                        }
                    )
                }
                _uiState.update {
                    it.copy(
                        routineId = routineId,
                        name = routine.name,
                        days = editableDays.ifEmpty { listOf(EditableDay(dayNumber = 1, name = "Día 1")) },
                        selectedDayIndex = 0,
                        isEditing = true,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun updateRoutineName(name: String) {
        _uiState.update { it.copy(name = name) }
    }

    fun addDay() {
        _uiState.update { state ->
            val nextDayNumber = state.days.size + 1
            val newDay = EditableDay(
                dayNumber = nextDayNumber,
                name = "Día $nextDayNumber"
            )
            state.copy(
                days = state.days + newDay,
                selectedDayIndex = state.days.size
            )
        }
    }

    fun removeDay(index: Int) {
        _uiState.update { state ->
            if (state.days.size <= 1) return@update state
            val updatedDays = state.days.toMutableList()
            updatedDays.removeAt(index)

            val reindexedDays = updatedDays.mapIndexed { idx, day ->
                day.copy(dayNumber = idx + 1, name = if (day.name.startsWith("Día ")) "Día ${idx + 1}" else day.name)
            }

            val newSelectedIndex = if (state.selectedDayIndex >= reindexedDays.size) {
                reindexedDays.size - 1
            } else {
                state.selectedDayIndex
            }
            state.copy(
                days = reindexedDays,
                selectedDayIndex = newSelectedIndex
            )
        }
    }

    fun selectDay(index: Int) {
        _uiState.update { it.copy(selectedDayIndex = index) }
    }

    fun updateDayName(index: Int, name: String) {
        _uiState.update { state ->
            val updatedDays = state.days.toMutableList()
            updatedDays[index] = updatedDays[index].copy(name = name)
            state.copy(days = updatedDays)
        }
    }

    fun addExerciseToCurrentDay() {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state

            val currentDay = state.days[currentDayIdx]
            val newExercise = EditableExercise(
                name = "",
                muscleGroup = MuscleGroup.CHEST,
                sets = listOf(
                    EditableSet(targetReps = 10),
                    EditableSet(targetReps = 10),
                    EditableSet(targetReps = 10)
                ),
                restSeconds = 90
            )

            val updatedDays = state.days.toMutableList()
            updatedDays[currentDayIdx] = currentDay.copy(
                exercises = currentDay.exercises + newExercise
            )

            state.copy(days = updatedDays)
        }
    }

    fun removeExerciseFromCurrentDay(exerciseId: String) {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state

            val currentDay = state.days[currentDayIdx]
            val updatedExercises = currentDay.exercises.filter { it.id != exerciseId }

            val updatedDays = state.days.toMutableList()
            updatedDays[currentDayIdx] = currentDay.copy(exercises = updatedExercises)

            state.copy(days = updatedDays)
        }
    }

    fun moveExerciseUp(exerciseId: String) {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state

            val currentDay = state.days[currentDayIdx]
            val list = currentDay.exercises.toMutableList()
            val index = list.indexOfFirst { it.id == exerciseId }
            if (index > 0) {
                val item = list.removeAt(index)
                list.add(index - 1, item)
                val updatedDays = state.days.toMutableList()
                updatedDays[currentDayIdx] = currentDay.copy(exercises = list)
                state.copy(days = updatedDays)
            } else {
                state
            }
        }
    }

    fun moveExerciseDown(exerciseId: String) {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state

            val currentDay = state.days[currentDayIdx]
            val list = currentDay.exercises.toMutableList()
            val index = list.indexOfFirst { it.id == exerciseId }
            if (index != -1 && index < list.size - 1) {
                val item = list.removeAt(index)
                list.add(index + 1, item)
                val updatedDays = state.days.toMutableList()
                updatedDays[currentDayIdx] = currentDay.copy(exercises = list)
                state.copy(days = updatedDays)
            } else {
                state
            }
        }
    }

    fun updateExerciseInCurrentDay(exerciseId: String, update: (EditableExercise) -> EditableExercise) {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state

            val currentDay = state.days[currentDayIdx]
            val updatedExercises = currentDay.exercises.map { exercise ->
                if (exercise.id == exerciseId) update(exercise) else exercise
            }

            val updatedDays = state.days.toMutableList()
            updatedDays[currentDayIdx] = currentDay.copy(exercises = updatedExercises)

            state.copy(days = updatedDays)
        }
    }

    fun updateSetsCount(exerciseId: String, count: Int) {
        updateExerciseInCurrentDay(exerciseId) { ex ->
            val currentSets = ex.sets
            val currentCount = currentSets.size
            val isCurrentlyDropSet = currentSets.drop(1).any { it.isDropSet }
            
            val newSets = if (count > currentCount) {
                val lastReps = currentSets.lastOrNull()?.targetReps ?: 10
                currentSets + List(count - currentCount) { idx ->
                    val newIndex = currentCount + idx
                    EditableSet(
                        targetReps = lastReps,
                        isDropSet = isCurrentlyDropSet && newIndex > 0
                    )
                }
            } else {
                currentSets.take(count.coerceAtLeast(1))
            }
            ex.copy(sets = newSets)
        }
    }

    fun toggleConvertDropSet(exerciseId: String, convert: Boolean) {
        updateExerciseInCurrentDay(exerciseId) { ex ->
            val updatedSets = ex.sets.mapIndexed { idx, set ->
                set.copy(isDropSet = convert && idx > 0)
            }
            ex.copy(sets = updatedSets)
        }
    }

    fun updateSetReps(exerciseId: String, setId: String, reps: Int) {
        updateExerciseInCurrentDay(exerciseId) { ex ->
            ex.copy(
                sets = ex.sets.map { set ->
                    if (set.id == setId) set.copy(targetReps = reps.coerceAtLeast(0)) else set
                }
            )
        }
    }

    fun updateAllSetsReps(exerciseId: String, reps: Int) {
        updateExerciseInCurrentDay(exerciseId) { ex ->
            ex.copy(
                sets = ex.sets.map { set ->
                    set.copy(targetReps = reps.coerceAtLeast(0))
                }
            )
        }
    }

    fun linkExerciseWithNext(exerciseId: String) {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state
            val currentDay = state.days[currentDayIdx]
            val list = currentDay.exercises.toMutableList()
            val index = list.indexOfFirst { it.id == exerciseId }
            if (index != -1 && index < list.size - 1) {
                val currentEx = list[index]
                val nextEx = list[index + 1]
                val groupId = currentEx.supersetGroupId ?: nextEx.supersetGroupId ?: "ss-${currentTimeMillis()}-${(1000..9999).random()}"
                
                val cleanedCurrentSets = currentEx.sets.map { it.copy(isDropSet = false) }
                val cleanedNextSets = nextEx.sets.map { it.copy(isDropSet = false) }

                list[index] = currentEx.copy(supersetGroupId = groupId, sets = cleanedCurrentSets)
                list[index + 1] = nextEx.copy(supersetGroupId = groupId, sets = cleanedNextSets)
                val updatedDays = state.days.toMutableList()
                updatedDays[currentDayIdx] = currentDay.copy(exercises = list)
                state.copy(days = updatedDays)
            } else {
                state
            }
        }
    }

    fun unlinkExerciseFromSuperset(exerciseId: String) {
        _uiState.update { state ->
            val currentDayIdx = state.selectedDayIndex
            if (currentDayIdx !in state.days.indices) return@update state
            val currentDay = state.days[currentDayIdx]
            val list = currentDay.exercises.map { ex ->
                if (ex.id == exerciseId) ex.copy(supersetGroupId = null) else ex
            }
            val groupCounts = list.filter { it.supersetGroupId != null }.groupBy { it.supersetGroupId }.mapValues { it.value.size }
            val cleanedList = list.map { ex ->
                if (ex.supersetGroupId != null && (groupCounts[ex.supersetGroupId] ?: 0) < 2) {
                    ex.copy(supersetGroupId = null)
                } else {
                    ex
                }
            }
            val updatedDays = state.days.toMutableList()
            updatedDays[currentDayIdx] = currentDay.copy(exercises = cleanedList)
            state.copy(days = updatedDays)
        }
    }

    fun toggleIndividualReps(exerciseId: String) {
        updateExerciseInCurrentDay(exerciseId) { ex ->
            val newHas = !ex.hasIndividualReps
            val updatedSets = if (!newHas && ex.sets.isNotEmpty()) {
                // If turning off, make all sets have the target reps of the first set to be uniform
                val firstReps = ex.sets.first().targetReps
                ex.sets.map { it.copy(targetReps = firstReps) }
            } else {
                ex.sets
            }
            ex.copy(hasIndividualReps = newHas, sets = updatedSets)
        }
    }

    fun saveRoutine() {
        val state = _uiState.value
        val routineId = state.routineId ?: "custom-${currentTimeMillis()}"
        val routineName = state.name.ifBlank { "Rutina Personalizada" }

        val routineDays = state.days.map { editableDay ->
            RoutineDay(
                id = editableDay.id,
                dayNumber = editableDay.dayNumber,
                name = editableDay.name.ifBlank { "Día ${editableDay.dayNumber}" },
                exercises = editableDay.exercises.map { editableEx ->
                    val safeRestSeconds = editableEx.restSeconds.coerceAtLeast(0)
                    Exercise(
                        id = editableEx.id,
                        name = editableEx.name.ifBlank { "Ejercicio" },
                        muscleGroup = editableEx.muscleGroup,
                        restSeconds = safeRestSeconds,
                        supersetGroupId = editableEx.supersetGroupId,
                        notes = editableEx.notes,
                        isTimed = editableEx.isTimed,
                        sets = editableEx.sets.mapIndexed { idx, editableSet ->
                            ExerciseSet(
                                id = editableSet.id.ifBlank { "${editableEx.id}-set-${idx + 1}" },
                                setNumber = idx + 1,
                                targetReps = editableSet.targetReps,
                                isDropSet = editableSet.isDropSet
                            )
                        }
                    )
                }
            )
        }

        val routine = Routine(
            id = routineId,
            name = routineName,
            type = RoutineType.STRENGTH,
            description = "Rutina personalizada",
            days = routineDays,
            createdAt = currentTimeMillis(),
            updatedAt = currentTimeMillis()
        )

        viewModelScope.launch {
            if (state.isEditing) {
                routineRepository.updateRoutine(routine)
            } else {
                routineRepository.createRoutine(routine)
            }
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
