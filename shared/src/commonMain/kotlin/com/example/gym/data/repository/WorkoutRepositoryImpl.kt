package com.example.gym.data.repository

import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.toStartOfDayMillis
import com.example.gym.core.util.getStringData
import com.example.gym.core.util.removeStringDataAtomically
import com.example.gym.core.util.saveStringData
import com.example.gym.core.util.saveStringDataAtomically
import com.example.gym.domain.model.UserProgress
import com.example.gym.domain.model.WorkoutSession
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.repository.RepositoryError
import com.example.gym.domain.repository.RepositoryErrorCode
import com.example.gym.domain.repository.RepositoryResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import kotlinx.serialization.builtins.ListSerializer

class WorkoutRepositoryImpl : WorkoutRepository {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }
    private val sessions = MutableStateFlow<List<WorkoutSession>>(emptyList())
    private val userName = MutableStateFlow(getStringData("user_name") ?: "Atleta")
    private val showBodyHighlight = MutableStateFlow(getStringData("show_body_highlight") != "false")
    private val appLanguage = MutableStateFlow(getStringData("app_language") ?: "es")
    private val lastError = MutableStateFlow<RepositoryError?>(null)

    init {
        loadFromPrefs()
    }

    private fun loadFromPrefs() {
        val jsonStr = getStringData("saved_workout_sessions")
        if (jsonStr != null) {
            try {
                val list = json.decodeFromString(ListSerializer(WorkoutSession.serializer()), jsonStr)
                sessions.value = list
            } catch (e: Exception) {
                reportError<Unit>(RepositoryErrorCode.INVALID_DATA, e.message ?: "Invalid workout history")
                saveStringDataAtomically("saved_workout_sessions_corrupt", jsonStr)
                removeStringDataAtomically("saved_workout_sessions")
            }
        }
        userName.value = getStringData("user_name") ?: "Atleta"
        appLanguage.value = getStringData("app_language") ?: "es"
    }

    private fun saveToPrefs(value: List<WorkoutSession>): RepositoryResult<Unit> {
        return try {
            val jsonStr = json.encodeToString(ListSerializer(WorkoutSession.serializer()), value)
            if (saveStringDataAtomically("saved_workout_sessions", jsonStr)) {
                lastError.value = null
                RepositoryResult.Success(Unit)
            } else {
                reportError(RepositoryErrorCode.PERSISTENCE_FAILED, "Unable to persist workout history")
            }
        } catch (e: Exception) {
            reportError(RepositoryErrorCode.SERIALIZATION_FAILED, e.message ?: "Unable to serialize workout history")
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

    override fun getLastError(): Flow<RepositoryError?> = lastError

    override suspend fun saveWorkoutSession(session: WorkoutSession): RepositoryResult<Unit> {
        val previous = sessions.value
        val stableId = session.stableSessionId
        val updated = previous.filterNot { it.stableSessionId == stableId } + session
        return when (val result = saveToPrefs(updated)) {
            is RepositoryResult.Success -> {
                sessions.value = updated
                result
            }
            is RepositoryResult.Failure -> result
        }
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
        if (saveToPrefs(emptyList()) is RepositoryResult.Success) {
            sessions.value = emptyList()
        }
    }

    private fun <T> reportError(code: RepositoryErrorCode, message: String): RepositoryResult<T> {
        val error = RepositoryError(code, message)
        lastError.value = error
        println("IronPulse workout repository error [$code]: $message")
        return RepositoryResult.Failure(error)
    }
}
