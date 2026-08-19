package com.example.gym.feature.strength

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.domain.model.Exercise
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.SetStatus
import com.example.gym.domain.model.StrengthWorkoutSnapshot
import com.example.gym.domain.model.TimerPhaseType
import com.example.gym.domain.model.TimerSequenceFactory
import com.example.gym.domain.model.TimerStatus
import com.example.gym.domain.model.isEntireWorkoutProcessed
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.timer.WorkoutTimerController
import com.example.gym.domain.usecase.WorkoutCompletionCoordinator
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StrengthWorkoutUiState(
    val routine: Routine? = null,
    val currentDayIndex: Int = 0,
    val restTimerSeconds: Int = 0,
    val restTimerTotal: Int = 90,
    val isRestTimerRunning: Boolean = false,
    val enabledSets: Map<String, Set<Int>> = emptyMap(),
    val setStatuses: Map<String, Map<Int, SetStatus>> = emptyMap(),
    val isLoading: Boolean = true,
    val isFinished: Boolean = false,
    val showBodyHighlight: Boolean = false,
    val activeTimedExerciseId: String? = null,
    val activeTimedSetNumber: Int = 0,
    val activeTimedSeconds: Int = 0,
    val activeTimedTotal: Int = 0,
    val isActiveTimedOnRest: Boolean = false,
    val isTimedExercisePaused: Boolean = false,
    val replacementRequired: Boolean = false,
    val persistenceError: String? = null
) {
    val completedSets: Map<String, Set<Int>>
        get() = setStatuses.mapValues { (_, statuses) ->
            statuses.filterValues { it == SetStatus.COMPLETED }.keys
        }
}

class StrengthWorkoutViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    private val activeWorkoutRepository: ActiveWorkoutRepository,
    private val timerController: WorkoutTimerController,
    private val completionCoordinator: WorkoutCompletionCoordinator
) : ViewModel() {
    private val _uiState = MutableStateFlow(StrengthWorkoutUiState())
    val uiState: StateFlow<StrengthWorkoutUiState> = _uiState.asStateFlow()

    private var requestedRoutineId: String? = null
    private var pendingRoutine: Routine? = null
    private var currentSessionId: String? = null
    private var loadJob: Job? = null

    init {
        viewModelScope.launch {
            workoutRepository.getShowBodyHighlight().collect { enabled ->
                _uiState.update { it.copy(showBodyHighlight = enabled) }
            }
        }
        viewModelScope.launch {
            activeWorkoutRepository.observe().collect { snapshot ->
                if (snapshot is StrengthWorkoutSnapshot && snapshot.routineId == requestedRoutineId) {
                    applySnapshot(snapshot)
                    if (snapshot.isEntireWorkoutProcessed()) {
                        _uiState.update { it.copy(isFinished = true) }
                    }
                }
            }
        }
        viewModelScope.launch {
            workoutRepository.getWorkoutHistory().collect { history ->
                val sessionId = currentSessionId
                if (sessionId != null && history.any { it.stableSessionId == sessionId }) {
                    _uiState.update { it.copy(isFinished = true) }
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

    fun loadRoutine(routineId: String) {
        if (requestedRoutineId == routineId && !_uiState.value.isLoading) return
        requestedRoutineId = routineId
        loadJob?.cancel()
        _uiState.update {
            StrengthWorkoutUiState(isLoading = true, showBodyHighlight = it.showBodyHighlight)
        }
        loadJob = viewModelScope.launch {
            val active = activeWorkoutRepository.observe().value
            if (active is StrengthWorkoutSnapshot && active.routineId == routineId) {
                applySnapshot(active)
                timerController.restore(active.sessionId)
                return@launch
            }
            val routine = routineRepository.getRoutineById(routineId).first()
            if (routine == null) {
                _uiState.update { it.copy(isLoading = false, isFinished = true) }
                return@launch
            }
            if (active != null) {
                pendingRoutine = routine
                _uiState.update {
                    it.copy(
                        routine = routine,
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
            val active = activeWorkoutRepository.observe().value
            if (active != null) {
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

    fun completeSet(exerciseId: String, setNumber: Int) {
        markSetStatus(exerciseId, setNumber, SetStatus.COMPLETED)
    }

    fun markSetStatus(exerciseId: String, setNumber: Int, status: SetStatus) {
        if (!isSetEnabled(exerciseId, setNumber)) return
        viewModelScope.launch {
            val state = _uiState.value
            val routine = state.routine ?: return@launch
            val day = routine.days.getOrNull(state.currentDayIndex) ?: return@launch
            val result = activeWorkoutRepository.update(activeSessionId() ?: return@launch) { snapshot ->
                val strength = snapshot as? StrengthWorkoutSnapshot ?: return@update snapshot
                val exerciseStatuses = strength.setStatuses[exerciseId].orEmpty() + (setNumber to status)
                strength.copy(
                    setStatuses = strength.setStatuses + (exerciseId to exerciseStatuses),
                    updatedAtMillis = currentTimeMillis()
                )
            }
            if (result !is RepositoryResult.Success || result.value !is StrengthWorkoutSnapshot) return@launch
            val updated = result.value
            applySnapshot(updated)
            if (updated.isEntireWorkoutProcessed()) {
                finishWorkout(updated)
                return@launch
            }
            val exercise = day.exercises.find { it.id == exerciseId } ?: return@launch
            if (status != SetStatus.SKIPPED && !exercise.isTimed && shouldStartRest(exercise, setNumber, updated)) {
                startRestTimer(exercise.restSeconds)
            } else if (!exercise.isTimed) {
                resetRestTimer()
            }
        }
    }

    fun uncompleteSet(exerciseId: String, setNumber: Int) {
        val state = _uiState.value
        val routine = state.routine ?: return
        val day = routine.days.getOrNull(state.currentDayIndex) ?: return
        val chronological = getChronologicalSets(day.exercises)
        val selectedIndex = chronological.indexOfFirst { it.exerciseId == exerciseId && it.setNumber == setNumber }
        if (selectedIndex < 0) return
        viewModelScope.launch {
            val result = activeWorkoutRepository.update(activeSessionId() ?: return@launch) { snapshot ->
                val strength = snapshot as? StrengthWorkoutSnapshot ?: return@update snapshot
                val statuses = strength.setStatuses.mapValues { (id, exerciseStatuses) ->
                    exerciseStatuses.filter { (number, _) ->
                        val index = chronological.indexOfFirst { it.exerciseId == id && it.setNumber == number }
                        index in 0 until selectedIndex
                    }
                }.filterValues { it.isNotEmpty() }
                strength.copy(setStatuses = statuses, updatedAtMillis = currentTimeMillis())
            }
            if (result is RepositoryResult.Success && result.value is StrengthWorkoutSnapshot) {
                applySnapshot(result.value)
            }
        }
    }

    fun isSetEnabled(exerciseId: String, setNumber: Int): Boolean =
        _uiState.value.enabledSets[exerciseId]?.contains(setNumber) == true

    fun isSetCompleted(exerciseId: String, setNumber: Int): Boolean =
        _uiState.value.setStatuses[exerciseId]?.get(setNumber) == SetStatus.COMPLETED

    fun getSetStatus(exerciseId: String, setNumber: Int): SetStatus? =
        _uiState.value.setStatuses[exerciseId]?.get(setNumber)

    fun nextDay() = changeDay(1)

    fun previousDay() = changeDay(-1)

    fun startRestTimer(totalSeconds: Int = _uiState.value.restTimerTotal) {
        val sessionId = activeSessionId() ?: return
        viewModelScope.launch {
            timerController.startSequence(
                sessionId,
                TimerSequenceFactory.strengthRest(sessionId, totalSeconds.coerceAtLeast(1))
            )
        }
    }

    fun resetRestTimer() {
        val snapshot = activeSnapshot() ?: return
        if (snapshot.timerState?.currentPhase?.type != TimerPhaseType.STRENGTH_REST) return
        viewModelScope.launch { timerController.cancel(snapshot.sessionId) }
    }

    fun startTimedExercise(exerciseId: String) {
        val snapshot = activeSnapshot() ?: return
        val day = snapshot.routine.days.getOrNull(snapshot.dayIndex) ?: return
        val exercise = day.exercises.find { it.id == exerciseId } ?: return
        val processed = snapshot.setStatuses[exerciseId].orEmpty().keys
        val sequence = TimerSequenceFactory.timedExercise(snapshot.sessionId, exercise, processed)
        if (sequence.phases.isEmpty()) return
        viewModelScope.launch { timerController.startSequence(snapshot.sessionId, sequence) }
    }

    fun pauseTimedExercise() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch { timerController.pause(snapshot.sessionId) }
    }

    fun resumeTimedExercise() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch { timerController.resume(snapshot.sessionId) }
    }

    fun stopTimedExercise() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch { timerController.cancel(snapshot.sessionId) }
    }

    fun skipTimedExercise(exerciseId: String) {
        val snapshot = activeSnapshot() ?: return
        val day = snapshot.routine.days.getOrNull(snapshot.dayIndex) ?: return
        val exercise = day.exercises.find { it.id == exerciseId } ?: return
        viewModelScope.launch {
            if (snapshot.timerState != null) timerController.cancel(snapshot.sessionId)
            val result = activeWorkoutRepository.update(snapshot.sessionId) { active ->
                val strength = active as? StrengthWorkoutSnapshot ?: return@update active
                val statuses = strength.setStatuses[exerciseId].orEmpty().toMutableMap()
                exercise.sets.forEach {
                    if (it.setNumber !in statuses) statuses[it.setNumber] = SetStatus.SKIPPED
                }
                strength.copy(
                    setStatuses = strength.setStatuses + (exerciseId to statuses),
                    updatedAtMillis = currentTimeMillis()
                )
            }
            if (result is RepositoryResult.Success && result.value is StrengthWorkoutSnapshot) {
                val updated = result.value
                applySnapshot(updated)
                if (updated.isEntireWorkoutProcessed()) finishWorkout(updated)
            }
        }
    }

    fun discardWorkout() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch {
            timerController.cancel(snapshot.sessionId)
            activeWorkoutRepository.discard(snapshot.sessionId)
        }
    }

    fun retryCompletion() {
        val snapshot = activeSnapshot() ?: return
        viewModelScope.launch { finishWorkout(snapshot) }
    }

    private suspend fun createWorkout(routine: Routine, replaceExisting: Boolean) {
        val day = routine.days.firstOrNull()
        val now = currentTimeMillis()
        val snapshot = StrengthWorkoutSnapshot(
            sessionId = "strength-${routine.id}-$now",
            startedAtMillis = now,
            updatedAtMillis = now,
            routineId = routine.id,
            routineName = routine.name,
            routine = routine,
            dayId = day?.id.orEmpty(),
            dayIndex = 0
        )
        val result = activeWorkoutRepository.create(snapshot, replaceExisting)
        if (result is RepositoryResult.Success) {
            applySnapshot(snapshot)
        } else {
            _uiState.update { it.copy(isLoading = false, persistenceError = errorMessage(result)) }
        }
    }

    private fun changeDay(offset: Int) {
        val snapshot = activeSnapshot() ?: return
        if (snapshot.setStatuses.values.any { it.isNotEmpty() }) return
        val nextIndex = snapshot.dayIndex + offset
        val day = snapshot.routine.days.getOrNull(nextIndex) ?: return
        viewModelScope.launch {
            val result = activeWorkoutRepository.update(snapshot.sessionId) { active ->
                val strength = active as? StrengthWorkoutSnapshot ?: return@update active
                strength.copy(
                    dayId = day.id,
                    dayIndex = nextIndex,
                    setStatuses = emptyMap(),
                    updatedAtMillis = currentTimeMillis()
                )
            }
            if (result is RepositoryResult.Success && result.value is StrengthWorkoutSnapshot) {
                applySnapshot(result.value)
            }
        }
    }

    private suspend fun finishWorkout(snapshot: StrengthWorkoutSnapshot) {
        if (snapshot.timerState != null) timerController.cancel(snapshot.sessionId)
        when (val result = completionCoordinator.complete(snapshot.copy(timerState = null))) {
            is RepositoryResult.Success -> _uiState.update { it.copy(isFinished = true, persistenceError = null) }
            is RepositoryResult.Failure -> _uiState.update {
                it.copy(isFinished = true, persistenceError = result.error.technicalMessage)
            }
        }
    }

    private fun applySnapshot(snapshot: StrengthWorkoutSnapshot) {
        currentSessionId = snapshot.sessionId
        val processed = snapshot.setStatuses.mapValues { it.value.keys }
        _uiState.update {
            it.copy(
                routine = snapshot.routine,
                currentDayIndex = snapshot.dayIndex,
                enabledSets = calculateEnabledSets(snapshot.routine, snapshot.dayIndex, processed),
                setStatuses = snapshot.setStatuses,
                isLoading = false,
                replacementRequired = false,
                persistenceError = null
            )
        }
        applyTimerDisplay(snapshot)
    }

    fun refreshTimerDisplay() {
        applyTimerDisplay(activeSnapshot())
    }

    private fun applyTimerDisplay(snapshot: StrengthWorkoutSnapshot?) {
        val timer = snapshot?.timerState
        val phase = timer?.currentPhase
        val remaining = timer?.remainingSeconds(currentTimeMillis()) ?: 0
        val isRest = phase?.type == TimerPhaseType.STRENGTH_REST
        val isTimed = phase?.type in setOf(TimerPhaseType.TIMED_SET, TimerPhaseType.TIMED_REST)
        _uiState.update {
            it.copy(
                restTimerSeconds = if (isRest) remaining else 0,
                restTimerTotal = if (isRest) timer.currentPhaseTotalSeconds else it.restTimerTotal,
                isRestTimerRunning = isRest && timer.status == TimerStatus.RUNNING,
                activeTimedExerciseId = if (isTimed) phase?.exerciseId else null,
                activeTimedSetNumber = if (isTimed) phase?.setNumber ?: 0 else 0,
                activeTimedSeconds = if (isTimed) remaining else 0,
                activeTimedTotal = if (isTimed) timer?.currentPhaseTotalSeconds ?: 0 else 0,
                isActiveTimedOnRest = phase?.type == TimerPhaseType.TIMED_REST,
                isTimedExercisePaused = isTimed && timer?.status == TimerStatus.PAUSED
            )
        }
    }

    private fun shouldStartRest(
        exercise: Exercise,
        setNumber: Int,
        snapshot: StrengthWorkoutSnapshot
    ): Boolean {
        val day = snapshot.routine.days.getOrNull(snapshot.dayIndex) ?: return false
        val groupId = exercise.supersetGroupId
        if (groupId != null) {
            return day.exercises.filter { it.supersetGroupId == groupId }.all { grouped ->
                grouped.sets.none { it.setNumber == setNumber } ||
                    snapshot.setStatuses[grouped.id]?.containsKey(setNumber) == true
            }
        }
        val currentIndex = exercise.sets.indexOfFirst { it.setNumber == setNumber }
        return exercise.sets.getOrNull(currentIndex + 1)?.isDropSet != true
    }

    private fun activeSnapshot(): StrengthWorkoutSnapshot? =
        activeWorkoutRepository.observe().value as? StrengthWorkoutSnapshot

    private fun activeSessionId(): String? = activeSnapshot()?.sessionId

    private fun errorMessage(result: RepositoryResult<*>): String? =
        (result as? RepositoryResult.Failure)?.error?.technicalMessage

    private fun calculateEnabledSets(
        routine: Routine,
        currentDayIndex: Int,
        processedSets: Map<String, Set<Int>>
    ): Map<String, Set<Int>> {
        val day = routine.days.getOrNull(currentDayIndex) ?: return emptyMap()
        val chronological = getChronologicalSets(day.exercises)
        val enabled = mutableMapOf<String, MutableSet<Int>>()
        var firstPending: ExerciseSetRef? = null
        chronological.forEach { reference ->
            if (processedSets[reference.exerciseId]?.contains(reference.setNumber) == true) {
                enabled.getOrPut(reference.exerciseId) { mutableSetOf() }.add(reference.setNumber)
            } else if (firstPending == null) {
                firstPending = reference
            }
        }
        firstPending?.let { enabled.getOrPut(it.exerciseId) { mutableSetOf() }.add(it.setNumber) }
        return enabled
    }

    override fun onCleared() {
        loadJob?.cancel()
        super.onCleared()
    }
}

data class ExerciseSetRef(
    val exerciseId: String,
    val setNumber: Int
)

fun getChronologicalSets(exercises: List<Exercise>): List<ExerciseSetRef> {
    val result = mutableListOf<ExerciseSetRef>()
    var index = 0
    while (index < exercises.size) {
        val exercise = exercises[index]
        val groupId = exercise.supersetGroupId
        if (groupId == null) {
            exercise.sets.forEach { result += ExerciseSetRef(exercise.id, it.setNumber) }
            index++
            continue
        }
        val group = mutableListOf<Exercise>()
        var groupIndex = index
        while (groupIndex < exercises.size && exercises[groupIndex].supersetGroupId == groupId) {
            group += exercises[groupIndex]
            groupIndex++
        }
        val maxSets = group.maxOfOrNull { it.sets.size } ?: 0
        for (setNumber in 1..maxSets) {
            group.forEach { grouped ->
                grouped.sets.find { it.setNumber == setNumber }?.let {
                    result += ExerciseSetRef(grouped.id, setNumber)
                }
            }
        }
        index = groupIndex
    }
    return result
}
