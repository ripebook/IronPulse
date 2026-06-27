package com.example.gym.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.getYearAndMonth
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.repository.WorkoutRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CalendarUiState(
    val selectedDateMillis: Long? = null,
    val workoutDays: Set<Long> = emptySet(),
    val selectedWorkouts: List<WorkoutSession> = emptyList(),
    val workoutHistory: List<WorkoutSession> = emptyList(),
    val currentMonth: Int = 1,
    val currentYear: Int = 2026,
    val isLoading: Boolean = true
)

class CalendarViewModel(
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CalendarUiState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private var selectDateJob: Job? = null

    init {
        val today = currentTimeMillis()
        val (year, month) = getYearAndMonth(today)
        _uiState.update {
            it.copy(
                currentMonth = month,
                currentYear = year
            )
        }
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            workoutRepository.getWorkoutDays().collect { days ->
                _uiState.update { it.copy(workoutDays = days) }
            }
        }
        viewModelScope.launch {
            workoutRepository.getWorkoutHistory().collect { sessions ->
                _uiState.update { it.copy(workoutHistory = sessions, isLoading = false) }
            }
        }
    }

    fun selectDate(dateMillis: Long) {
        _uiState.update { it.copy(selectedDateMillis = dateMillis) }
        selectDateJob?.cancel()
        selectDateJob = viewModelScope.launch {
            workoutRepository.getWorkoutsByDate(dateMillis).collect { sessions ->
                _uiState.update { it.copy(selectedWorkouts = sessions) }
            }
        }
    }

    fun clearSelection() {
        selectDateJob?.cancel()
        _uiState.update { it.copy(selectedDateMillis = null, selectedWorkouts = emptyList()) }
    }

    fun nextMonth() {
        _uiState.update { state ->
            val nextM = if (state.currentMonth == 12) 1 else state.currentMonth + 1
            val nextY = if (state.currentMonth == 12) state.currentYear + 1 else state.currentYear
            state.copy(currentMonth = nextM, currentYear = nextY)
        }
    }

    fun previousMonth() {
        _uiState.update { state ->
            val prevM = if (state.currentMonth == 1) 12 else state.currentMonth - 1
            val prevY = if (state.currentMonth == 1) state.currentYear - 1 else state.currentYear
            state.copy(currentMonth = prevM, currentYear = prevY)
        }
    }
}
