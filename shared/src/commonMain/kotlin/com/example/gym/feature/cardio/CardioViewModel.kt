package com.example.gym.feature.cardio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.domain.model.CardioExercise
import com.example.gym.domain.model.CardioExerciseType
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.model.RoutineType
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.SoundPlayer
import com.example.gym.core.util.SoundType
import com.example.gym.core.util.TimerNotificationManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first

data class CardioUiState(
    val availableRoutines: List<CardioRoutine> = emptyList(),
    val selectedRoutine: CardioRoutine? = null,
    val currentExerciseIndex: Int = 0,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val isWorkoutStarted: Boolean = false,
    val isLoading: Boolean = true
) {
    val currentExercise: CardioExercise?
        get() = selectedRoutine?.exercises?.getOrNull(currentExerciseIndex)

    val progress: Float
        get() = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 1f

    val totalExercises: Int
        get() = selectedRoutine?.exercises?.size ?: 0

    val overallProgress: Float
        get() = if (totalExercises > 0) currentExerciseIndex.toFloat() / totalExercises.toFloat() else 0f
}

class CardioViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CardioUiState())
    val uiState: StateFlow<CardioUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var startTimeMillis: Long = 0L

    init {
        loadCardioRoutines()
    }

    private fun loadCardioRoutines() {
        viewModelScope.launch {
            routineRepository.getCardioRoutines().collect { routines ->
                _uiState.update { it.copy(availableRoutines = routines, isLoading = false) }
            }
        }
    }

    fun selectRoutine(routineId: String) {
        viewModelScope.launch {
            val routine = routineRepository.getCardioRoutineById(routineId).first()
            routine?.let {
                if (it.exercises.isEmpty()) {
                    _uiState.update { state ->
                        state.copy(
                            selectedRoutine = it,
                            isWorkoutStarted = false,
                            isFinished = true,
                            isPaused = false
                        )
                    }
                    return@launch
                }
                if (startTimeMillis == 0L) {
                    startTimeMillis = currentTimeMillis()
                }
                val firstExercise = it.exercises.first()
                _uiState.update { state ->
                    state.copy(
                        selectedRoutine = it,
                        currentExerciseIndex = 0,
                        remainingSeconds = firstExercise.durationSeconds,
                        totalSeconds = firstExercise.durationSeconds,
                        isWorkoutStarted = true,
                        isFinished = false,
                        isPaused = false
                    )
                }
                startTimer()
            }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var lastBeepedSecond = -1
            var endTimeMillis = currentTimeMillis() + _uiState.value.remainingSeconds * 1000L

            val exerciseName = _uiState.value.currentExercise?.name ?: "Cardio"
            TimerNotificationManager.showTimerNotification(exerciseName, _uiState.value.remainingSeconds, endTimeMillis)

            var wasPaused = false

            while (_uiState.value.remainingSeconds > 0 && !_uiState.value.isFinished) {
                if (!_uiState.value.isPaused) {
                    if (wasPaused) {
                        endTimeMillis = currentTimeMillis() + _uiState.value.remainingSeconds * 1000L
                        val currentExName = _uiState.value.currentExercise?.name ?: "Cardio"
                        TimerNotificationManager.showTimerNotification(currentExName, _uiState.value.remainingSeconds, endTimeMillis)
                        wasPaused = false
                    }

                    val now = currentTimeMillis()
                    val remaining = (((endTimeMillis - now) + 999L) / 1000L).toInt().coerceAtLeast(0)

                    if (remaining != _uiState.value.remainingSeconds) {
                        _uiState.update { it.copy(remainingSeconds = remaining) }

                        if (remaining in 1..3 && remaining != lastBeepedSecond) {
                            SoundPlayer.playSound(SoundType.COUNTDOWN)
                            lastBeepedSecond = remaining
                        }

                        if (remaining <= 0) {
                            SoundPlayer.playSound(SoundType.COMPLETION)
                            advanceToNextExercise()

                            val nextExerciseName = _uiState.value.currentExercise?.name ?: "Cardio"
                            if (_uiState.value.isFinished) {
                                TimerNotificationManager.showTimerCompletedNotification("Entrenamiento de Cardio")
                            } else {
                                endTimeMillis = currentTimeMillis() + _uiState.value.remainingSeconds * 1000L
                                TimerNotificationManager.showTimerNotification(nextExerciseName, _uiState.value.remainingSeconds, endTimeMillis)
                                lastBeepedSecond = -1
                            }
                        }
                    }
                    delay(200L)
                } else {
                    wasPaused = true
                    delay(200L)
                    endTimeMillis += 200L
                }
            }
        }
    }

    private fun advanceToNextExercise() {
        val state = _uiState.value
        val routine = state.selectedRoutine ?: return
        val nextIndex = state.currentExerciseIndex + 1

        if (nextIndex < routine.exercises.size) {
            val nextExercise = routine.exercises[nextIndex]
            _uiState.update {
                it.copy(
                    currentExerciseIndex = nextIndex,
                    remainingSeconds = nextExercise.durationSeconds,
                    totalSeconds = nextExercise.durationSeconds
                )
            }
        } else {
            finishWorkout()
        }
    }

    fun togglePause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
        if (_uiState.value.isPaused) {
            TimerNotificationManager.cancelTimerNotification()
        }
    }

    fun addFiveSeconds() {
        _uiState.update {
            it.copy(
                remainingSeconds = it.remainingSeconds + 5,
                totalSeconds = it.totalSeconds + 5
            )
        }
        if (timerJob?.isActive == true && !_uiState.value.isPaused) {
            startTimer()
        }
    }

    fun skipWarmup() {
        val state = _uiState.value
        val routine = state.selectedRoutine ?: return
        val workIndex = routine.exercises.indexOfFirst { it.type == CardioExerciseType.WORK }
        if (workIndex >= 0) {
            val exercise = routine.exercises[workIndex]
            _uiState.update {
                it.copy(
                    currentExerciseIndex = workIndex,
                    remainingSeconds = exercise.durationSeconds,
                    totalSeconds = exercise.durationSeconds
                )
            }
            startTimer()
        }
    }

    fun changeExercise() {
        advanceToNextExercise()
        if (!_uiState.value.isFinished) {
            startTimer()
        }
    }

    fun finishWorkout() {
        timerJob?.cancel()
        TimerNotificationManager.cancelTimerNotification()
        val routine = _uiState.value.selectedRoutine
        if (routine != null) {
            val durationMin = if (startTimeMillis > 0L) {
                val duration = ((currentTimeMillis() - startTimeMillis) / 60000L).toInt().coerceAtLeast(1)
                duration
            } else {
                routine.totalDurationSeconds / 60
            }
            startTimeMillis = 0L
            val exerciseCount = routine.exercises.count { it.type == CardioExerciseType.WORK }
            val session = WorkoutSession(
                id = "ws-${currentTimeMillis()}",
                routineId = routine.id,
                routineName = routine.name,
                type = RoutineType.CARDIO,
                date = currentTimeMillis(),
                durationMinutes = durationMin,
                exercisesCompleted = exerciseCount,
                totalExercises = exerciseCount,
                setsCompleted = 0,
                totalSets = 0,
                notes = "Completado: ${routine.name}"
            )
            viewModelScope.launch {
                workoutRepository.saveWorkoutSession(session)
            }
        }
        _uiState.update {
            it.copy(
                isFinished = true,
                isPaused = false,
                isWorkoutStarted = false
            )
        }
    }

    fun resetSelection() {
        timerJob?.cancel()
        TimerNotificationManager.cancelTimerNotification()
        startTimeMillis = 0L
        _uiState.update {
            CardioUiState(
                availableRoutines = it.availableRoutines,
                isLoading = false
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        TimerNotificationManager.cancelTimerNotification()
    }
}
