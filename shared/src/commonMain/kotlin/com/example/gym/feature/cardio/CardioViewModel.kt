package com.example.gym.feature.cardio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.domain.model.CardioExercise
import com.example.gym.domain.model.CardioExerciseType
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.CardioWorkoutSnapshot
import com.example.gym.domain.model.TimerPhaseType
import com.example.gym.domain.model.TimerSequenceFactory
import com.example.gym.domain.model.TimerStatus
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.timer.WorkoutTimerController
import com.example.gym.domain.usecase.WorkoutCompletionCoordinator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CardioUiState(
    val availableRoutines: List<CardioRoutine> = emptyList(),
    val selectedRoutine: CardioRoutine? = null,
    val currentExerciseIndex: Int = 0,
    val remainingSeconds: Int = 0,
    val totalSeconds: Int = 0,
    val isPaused: Boolean = false,
    val isFinished: Boolean = false,
    val isWorkoutStarted: Boolean = false,
    val isLoading: Boolean = true,
    val replacementRequired: Boolean = false,
    val persistenceError: String? = null
) {
    val currentExercise: CardioExercise?
        get() = selectedRoutine?.exercises?.getOrNull(currentExerciseIndex)

    val progress: Float
        get() = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds else 1f

    val totalExercises: Int
        get() = selectedRoutine?.exercises?.size ?: 0

    val overallProgress: Float
        get() = if (totalExercises > 0) currentExerciseIndex.toFloat() / totalExercises else 0f
}

class CardioViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    private val activeWorkoutRepository: ActiveWorkoutRepository,
    private val timerController: WorkoutTimerController,
    private val completionCoordinator: WorkoutCompletionCoordinator
) : ViewModel() {
    private val _uiState = MutableStateFlow(CardioUiState())
    val uiState: StateFlow<CardioUiState> = _uiState.asStateFlow()
    private var requestedRoutineId: String? = null
    private var pendingRoutine: CardioRoutine? = null
    private var currentSessionId: String? = null

    init {
        viewModelScope.launch {
            routineRepository.getCardioRoutines().collect { routines ->
                _uiState.update { it.copy(availableRoutines = routines, isLoading = false) }
            }
        }
        viewModelScope.launch {
            activeWorkoutRepository.observe().collect { snapshot ->
                if (snapshot is CardioWorkoutSnapshot && snapshot.routineId == requestedRoutineId) {
                    currentSessionId = snapshot.sessionId
                    applySnapshot(snapshot)
                    if (snapshot.timerState?.status == TimerStatus.COMPLETED) {
                        _uiState.update { it.copy(isFinished = true, isWorkoutStarted = false) }
                    }
                }
            }
        }
        viewModelScope.launch {
            workoutRepository.getWorkoutHistory().collect { history ->
                val sessionId = currentSessionId
                if (sessionId != null && history.any { it.stableSessionId == sessionId }) {
                    _uiState.update { it.copy(isFinished = true, isWorkoutStarted = false, isPaused = false) }
                }
            }
        }
        viewModelScope.launch {
            workoutRepository.getLastError().collect { error ->
                if (error != null && currentSessionId != null) {
                    _uiState.update { it.copy(persistenceError = error.technicalMessage) }
                }
            }
        }
    }

    fun selectRoutine(routineId: String) {
        if (requestedRoutineId == routineId && _uiState.value.isWorkoutStarted) return
        requestedRoutineId = routineId
        _uiState.update { it.copy(isLoading = true, isFinished = false) }
        viewModelScope.launch {
            val active = activeWorkoutRepository.observe().value
            if (active is CardioWorkoutSnapshot && active.routineId == routineId) {
                currentSessionId = active.sessionId
                applySnapshot(active)
                timerController.restore(active.sessionId)
                return@launch
            }
            val routine = routineRepository.getCardioRoutineById(routineId).first()
            if (routine == null) {
                _uiState.update { it.copy(isLoading = false, isFinished = true) }
                return@launch
            }
            if (active != null) {
                pendingRoutine = routine
                _uiState.update {
                    it.copy(
                        selectedRoutine = routine,
                        isLoading = false,
                        replacementRequired = true
                    )
                }
                return@launch
            }
            createWorkout(routine, replaceExisting = false)
        }
    }

    fun confirmReplacement() {
        val routine = pendingRoutine ?: return
        viewModelScope.launch {
            activeWorkoutRepository.observe().value?.let { active ->
                timerController.cancel(active.sessionId)
                activeWorkoutRepository.discard(active.sessionId)
            }
            pendingRoutine = null
            createWorkout(routine, replaceExisting = true)
        }
    }

    fun dismissReplacement() {
        pendingRoutine = null
        _uiState.update { it.copy(replacementRequired = false) }
    }

    fun togglePause() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch {
            if (snapshot.timerState?.status == TimerStatus.PAUSED) {
                timerController.resume(snapshot.sessionId)
            } else {
                timerController.pause(snapshot.sessionId)
            }
        }
    }

    fun addFiveSeconds() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch { timerController.addTime(snapshot.sessionId, 5) }
    }

    fun skipWarmup() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch {
            var current = activeSnapshot()
            while (current?.timerState?.currentPhase?.type == TimerPhaseType.CARDIO_WARMUP) {
                timerController.skipPhase(current.sessionId)
                current = activeSnapshot()
            }
        }
    }

    fun changeExercise() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch { timerController.skipPhase(snapshot.sessionId) }
    }

    fun finishWorkout() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch {
            timerController.pause(snapshot.sessionId)
            val retained = activeSnapshot() ?: snapshot
            when (val result = completionCoordinator.complete(retained)) {
                is RepositoryResult.Success -> _uiState.update {
                    it.copy(isFinished = true, isPaused = false, isWorkoutStarted = false, persistenceError = null)
                }
                is RepositoryResult.Failure -> _uiState.update {
                    it.copy(
                        isFinished = true,
                        isPaused = false,
                        isWorkoutStarted = false,
                        persistenceError = result.error.technicalMessage
                    )
                }
            }
        }
    }

    fun retryCompletion() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch {
            when (val result = completionCoordinator.complete(snapshot)) {
                is RepositoryResult.Success -> _uiState.update {
                    it.copy(isFinished = true, isWorkoutStarted = false, persistenceError = null)
                }
                is RepositoryResult.Failure -> _uiState.update {
                    it.copy(persistenceError = result.error.technicalMessage)
                }
            }
        }
    }

    fun discardWorkout() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch {
            timerController.cancel(snapshot.sessionId)
            activeWorkoutRepository.discard(snapshot.sessionId)
            resetLocalState()
        }
    }

    fun resetSelection() {
        resetLocalState()
    }

    private suspend fun createWorkout(routine: CardioRoutine, replaceExisting: Boolean) {
        if (routine.exercises.isEmpty()) {
            _uiState.update {
                it.copy(selectedRoutine = routine, isLoading = false, isFinished = true, isWorkoutStarted = false)
            }
            return
        }
        val now = currentTimeMillis()
        val sessionId = "cardio-${routine.id}-$now"
        val snapshot = CardioWorkoutSnapshot(
            sessionId = sessionId,
            startedAtMillis = now,
            updatedAtMillis = now,
            routineId = routine.id,
            routineName = routine.name,
            routine = routine
        )
        when (val result = activeWorkoutRepository.create(snapshot, replaceExisting)) {
            is RepositoryResult.Success -> {
                currentSessionId = sessionId
                applySnapshot(snapshot)
                timerController.startSequence(sessionId, TimerSequenceFactory.cardio(sessionId, routine))
            }
            is RepositoryResult.Failure -> _uiState.update {
                it.copy(isLoading = false, persistenceError = result.error.technicalMessage)
            }
        }
    }

    private fun applySnapshot(snapshot: CardioWorkoutSnapshot) {
        _uiState.update {
            it.copy(
                selectedRoutine = snapshot.routine,
                isWorkoutStarted = snapshot.timerState?.status in setOf(TimerStatus.RUNNING, TimerStatus.PAUSED),
                isPaused = snapshot.timerState?.status == TimerStatus.PAUSED,
                isLoading = false,
                replacementRequired = false,
                persistenceError = null
            )
        }
        applyTimerDisplay(snapshot)
    }

    fun refreshTimerDisplay() {
        activeSnapshot()?.let(::applyTimerDisplay)
    }

    private fun applyTimerDisplay(snapshot: CardioWorkoutSnapshot) {
        val timer = snapshot.timerState ?: return
        val index = timer.currentPhase?.cardioExerciseIndex ?: timer.phaseIndex
        _uiState.update {
            it.copy(
                currentExerciseIndex = index.coerceIn(0, (snapshot.routine.exercises.size - 1).coerceAtLeast(0)),
                remainingSeconds = timer.remainingSeconds(currentTimeMillis()),
                totalSeconds = timer.currentPhaseTotalSeconds,
                isPaused = timer.status == TimerStatus.PAUSED,
                isWorkoutStarted = timer.status in setOf(TimerStatus.RUNNING, TimerStatus.PAUSED)
            )
        }
    }

    private fun activeSnapshot(): CardioWorkoutSnapshot? {
        val snapshot = activeWorkoutRepository.observe().value as? CardioWorkoutSnapshot
        return snapshot?.takeIf { requestedRoutineId == null || it.routineId == requestedRoutineId }
    }

    private fun resetLocalState() {
        val routines = _uiState.value.availableRoutines
        currentSessionId = null
        requestedRoutineId = null
        _uiState.value = CardioUiState(availableRoutines = routines, isLoading = false)
    }

}
