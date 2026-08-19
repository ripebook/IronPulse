package com.example.gym.domain.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

const val ACTIVE_WORKOUT_SCHEMA_VERSION = 1

@Serializable
sealed class ActiveWorkoutSnapshot {
    abstract val schemaVersion: Int
    abstract val sessionId: String
    abstract val startedAtMillis: Long
    abstract val updatedAtMillis: Long
    abstract val completedAtMillis: Long?
    abstract val accumulatedPausedMillis: Long
    abstract val pausedAtMillis: Long?
    abstract val timerState: TimerState?
    abstract val routineId: String
    abstract val routineName: String
}

@Serializable
@SerialName("strength")
data class StrengthWorkoutSnapshot(
    override val schemaVersion: Int = ACTIVE_WORKOUT_SCHEMA_VERSION,
    override val sessionId: String,
    override val startedAtMillis: Long,
    override val updatedAtMillis: Long,
    override val completedAtMillis: Long? = null,
    override val accumulatedPausedMillis: Long = 0L,
    override val pausedAtMillis: Long? = null,
    override val timerState: TimerState? = null,
    override val routineId: String,
    override val routineName: String,
    val routine: Routine,
    val dayId: String,
    val dayIndex: Int,
    val setStatuses: Map<String, Map<Int, SetStatus>> = emptyMap()
) : ActiveWorkoutSnapshot()

@Serializable
@SerialName("cardio")
data class CardioWorkoutSnapshot(
    override val schemaVersion: Int = ACTIVE_WORKOUT_SCHEMA_VERSION,
    override val sessionId: String,
    override val startedAtMillis: Long,
    override val updatedAtMillis: Long,
    override val completedAtMillis: Long? = null,
    override val accumulatedPausedMillis: Long = 0L,
    override val pausedAtMillis: Long? = null,
    override val timerState: TimerState? = null,
    override val routineId: String,
    override val routineName: String,
    val routine: CardioRoutine
) : ActiveWorkoutSnapshot()

fun ActiveWorkoutSnapshot.withTimer(timerState: TimerState?, nowMillis: Long): ActiveWorkoutSnapshot = when (this) {
    is StrengthWorkoutSnapshot -> copy(timerState = timerState, updatedAtMillis = nowMillis)
    is CardioWorkoutSnapshot -> copy(timerState = timerState, updatedAtMillis = nowMillis)
}

fun ActiveWorkoutSnapshot.withCompletionTime(completedAtMillis: Long): ActiveWorkoutSnapshot = when (this) {
    is StrengthWorkoutSnapshot -> copy(
        completedAtMillis = this.completedAtMillis ?: completedAtMillis,
        updatedAtMillis = if (this.completedAtMillis == null) completedAtMillis else updatedAtMillis
    )
    is CardioWorkoutSnapshot -> copy(
        completedAtMillis = this.completedAtMillis ?: completedAtMillis,
        updatedAtMillis = if (this.completedAtMillis == null) completedAtMillis else updatedAtMillis
    )
}

fun ActiveWorkoutSnapshot.withWorkoutPaused(paused: Boolean, nowMillis: Long): ActiveWorkoutSnapshot = when (this) {
    is StrengthWorkoutSnapshot -> {
        val additionalPause = if (!paused && pausedAtMillis != null) nowMillis - pausedAtMillis else 0L
        copy(
            pausedAtMillis = if (paused) pausedAtMillis ?: nowMillis else null,
            accumulatedPausedMillis = accumulatedPausedMillis + additionalPause.coerceAtLeast(0L),
            updatedAtMillis = nowMillis
        )
    }
    is CardioWorkoutSnapshot -> {
        val additionalPause = if (!paused && pausedAtMillis != null) nowMillis - pausedAtMillis else 0L
        copy(
            pausedAtMillis = if (paused) pausedAtMillis ?: nowMillis else null,
            accumulatedPausedMillis = accumulatedPausedMillis + additionalPause.coerceAtLeast(0L),
            updatedAtMillis = nowMillis
        )
    }
}

fun ActiveWorkoutSnapshot.elapsedWorkoutMillis(nowMillis: Long): Long {
    val activePause = pausedAtMillis?.let { nowMillis - it } ?: 0L
    return (nowMillis - startedAtMillis - accumulatedPausedMillis - activePause).coerceAtLeast(0L)
}

fun ActiveWorkoutSnapshot.withCompletionDispatched(nowMillis: Long): ActiveWorkoutSnapshot {
    val timer = timerState ?: return this
    return withTimer(timer.copy(completionDispatched = true), nowMillis)
}

fun ActiveWorkoutSnapshot.applyTimerProgress(previous: TimerState, current: TimerState, nowMillis: Long): ActiveWorkoutSnapshot {
    if (this !is StrengthWorkoutSnapshot) return withTimer(current, nowMillis)
    val newlyCompleted = current.completedPhaseIds - previous.completedPhaseIds
    if (newlyCompleted.isEmpty()) return copy(timerState = current, updatedAtMillis = nowMillis)
    var statuses = setStatuses
    current.sequence.phases
        .filter { it.id in newlyCompleted && it.type == TimerPhaseType.TIMED_SET }
        .forEach { phase ->
            val exerciseId = phase.exerciseId ?: return@forEach
            val setNumber = phase.setNumber ?: return@forEach
            val exerciseStatuses = statuses[exerciseId].orEmpty() + (setNumber to SetStatus.COMPLETED)
            statuses = statuses + (exerciseId to exerciseStatuses)
        }
    return copy(timerState = current, setStatuses = statuses, updatedAtMillis = nowMillis)
}

fun ActiveWorkoutSnapshot.isEntireWorkoutProcessed(): Boolean = when (this) {
    is StrengthWorkoutSnapshot -> {
        val day = routine.days.getOrNull(dayIndex)
        day != null && day.exercises.isNotEmpty() && day.exercises.all { exercise ->
            exercise.sets.all { set -> setStatuses[exercise.id]?.containsKey(set.setNumber) == true }
        }
    }
    is CardioWorkoutSnapshot -> timerState?.status == TimerStatus.COMPLETED
}
