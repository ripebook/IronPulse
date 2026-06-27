package com.example.gym.data.repository

import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.toStartOfDayMillis
import com.example.gym.core.util.getStringData
import com.example.gym.core.util.saveStringData
import com.example.gym.domain.model.UserProgress
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer

class WorkoutRepositoryImpl : WorkoutRepository {

    private val sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
    private val userName = MutableStateFlow(getStringData("user_name") ?: "Atleta")
    private val showBodyHighlight = MutableStateFlow(getStringData("show_body_highlight") != "false")
    private val appLanguage = MutableStateFlow(getStringData("app_language") ?: "es")

    init {
        loadFromPrefs()
    }

    private fun loadFromPrefs() {
        val jsonStr = getStringData("saved_workout_sessions")
        if (jsonStr != null) {
            try {
                val list = Json.decodeFromString(ListSerializer(WorkoutSession.serializer()), jsonStr)
                sessions.value = list
            } catch (e: Exception) {

            }
        }
        userName.value = getStringData("user_name") ?: "Atleta"
        appLanguage.value = getStringData("app_language") ?: "es"
    }

    private fun saveToPrefs() {
        try {
            val jsonStr = Json.encodeToString(ListSerializer(WorkoutSession.serializer()), sessions.value)
            saveStringData("saved_workout_sessions", jsonStr)
        } catch (e: Exception) {

        }
    }

    override fun getWorkoutHistory(): Flow<List<WorkoutSession>> = sessions.map { list ->
        list.sortedByDescending { it.date }
    }

    override fun getWorkoutsByDate(dateEpochMillis: Long): Flow<List<WorkoutSession>> {
        val targetDayStart = toStartOfDayMillis(dateEpochMillis)
        return sessions.map { list ->
            list.filter { toStartOfDayMillis(it.date) == targetDayStart }
        }
    }

    override fun getWorkoutDays(): Flow<Set<Long>> {
        return sessions.map { list ->
            list.map { toStartOfDayMillis(it.date) }.toSet()
        }
    }

    override fun getUserProgress(): Flow<UserProgress> {
        val dayMillis = 24 * 60 * 60 * 1000L
        val monthMillis = 30 * dayMillis

        return sessions.map { list ->
            val now = currentTimeMillis()
            val todayStart = toStartOfDayMillis(now)
            val startOfLimitDay = todayStart - 6 * dayMillis
            val thisWeek = list.count { toStartOfDayMillis(it.date) >= startOfLimitDay }
            val thisMonth = list.count { now - it.date < monthMillis }

            val sortedDayStarts = list.map { toStartOfDayMillis(it.date) }.distinct().sortedDescending()
            var streak = 0
            var activeToday = false
            if (sortedDayStarts.isNotEmpty()) {
                val latestWorkoutDay = sortedDayStarts[0]
                val yesterdayStart = toStartOfDayMillis(todayStart - 12 * 60 * 60 * 1000L)
                if (latestWorkoutDay == todayStart || latestWorkoutDay == yesterdayStart) {
                    streak = 1
                    activeToday = latestWorkoutDay == todayStart
                    var currentExpectedDay = toStartOfDayMillis(latestWorkoutDay - 12 * 60 * 60 * 1000L)
                    for (i in 1 until sortedDayStarts.size) {
                        if (sortedDayStarts[i] == currentExpectedDay) {
                            streak++
                            currentExpectedDay = toStartOfDayMillis(currentExpectedDay - 12 * 60 * 60 * 1000L)
                        } else {
                            break
                        }
                    }
                }
            }

            val favoriteRoutine = list.groupBy { it.routineName }
                .maxByOrNull { it.value.size }?.key

            UserProgress(
                totalWorkouts = list.size,
                currentStreak = streak,
                isStreakActiveToday = activeToday,
                thisWeekWorkouts = thisWeek,
                thisMonthWorkouts = thisMonth,
                favoriteRoutine = favoriteRoutine
            )
        }
    }

    override suspend fun saveWorkoutSession(session: WorkoutSession) {
        sessions.update { it + session }
        saveToPrefs()
    }

    override fun getUserName(): Flow<String> = userName

    override suspend fun updateUserName(name: String) {
        userName.value = name
        saveStringData("user_name", name)
    }

    override fun getShowBodyHighlight(): Flow<Boolean> = showBodyHighlight

    override suspend fun setShowBodyHighlight(enabled: Boolean) {
        showBodyHighlight.value = enabled
        saveStringData("show_body_highlight", enabled.toString())
    }

    override fun getAppLanguage(): Flow<String> = appLanguage

    override suspend fun updateAppLanguage(lang: String) {
        appLanguage.value = lang
        saveStringData("app_language", lang)
    }

    override suspend fun clearAllData() {
        sessions.value = emptyList()
        saveToPrefs()
    }
}
