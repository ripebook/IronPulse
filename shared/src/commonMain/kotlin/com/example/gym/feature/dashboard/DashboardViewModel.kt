package com.example.gym.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineType
import com.example.gym.domain.model.UserProgress
import com.example.gym.domain.model.MuscleGroup
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.timer.WorkoutTimerController
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.core.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val motivationalQuotes = listOf(
    "El dolor que sientes hoy será la fuerza que sentirás mañana." to "Today's effort becomes tomorrow's strength.",
    "No cuentes los días, haz que los días cuenten." to "Do not count the days; make the days count.",
    "Tu único límite eres tú mismo." to "Your only limit is the one you accept.",
    "El éxito no se da, se persigue." to "Success is pursued, not given.",
    "Cada repetición cuenta. Cada serie importa." to "Every repetition counts. Every set matters.",
    "Sé más fuerte que tus excusas." to "Be stronger than your excuses.",
    "La disciplina es el puente entre metas y logros." to "Discipline connects goals with results.",
    "Hoy es un buen día para ser mejor que ayer." to "Today is a good day to improve on yesterday."
)

enum class MuscleRecoveryStatus {
    FATIGUED,
    RECOVERING,
    RECOVERED
}

data class DashboardUiState(
    val userName: String = "Atleta",
    val motivationalQuote: String = "",
    val progress: UserProgress = UserProgress(),
    val strengthRoutines: List<Routine> = emptyList(),
    val cardioRoutines: List<CardioRoutine> = emptyList(),
    val muscleStatus: Map<MuscleGroup, MuscleRecoveryStatus> = emptyMap(),
    val plannedFocus: Set<MuscleGroup> = emptySet(),
    val isShowingRecovery: Boolean = false,
    val activeWorkout: ActiveWorkoutSnapshot? = null,
    val isLoading: Boolean = true
)

class DashboardViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository,
    private val activeWorkoutRepository: ActiveWorkoutRepository,
    private val timerController: WorkoutTimerController
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var strengthRoutines: List<Routine> = emptyList()
    private var workoutHistory: List<WorkoutSession> = emptyList()

    init {
        loadData()
    }

    private fun loadData() {
        val quote = motivationalQuotes.random()
        _uiState.update { it.copy(motivationalQuote = quote.first) }

        viewModelScope.launch {
            routineRepository.getRoutinesByType(RoutineType.STRENGTH).collect { routines ->
                strengthRoutines = routines
                _uiState.update { it.copy(strengthRoutines = routines) }
                updateHeatMap()
            }
        }

        viewModelScope.launch {
            routineRepository.getCardioRoutines().collect { routines ->
                _uiState.update { it.copy(cardioRoutines = routines) }
            }
        }

        viewModelScope.launch {
            workoutRepository.getWorkoutHistory().collect { history ->
                workoutHistory = history
                updateHeatMap()
            }
        }

        viewModelScope.launch {
            workoutRepository.getUserProgress().collect { progress ->
                _uiState.update { it.copy(progress = progress, isLoading = false) }
            }
        }

        viewModelScope.launch {
            workoutRepository.getUserName().collect { name ->
                _uiState.update { it.copy(userName = name) }
            }
        }
        viewModelScope.launch {
            workoutRepository.getAppLanguage().collect { language ->
                _uiState.update { state ->
                    val selected = motivationalQuotes.find { pair ->
                        pair.first == state.motivationalQuote || pair.second == state.motivationalQuote
                    } ?: quote
                    state.copy(motivationalQuote = if (language == "en") selected.second else selected.first)
                }
            }
        }
        viewModelScope.launch {
            activeWorkoutRepository.observe().collect { active ->
                _uiState.update { it.copy(activeWorkout = active) }
            }
        }
    }

    private fun getRecoveryHoursForMuscle(muscle: MuscleGroup): Int {
        return when (muscle) {
            MuscleGroup.BACK,
            MuscleGroup.QUADRICEPS,
            MuscleGroup.HAMSTRINGS,
            MuscleGroup.GLUTES -> 72

            MuscleGroup.CHEST,
            MuscleGroup.SHOULDERS,
            MuscleGroup.BICEPS,
            MuscleGroup.TRICEPS,
            MuscleGroup.CALVES -> 48

            MuscleGroup.ABS,
            MuscleGroup.FOREARMS -> 24
        }
    }

    private fun updateHeatMap() {
        val strengthSessions30Days = workoutHistory.filter {
            it.type == RoutineType.STRENGTH &&
            (currentTimeMillis() - it.date) <= 30L * 24 * 60 * 60 * 1000L
        }

        if (strengthSessions30Days.isNotEmpty()) {
            val statusMap = mutableMapOf<MuscleGroup, MuscleRecoveryStatus>()

            MuscleGroup.entries.forEach { muscle ->
                val latestSession = strengthSessions30Days.firstOrNull { session ->
                    if (session.muscleSetCounts.isNotEmpty()) {
                        (session.muscleSetCounts[muscle] ?: 0) > 0
                    } else {
                        val routine = strengthRoutines.find { it.id == session.routineId }
                        val day = routine?.days?.find { it.id == session.dayId }
                            ?: routine?.days?.firstOrNull()
                        day?.exercises?.any { it.muscleGroup == muscle } == true
                    }
                }

                if (latestSession != null) {
                    val elapsedHours = (currentTimeMillis() - latestSession.date) / (3600L * 1000f)
                    val recoveryHours = getRecoveryHoursForMuscle(muscle)
                    val status = when {
                        elapsedHours < 24f -> MuscleRecoveryStatus.FATIGUED
                        elapsedHours < recoveryHours.toFloat() -> MuscleRecoveryStatus.RECOVERING
                        else -> MuscleRecoveryStatus.RECOVERED
                    }
                    statusMap[muscle] = status
                } else {
                    statusMap[muscle] = MuscleRecoveryStatus.RECOVERED
                }
            }

            _uiState.update {
                it.copy(
                    muscleStatus = statusMap,
                    plannedFocus = emptySet(),
                    isShowingRecovery = true
                )
            }
        } else {
            val focusSet = mutableSetOf<MuscleGroup>()
            strengthRoutines.forEach { routine ->
                routine.days.forEach { day ->
                    day.exercises.forEach { ex ->
                        focusSet.add(ex.muscleGroup)
                    }
                }
            }

            _uiState.update {
                it.copy(
                    muscleStatus = emptyMap(),
                    plannedFocus = focusSet,
                    isShowingRecovery = false
                )
            }
        }
    }

    fun discardActiveWorkout() {
        val active = _uiState.value.activeWorkout ?: return
        viewModelScope.launch {
            timerController.cancel(active.sessionId)
            activeWorkoutRepository.discard(active.sessionId)
        }
    }
}
