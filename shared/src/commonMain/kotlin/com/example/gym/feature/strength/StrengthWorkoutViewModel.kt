package com.example.gym.feature.strength

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.Exercise
import com.example.gym.domain.repository.RoutineRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.model.RoutineType
import com.example.gym.domain.model.MuscleGroup
import com.example.gym.domain.model.SetStatus
import com.example.gym.domain.model.SetDetail
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.SoundPlayer
import com.example.gym.core.util.SoundType
import com.example.gym.core.util.TimerNotificationManager

data class StrengthWorkoutUiState(
    val routine: Routine? = null,
    val currentDayIndex: Int = 0,
    val restTimerSeconds: Int = 0,
    val restTimerTotal: Int = 90,
    val isRestTimerRunning: Boolean = false,
    val completedSets: Map<String, Set<Int>> = emptyMap(),
    val enabledSets: Map<String, Set<Int>> = emptyMap(),
    val setStatuses: Map<String, Map<Int, SetStatus>> = emptyMap(),
    val isWorkoutActive: Boolean = false,
    val isLoading: Boolean = true,
    val isFinished: Boolean = false,
    val showBodyHighlight: Boolean = false,
    val activeTimedExerciseId: String? = null,
    val activeTimedSetNumber: Int = 0,
    val activeTimedSeconds: Int = 0,
    val activeTimedTotal: Int = 0,
    val isActiveTimedOnRest: Boolean = false,
    val isTimedExercisePaused: Boolean = false
)

class StrengthWorkoutViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StrengthWorkoutUiState())
    val uiState: StateFlow<StrengthWorkoutUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var loadJob: Job? = null
    private var timedExerciseJob: Job? = null
    private var startTimeMillis: Long = 0L

    init {
        viewModelScope.launch {
            workoutRepository.getShowBodyHighlight().collect { enabled ->
                _uiState.update { it.copy(showBodyHighlight = enabled) }
            }
        }
    }

    fun loadRoutine(routineId: String) {
        if (_uiState.value.routine?.id == routineId && !_uiState.value.isFinished && !_uiState.value.isLoading) return

        loadJob?.cancel()
        timerJob?.cancel()
        timedExerciseJob?.cancel()
        startTimeMillis = 0L

        _uiState.value = StrengthWorkoutUiState(
            isLoading = true,
            showBodyHighlight = _uiState.value.showBodyHighlight
        )

        loadJob = viewModelScope.launch {
            val routine = routineRepository.getRoutineById(routineId).first()
            startTimeMillis = currentTimeMillis()
            _uiState.update {
                val currentDay = routine?.days?.getOrNull(0)
                val isEmpty = currentDay == null || currentDay.exercises.isEmpty()
                it.copy(
                    routine = routine,
                    isLoading = false,
                    isWorkoutActive = !isEmpty,
                    currentDayIndex = 0,
                    enabledSets = calculateEnabledSets(routine, 0, emptyMap()),
                    setStatuses = emptyMap(),
                    completedSets = emptyMap(),
                    isFinished = isEmpty
                )
            }
        }
    }


    private fun checkWorkoutCompletion(
        routine: Routine?,
        currentDayIndex: Int,
        processedSets: Map<String, Set<Int>>
    ): Boolean {
        if (routine == null) return false
        val currentDay = routine.days.getOrNull(currentDayIndex) ?: return false
        if (currentDay.exercises.isEmpty()) return false

        for (exercise in currentDay.exercises) {
            val processedForExercise = processedSets[exercise.id] ?: emptySet()
            val expectedSetsCount = exercise.sets.size
            if (processedForExercise.size < expectedSetsCount) {
                return false
            }
        }
        return true
    }

    fun completeSet(exerciseId: String, setNumber: Int) {
        markSetStatus(exerciseId, setNumber, SetStatus.COMPLETED)
    }

    fun markSetStatus(exerciseId: String, setNumber: Int, status: SetStatus) {
        if (!isSetEnabled(exerciseId, setNumber)) return
        val state = _uiState.value
        val routine = state.routine ?: return
        val currentDay = routine.days.getOrNull(state.currentDayIndex) ?: return

        // Update setStatuses map
        val currentExerciseStatuses = state.setStatuses[exerciseId] ?: emptyMap()
        val updatedExerciseStatuses = currentExerciseStatuses + (setNumber to status)
        val newSetStatuses = state.setStatuses + (exerciseId to updatedExerciseStatuses)

        // Derive completedSets (only containing COMPLETED sets)
        val newCompletedSets = newSetStatuses.mapValues { (_, setMap) ->
            setMap.filterValues { it == SetStatus.COMPLETED }.keys
        }

        val processedSets = newSetStatuses.mapValues { (_, setMap) -> setMap.keys }
        val isFinished = checkWorkoutCompletion(routine, state.currentDayIndex, processedSets)

        _uiState.update {
            it.copy(
                setStatuses = newSetStatuses,
                completedSets = newCompletedSets,
                enabledSets = calculateEnabledSets(routine, state.currentDayIndex, processedSets),
                isFinished = isFinished
            )
        }

        if (isFinished) {
            val totalExercises = currentDay.exercises.size
            val totalSets = currentDay.exercises.sumOf { it.sets.size }

            val allSetDetails = mutableListOf<com.example.gym.domain.model.SetDetail>()
            var exercisesCompletedCount = 0
            var completedSetsCount = 0

            for (exercise in currentDay.exercises) {
                var allSkipped = true
                for (set in exercise.sets) {
                    val currentStatus = newSetStatuses[exercise.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
                    allSetDetails.add(
                        com.example.gym.domain.model.SetDetail(
                            exerciseId = exercise.id,
                            exerciseName = exercise.name,
                            setNumber = set.setNumber,
                            status = currentStatus
                        )
                    )
                    if (currentStatus != SetStatus.SKIPPED) {
                        allSkipped = false
                    }
                    if (currentStatus == SetStatus.COMPLETED) {
                        completedSetsCount++
                    }
                }
                if (!allSkipped) {
                    exercisesCompletedCount++
                }
            }

            val setsPerMuscle = currentDay.exercises
                .filter { exercise ->
                    exercise.sets.any { set ->
                        val currentStatus = newSetStatuses[exercise.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
                        currentStatus != SetStatus.SKIPPED
                    }
                }
                .groupBy { it.muscleGroup }
                .mapValues { (_, exercises) ->
                    exercises.sumOf { ex ->
                        ex.sets.count { set ->
                            val currentStatus = newSetStatuses[ex.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
                            currentStatus != SetStatus.SKIPPED
                        }
                    }
                }

            val durationMin = if (startTimeMillis > 0L) {
                ((currentTimeMillis() - startTimeMillis) / 60000L).toInt().coerceAtLeast(1)
            } else {
                45
            }
            startTimeMillis = 0L

            val session = WorkoutSession(
                id = "ws-${currentTimeMillis()}",
                routineId = routine.id,
                routineName = routine.name,
                type = RoutineType.STRENGTH,
                date = currentTimeMillis(),
                durationMinutes = durationMin,
                exercisesCompleted = exercisesCompletedCount,
                totalExercises = totalExercises,
                setsCompleted = completedSetsCount,
                totalSets = totalSets,
                notes = "Completado: ${currentDay.name}",
                muscleSetCounts = setsPerMuscle,
                setDetails = allSetDetails
            )
            viewModelScope.launch {
                workoutRepository.saveWorkoutSession(session)
            }
        }

        // Rest timer logic
        if (!isFinished) {
            val exercise = currentDay.exercises.find { it.id == exerciseId }
            val supersetGroupId = exercise?.supersetGroupId
            val isTimed = exercise?.isTimed == true
            val shouldStartRest = if (status == SetStatus.SKIPPED) {
                false
            } else if (supersetGroupId != null) {
                val supersetExercises = currentDay.exercises.filter { it.supersetGroupId == supersetGroupId }
                val allDoneForThisSet = supersetExercises.all { ex ->
                    if (ex.sets.size >= setNumber) {
                        processedSets[ex.id]?.contains(setNumber) == true
                    } else {
                        true
                    }
                }
                allDoneForThisSet
            } else {
                val nextSetIdx = setNumber
                val nextSet = exercise?.sets?.getOrNull(nextSetIdx)
                val isNextDropSet = nextSet?.isDropSet == true
                !isNextDropSet
            }

            if (shouldStartRest && !isTimed) {
                val restSeconds = exercise?.restSeconds ?: 90
                startRestTimer(restSeconds)
            } else if (!isTimed) {
                resetRestTimer()
            }
        } else {
            resetRestTimer()
        }
    }

    fun uncompleteSet(exerciseId: String, setNumber: Int) {
        val state = _uiState.value
        val routine = state.routine ?: return
        val currentDay = routine.days.getOrNull(state.currentDayIndex) ?: return
        val chronoSets = getChronologicalSets(currentDay.exercises)

        val index = chronoSets.indexOfFirst { it.exerciseId == exerciseId && it.setNumber == setNumber }
        if (index == -1) return

        // Roll back statuses for this set and all subsequent sets
        val newSetStatuses = state.setStatuses.mapValues { (exId, setMap) ->
            setMap.filter { (setNum, _) ->
                val setIndex = chronoSets.indexOfFirst { it.exerciseId == exId && it.setNumber == setNum }
                setIndex != -1 && setIndex < index
            }
        }.filterValues { it.isNotEmpty() }

        val newCompletedSets = newSetStatuses.mapValues { (_, setMap) ->
            setMap.filterValues { it == SetStatus.COMPLETED }.keys
        }

        val processedSets = newSetStatuses.mapValues { (_, setMap) -> setMap.keys }
        val isFinished = checkWorkoutCompletion(routine, state.currentDayIndex, processedSets)

        _uiState.update {
            it.copy(
                setStatuses = newSetStatuses,
                completedSets = newCompletedSets,
                enabledSets = calculateEnabledSets(routine, state.currentDayIndex, processedSets),
                isFinished = isFinished
            )
        }
    }

    fun isSetEnabled(exerciseId: String, setNumber: Int): Boolean {
        return _uiState.value.enabledSets[exerciseId]?.contains(setNumber) == true
    }

    fun isSetCompleted(exerciseId: String, setNumber: Int): Boolean {
        return _uiState.value.setStatuses[exerciseId]?.get(setNumber) == SetStatus.COMPLETED
    }

    fun getSetStatus(exerciseId: String, setNumber: Int): SetStatus? {
        return _uiState.value.setStatuses[exerciseId]?.get(setNumber)
    }

    fun nextDay() {
        val state = _uiState.value
        if (state.setStatuses.values.any { it.isNotEmpty() }) return
        val routine = state.routine ?: return
        if (state.currentDayIndex < routine.days.size - 1) {
            val nextIdx = state.currentDayIndex + 1
            val nextDay = routine.days.getOrNull(nextIdx)
            val isEmpty = nextDay == null || nextDay.exercises.isEmpty()
            _uiState.update {
                it.copy(
                    currentDayIndex = nextIdx,
                    completedSets = emptyMap(),
                    setStatuses = emptyMap(),
                    enabledSets = calculateEnabledSets(routine, nextIdx, emptyMap()),
                    isFinished = isEmpty
                )
            }
        }
    }

    fun previousDay() {
        val state = _uiState.value
        if (state.setStatuses.values.any { it.isNotEmpty() }) return
        val routine = state.routine ?: return
        if (state.currentDayIndex > 0) {
            val prevIdx = state.currentDayIndex - 1
            val prevDay = routine.days.getOrNull(prevIdx)
            val isEmpty = prevDay == null || prevDay.exercises.isEmpty()
            _uiState.update {
                it.copy(
                    currentDayIndex = prevIdx,
                    completedSets = emptyMap(),
                    setStatuses = emptyMap(),
                    enabledSets = calculateEnabledSets(routine, prevIdx, emptyMap()),
                    isFinished = isEmpty
                )
            }
        }
    }

    fun startRestTimer(totalSeconds: Int = _uiState.value.restTimerTotal) {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                restTimerSeconds = totalSeconds,
                restTimerTotal = totalSeconds,
                isRestTimerRunning = true
            )
        }
        timerJob = viewModelScope.launch {
            val endTimeMillis = currentTimeMillis() + totalSeconds * 1000L
            var lastBeepedSecond = -1

            TimerNotificationManager.showTimerNotification("Descanso de Fuerza", totalSeconds, endTimeMillis)

            while (_uiState.value.restTimerSeconds > 0) {
                val now = currentTimeMillis()
                val remaining = (((endTimeMillis - now) + 999L) / 1000L).toInt().coerceAtLeast(0)

                if (remaining != _uiState.value.restTimerSeconds) {
                    _uiState.update {
                        it.copy(restTimerSeconds = remaining)
                    }
                    if (remaining in 1..3 && remaining != lastBeepedSecond) {
                        SoundPlayer.playSound(SoundType.COUNTDOWN)
                        lastBeepedSecond = remaining
                    }
                }
                if (remaining <= 0) {
                    break
                }
                delay(200L)
            }
            _uiState.update { it.copy(isRestTimerRunning = false) }
            SoundPlayer.playSound(SoundType.COMPLETION)
            TimerNotificationManager.showTimerCompletedNotification("Descanso de Fuerza")
        }
    }

    fun resetRestTimer() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(restTimerSeconds = 0, isRestTimerRunning = false)
        }
        TimerNotificationManager.cancelTimerNotification()
    }

    fun startTimedExercise(exerciseId: String) {
        val state = _uiState.value
        val routine = state.routine ?: return
        val currentDay = routine.days.getOrNull(state.currentDayIndex) ?: return
        val exercise = currentDay.exercises.find { it.id == exerciseId } ?: return

        resetRestTimer()
        timedExerciseJob?.cancel()

        val processedSets = state.setStatuses.mapValues { (_, setMap) -> setMap.keys }
        _uiState.update {
            it.copy(
                setStatuses = it.setStatuses + (exerciseId to emptyMap()),
                completedSets = it.completedSets + (exerciseId to emptySet()),
                enabledSets = calculateEnabledSets(routine, state.currentDayIndex, processedSets + (exerciseId to emptySet()))
            )
        }

        timedExerciseJob = viewModelScope.launch {
            for (set in exercise.sets) {
                _uiState.update {
                    it.copy(
                        activeTimedExerciseId = exerciseId,
                        activeTimedSetNumber = set.setNumber,
                        activeTimedSeconds = set.targetReps,
                        activeTimedTotal = set.targetReps,
                        isActiveTimedOnRest = false
                    )
                }

                val durationSeconds = set.targetReps
                var targetEndTimeMillis = currentTimeMillis() + durationSeconds * 1000L
                var lastBeepedSecond = -1

                TimerNotificationManager.showTimerNotification(
                    "Serie ${set.setNumber}: ${exercise.name}",
                    durationSeconds,
                    targetEndTimeMillis
                )

                while (currentTimeMillis() < targetEndTimeMillis) {
                    if (_uiState.value.isTimedExercisePaused) {
                        delay(200L)
                        targetEndTimeMillis += 200L
                        continue
                    }
                    val now = currentTimeMillis()
                    val remainingSeconds = (((targetEndTimeMillis - now) + 999L) / 1000L).toInt().coerceAtLeast(0)

                    if (remainingSeconds != _uiState.value.activeTimedSeconds) {
                        _uiState.update {
                            it.copy(activeTimedSeconds = remainingSeconds)
                        }
                        if (remainingSeconds in 1..3 && remainingSeconds != lastBeepedSecond) {
                            SoundPlayer.playSound(SoundType.COUNTDOWN)
                            lastBeepedSecond = remainingSeconds
                        }
                        if (remainingSeconds > 0) {
                            TimerNotificationManager.showTimerNotification(
                                "Serie ${set.setNumber}: ${exercise.name}",
                                remainingSeconds,
                                targetEndTimeMillis
                            )
                        }
                    }
                    delay(200L)
                }

                SoundPlayer.playSound(SoundType.COMPLETION)
                TimerNotificationManager.showTimerCompletedNotification("Serie ${set.setNumber}: ${exercise.name}")

                markSetStatus(exerciseId, set.setNumber, SetStatus.COMPLETED)
                if (_uiState.value.isFinished) {
                    break
                }

                if (set.setNumber < exercise.sets.size && exercise.restSeconds > 0) {
                    _uiState.update {
                        it.copy(
                            activeTimedSeconds = exercise.restSeconds,
                            activeTimedTotal = exercise.restSeconds,
                            isActiveTimedOnRest = true
                        )
                    }

                    val restDurationSeconds = exercise.restSeconds
                    var targetRestEndTimeMillis = currentTimeMillis() + restDurationSeconds * 1000L
                    var lastBeepedRestSecond = -1

                    TimerNotificationManager.showTimerNotification(
                        "Descanso: ${exercise.name}",
                        restDurationSeconds,
                        targetRestEndTimeMillis
                    )

                    while (currentTimeMillis() < targetRestEndTimeMillis) {
                        if (_uiState.value.isTimedExercisePaused) {
                            delay(200L)
                            targetRestEndTimeMillis += 200L
                            continue
                        }
                        val now = currentTimeMillis()
                        val remainingRestSeconds = (((targetRestEndTimeMillis - now) + 999L) / 1000L).toInt().coerceAtLeast(0)

                        if (remainingRestSeconds != _uiState.value.activeTimedSeconds) {
                            _uiState.update {
                                it.copy(activeTimedSeconds = remainingRestSeconds)
                            }
                            if (remainingRestSeconds in 1..3 && remainingRestSeconds != lastBeepedRestSecond) {
                                SoundPlayer.playSound(SoundType.COUNTDOWN)
                                lastBeepedRestSecond = remainingRestSeconds
                            }
                            if (remainingRestSeconds > 0) {
                                TimerNotificationManager.showTimerNotification(
                                    "Descanso: ${exercise.name}",
                                    remainingRestSeconds,
                                    targetRestEndTimeMillis
                                )
                            }
                        }
                        delay(200L)
                    }

                    SoundPlayer.playSound(SoundType.COMPLETION)
                    TimerNotificationManager.showTimerCompletedNotification("Descanso: ${exercise.name}")
                }
            }

            _uiState.update {
                it.copy(
                    activeTimedExerciseId = null,
                    activeTimedSetNumber = 0,
                    activeTimedSeconds = 0,
                    isActiveTimedOnRest = false,
                    isTimedExercisePaused = false
                )
            }
        }
    }

    fun pauseTimedExercise() {
        _uiState.update { it.copy(isTimedExercisePaused = true) }
        TimerNotificationManager.cancelTimerNotification()
    }

    fun resumeTimedExercise() {
        _uiState.update { it.copy(isTimedExercisePaused = false) }
    }

    fun stopTimedExercise() {
        timedExerciseJob?.cancel()
        _uiState.update {
            it.copy(
                activeTimedExerciseId = null,
                activeTimedSetNumber = 0,
                activeTimedSeconds = 0,
                isActiveTimedOnRest = false,
                isTimedExercisePaused = false
            )
        }
        TimerNotificationManager.cancelTimerNotification()
    }

    fun skipTimedExercise(exerciseId: String) {
        val state = _uiState.value
        val routine = state.routine ?: return
        val currentDay = routine.days.getOrNull(state.currentDayIndex) ?: return
        val exercise = currentDay.exercises.find { it.id == exerciseId } ?: return

        if (state.activeTimedExerciseId == exerciseId) {
            timedExerciseJob?.cancel()
            TimerNotificationManager.cancelTimerNotification()
        }

        val currentExerciseStatuses = state.setStatuses[exerciseId] ?: emptyMap()
        var updatedExerciseStatuses = currentExerciseStatuses
        exercise.sets.forEach { set ->
            updatedExerciseStatuses = updatedExerciseStatuses + (set.setNumber to SetStatus.SKIPPED)
        }
        val newSetStatuses = state.setStatuses + (exerciseId to updatedExerciseStatuses)

        val newCompletedSets = newSetStatuses.mapValues { (_, setMap) ->
            setMap.filterValues { it == SetStatus.COMPLETED }.keys
        }

        val processedSets = newSetStatuses.mapValues { (_, setMap) -> setMap.keys }
        val isFinished = checkWorkoutCompletion(routine, state.currentDayIndex, processedSets)

        _uiState.update {
            it.copy(
                activeTimedExerciseId = if (it.activeTimedExerciseId == exerciseId) null else it.activeTimedExerciseId,
                activeTimedSetNumber = if (it.activeTimedExerciseId == exerciseId) 0 else it.activeTimedSetNumber,
                activeTimedSeconds = if (it.activeTimedExerciseId == exerciseId) 0 else it.activeTimedSeconds,
                isActiveTimedOnRest = if (it.activeTimedExerciseId == exerciseId) false else it.isActiveTimedOnRest,
                isTimedExercisePaused = if (it.activeTimedExerciseId == exerciseId) false else it.isTimedExercisePaused,
                setStatuses = newSetStatuses,
                completedSets = newCompletedSets,
                enabledSets = calculateEnabledSets(routine, state.currentDayIndex, processedSets),
                isFinished = isFinished
            )
        }

        if (isFinished) {
            val totalExercises = currentDay.exercises.size
            val totalSets = currentDay.exercises.sumOf { it.sets.size }
            val setsPerMuscle = currentDay.exercises
                .filter { ex ->
                    ex.sets.any { set ->
                        val currentStatus = newSetStatuses[ex.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
                        currentStatus != SetStatus.SKIPPED
                    }
                }
                .groupBy { it.muscleGroup }
                .mapValues { (_, exercises) ->
                    exercises.sumOf { ex ->
                        ex.sets.count { set ->
                            val currentStatus = newSetStatuses[ex.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
                            currentStatus != SetStatus.SKIPPED
                        }
                    }
                }

            val allSetDetails = mutableListOf<com.example.gym.domain.model.SetDetail>()
            var exercisesCompletedCount = 0
            var completedSetsCount = 0

            for (ex in currentDay.exercises) {
                var allSkipped = true
                for (set in ex.sets) {
                    val currentStatus = newSetStatuses[ex.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
                    allSetDetails.add(
                        com.example.gym.domain.model.SetDetail(
                            exerciseId = ex.id,
                            exerciseName = ex.name,
                            setNumber = set.setNumber,
                            status = currentStatus
                        )
                    )
                    if (currentStatus != SetStatus.SKIPPED) {
                        allSkipped = false
                    }
                    if (currentStatus == SetStatus.COMPLETED) {
                        completedSetsCount++
                    }
                }
                if (!allSkipped) {
                    exercisesCompletedCount++
                }
            }

            val durationMin = if (startTimeMillis > 0L) {
                ((currentTimeMillis() - startTimeMillis) / 60000L).toInt().coerceAtLeast(1)
            } else {
                45
            }
            startTimeMillis = 0L

            val session = WorkoutSession(
                id = "ws-${currentTimeMillis()}",
                routineId = routine.id,
                routineName = routine.name,
                type = RoutineType.STRENGTH,
                date = currentTimeMillis(),
                durationMinutes = durationMin,
                exercisesCompleted = exercisesCompletedCount,
                totalExercises = totalExercises,
                setsCompleted = completedSetsCount,
                totalSets = totalSets,
                notes = "Completado: ${currentDay.name}",
                muscleSetCounts = setsPerMuscle,
                setDetails = allSetDetails
            )
            viewModelScope.launch {
                workoutRepository.saveWorkoutSession(session)
            }
        }
    }


    private fun calculateEnabledSets(
        routine: Routine?,
        currentDayIndex: Int,
        processedSets: Map<String, Set<Int>>
    ): Map<String, Set<Int>> {
        val currentDay = routine?.days?.getOrNull(currentDayIndex) ?: return emptyMap()
        val chronoSets = getChronologicalSets(currentDay.exercises)
        val enabledMap = mutableMapOf<String, MutableSet<Int>>()

        var firstUncompletedIndex = -1
        for (i in chronoSets.indices) {
            val ref = chronoSets[i]
            val isProcessed = processedSets[ref.exerciseId]?.contains(ref.setNumber) == true
            if (isProcessed) {
                enabledMap.getOrPut(ref.exerciseId) { mutableSetOf() }.add(ref.setNumber)
            } else if (firstUncompletedIndex == -1) {
                firstUncompletedIndex = i
            }
        }

        if (firstUncompletedIndex != -1) {
            val firstUncompleted = chronoSets[firstUncompletedIndex]
            enabledMap.getOrPut(firstUncompleted.exerciseId) { mutableSetOf() }.add(firstUncompleted.setNumber)
        }

        return enabledMap
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        loadJob?.cancel()
        timedExerciseJob?.cancel()
        TimerNotificationManager.cancelTimerNotification()
    }
}

data class ExerciseSetRef(
    val exerciseId: String,
    val setNumber: Int
)

fun getChronologicalSets(exercises: List<Exercise>): List<ExerciseSetRef> {
    val list = mutableListOf<ExerciseSetRef>()
    var i = 0
    while (i < exercises.size) {
        val ex = exercises[i]
        val groupId = ex.supersetGroupId
        if (groupId != null) {
            val group = mutableListOf<Exercise>()
            var j = i
            while (j < exercises.size && exercises[j].supersetGroupId == groupId) {
                group.add(exercises[j])
                j++
            }
            val maxSets = group.maxOfOrNull { it.sets.size } ?: 0
            for (setNum in 1..maxSets) {
                for (groupEx in group) {
                    if (setNum <= groupEx.sets.size) {
                        list.add(ExerciseSetRef(groupEx.id, setNum))
                    }
                }
            }
            i = j
        } else {
            for (set in ex.sets) {
                list.add(ExerciseSetRef(ex.id, set.setNumber))
            }
            i++
        }
    }
    return list
}
