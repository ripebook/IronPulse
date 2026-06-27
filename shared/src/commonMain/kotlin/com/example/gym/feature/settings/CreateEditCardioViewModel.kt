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

data class EditableCardioExercise(
    val id: String = getRandomId(),
    val name: String = "",
    val durationSeconds: Int = 60,
    val type: CardioExerciseType = CardioExerciseType.WORK
)

data class CreateEditCardioUiState(
    val routineId: String? = null,
    val name: String = "",
    val exercises: List<EditableCardioExercise> = emptyList(),
    val isEditing: Boolean = false,
    val isSaved: Boolean = false,
    val isLoading: Boolean = false
)

private fun getRandomId() = "cardio-ex-${currentTimeMillis()}-${(1000..9999).random()}"

class CreateEditCardioViewModel(
    private val routineRepository: RoutineRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateEditCardioUiState())
    val uiState: StateFlow<CreateEditCardioUiState> = _uiState.asStateFlow()

    fun loadRoutine(routineId: String?) {
        if (routineId == null) {
            _uiState.update {
                CreateEditCardioUiState(
                    name = "",
                    exercises = emptyList(),
                    isEditing = false
                )
            }
            return
        }

        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val routine = routineRepository.getCardioRoutineById(routineId).first()
            if (routine != null) {
                val editableExercises = routine.exercises.map { exercise ->
                    EditableCardioExercise(
                        id = exercise.id,
                        name = exercise.name,
                        durationSeconds = exercise.durationSeconds,
                        type = exercise.type
                    )
                }
                _uiState.update {
                    it.copy(
                        routineId = routineId,
                        name = routine.name,
                        exercises = editableExercises,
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

    fun addExercise() {
        _uiState.update { state ->
            val newExercise = EditableCardioExercise(
                name = "",
                durationSeconds = 60,
                type = CardioExerciseType.WORK
            )
            state.copy(exercises = state.exercises + newExercise)
        }
    }

    fun removeExercise(exerciseId: String) {
        _uiState.update { state ->
            val updated = state.exercises.filter { it.id != exerciseId }
            state.copy(exercises = updated)
        }
    }

    fun moveExerciseUp(exerciseId: String) {
        _uiState.update { state ->
            val list = state.exercises.toMutableList()
            val index = list.indexOfFirst { it.id == exerciseId }
            if (index > 0) {
                val item = list.removeAt(index)
                list.add(index - 1, item)
                state.copy(exercises = list)
            } else {
                state
            }
        }
    }

    fun moveExerciseDown(exerciseId: String) {
        _uiState.update { state ->
            val list = state.exercises.toMutableList()
            val index = list.indexOfFirst { it.id == exerciseId }
            if (index != -1 && index < list.size - 1) {
                val item = list.removeAt(index)
                list.add(index + 1, item)
                state.copy(exercises = list)
            } else {
                state
            }
        }
    }

    fun updateExercise(exerciseId: String, update: (EditableCardioExercise) -> EditableCardioExercise) {
        _uiState.update { state ->
            val updated = state.exercises.map { exercise ->
                if (exercise.id == exerciseId) update(exercise) else exercise
            }
            state.copy(exercises = updated)
        }
    }

    fun saveRoutine() {
        val state = _uiState.value
        val routineId = state.routineId ?: "cardio-custom-${currentTimeMillis()}"
        val routineName = state.name.ifBlank { "Rutina de Cardio" }

        val cardioExercises = state.exercises.mapIndexed { index, editableEx ->
            val safeDuration = editableEx.durationSeconds.coerceAtLeast(1)
            CardioExercise(
                id = editableEx.id,
                name = editableEx.name.ifBlank {
                    when (editableEx.type) {
                        CardioExerciseType.WARMUP -> "Calentamiento"
                        CardioExerciseType.WORK -> "Ejercicio de Cardio"
                        CardioExerciseType.REST -> "Descanso"
                        CardioExerciseType.COOLDOWN -> "Enfriamiento"
                    }
                },
                durationSeconds = safeDuration,
                type = editableEx.type,
                order = index + 1
            )
        }

        val routine = CardioRoutine(
            id = routineId,
            name = routineName,
            exercises = cardioExercises,
            totalDurationSeconds = cardioExercises.sumOf { it.durationSeconds }
        )

        viewModelScope.launch {
            if (state.isEditing) {
                routineRepository.updateCardioRoutine(routine)
            } else {
                routineRepository.createCardioRoutine(routine)
            }
            _uiState.update { it.copy(isSaved = true) }
        }
    }
}
