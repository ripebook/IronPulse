package com.example.gym.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class LocalizedTimerText(
    val spanish: String,
    val english: String
) {
    fun resolve(language: String): String = if (language == "en") english else spanish
}

@Serializable
enum class TimerPhaseType {
    STRENGTH_REST,
    TIMED_SET,
    TIMED_REST,
    CARDIO_WARMUP,
    CARDIO_WORK,
    CARDIO_REST,
    CARDIO_COOLDOWN
}

@Serializable
data class TimerPhase(
    val id: String,
    val title: LocalizedTimerText,
    val durationSeconds: Int,
    val type: TimerPhaseType,
    val exerciseId: String? = null,
    val setNumber: Int? = null,
    val cardioExerciseIndex: Int? = null
)

@Serializable
data class TimerSequence(
    val id: String,
    val sessionId: String,
    val phases: List<TimerPhase>
)

@Serializable
enum class TimerStatus {
    RUNNING,
    PAUSED,
    COMPLETED,
    CANCELLED
}

@Serializable
data class TimerState(
    val sequence: TimerSequence,
    val phaseIndex: Int,
    val status: TimerStatus,
    val phaseStartedAtMillis: Long,
    val deadlineMillis: Long,
    val pausedRemainingMillis: Long = 0L,
    val currentPhaseTotalSeconds: Int,
    val completedPhaseIds: Set<String> = emptySet(),
    val skippedPhaseIds: Set<String> = emptySet(),
    val completionDispatched: Boolean = false
) {
    val currentPhase: TimerPhase?
        get() = sequence.phases.getOrNull(phaseIndex)

    fun remainingMillis(nowMillis: Long): Long = when (status) {
        TimerStatus.RUNNING -> (deadlineMillis - nowMillis).coerceAtLeast(0L)
        TimerStatus.PAUSED -> pausedRemainingMillis.coerceAtLeast(0L)
        TimerStatus.COMPLETED, TimerStatus.CANCELLED -> 0L
    }

    fun remainingSeconds(nowMillis: Long): Int =
        ((remainingMillis(nowMillis) + 999L) / 1000L).toInt()
}

sealed interface TimerAction {
    data object Tick : TimerAction
    data object Pause : TimerAction
    data object Resume : TimerAction
    data class AddTime(val seconds: Int) : TimerAction
    data object SkipPhase : TimerAction
    data object Cancel : TimerAction
}

object WorkoutTimerReducer {
    fun start(sequence: TimerSequence, nowMillis: Long): TimerState {
        require(sequence.phases.isNotEmpty())
        require(sequence.phases.all { it.durationSeconds > 0 })
        val first = sequence.phases.first()
        return TimerState(
            sequence = sequence,
            phaseIndex = 0,
            status = TimerStatus.RUNNING,
            phaseStartedAtMillis = nowMillis,
            deadlineMillis = nowMillis + first.durationSeconds * 1000L,
            currentPhaseTotalSeconds = first.durationSeconds
        )
    }

    fun reduce(state: TimerState, action: TimerAction, nowMillis: Long): TimerState {
        val reconciled = reconcile(state, nowMillis)
        return when (action) {
            TimerAction.Tick -> reconciled
            TimerAction.Pause -> pause(reconciled, nowMillis)
            TimerAction.Resume -> resume(reconciled, nowMillis)
            is TimerAction.AddTime -> addTime(reconciled, action.seconds)
            TimerAction.SkipPhase -> skip(reconciled, nowMillis)
            TimerAction.Cancel -> reconciled.copy(
                status = TimerStatus.CANCELLED,
                deadlineMillis = 0L,
                pausedRemainingMillis = 0L
            )
        }
    }

    fun reconcile(state: TimerState, nowMillis: Long): TimerState {
        if (state.status != TimerStatus.RUNNING || state.currentPhase == null) return state
        var updated = state
        while (updated.status == TimerStatus.RUNNING && nowMillis >= updated.deadlineMillis) {
            val phase = updated.currentPhase ?: break
            updated = advance(
                state = updated.copy(completedPhaseIds = updated.completedPhaseIds + phase.id),
                nextPhaseStartMillis = updated.deadlineMillis
            )
        }
        return updated
    }

    private fun pause(state: TimerState, nowMillis: Long): TimerState {
        if (state.status != TimerStatus.RUNNING) return state
        return state.copy(
            status = TimerStatus.PAUSED,
            pausedRemainingMillis = state.remainingMillis(nowMillis),
            deadlineMillis = 0L
        )
    }

    private fun resume(state: TimerState, nowMillis: Long): TimerState {
        if (state.status != TimerStatus.PAUSED) return state
        val remaining = state.pausedRemainingMillis.coerceAtLeast(1L)
        return state.copy(
            status = TimerStatus.RUNNING,
            phaseStartedAtMillis = nowMillis,
            deadlineMillis = nowMillis + remaining,
            pausedRemainingMillis = 0L
        )
    }

    private fun addTime(state: TimerState, seconds: Int): TimerState {
        if (seconds <= 0 || state.status !in setOf(TimerStatus.RUNNING, TimerStatus.PAUSED)) return state
        val millis = seconds * 1000L
        return if (state.status == TimerStatus.RUNNING) {
            state.copy(
                deadlineMillis = state.deadlineMillis + millis,
                currentPhaseTotalSeconds = state.currentPhaseTotalSeconds + seconds
            )
        } else {
            state.copy(
                pausedRemainingMillis = state.pausedRemainingMillis + millis,
                currentPhaseTotalSeconds = state.currentPhaseTotalSeconds + seconds
            )
        }
    }

    private fun skip(state: TimerState, nowMillis: Long): TimerState {
        if (state.status !in setOf(TimerStatus.RUNNING, TimerStatus.PAUSED)) return state
        val phase = state.currentPhase ?: return state
        return advance(
            state = state.copy(skippedPhaseIds = state.skippedPhaseIds + phase.id),
            nextPhaseStartMillis = nowMillis
        )
    }

    private fun advance(state: TimerState, nextPhaseStartMillis: Long): TimerState {
        val nextIndex = state.phaseIndex + 1
        val next = state.sequence.phases.getOrNull(nextIndex)
        if (next == null) {
            return state.copy(
                phaseIndex = state.sequence.phases.size,
                status = TimerStatus.COMPLETED,
                phaseStartedAtMillis = nextPhaseStartMillis,
                deadlineMillis = 0L,
                pausedRemainingMillis = 0L,
                currentPhaseTotalSeconds = 0
            )
        }
        return state.copy(
            phaseIndex = nextIndex,
            status = TimerStatus.RUNNING,
            phaseStartedAtMillis = nextPhaseStartMillis,
            deadlineMillis = nextPhaseStartMillis + next.durationSeconds * 1000L,
            pausedRemainingMillis = 0L,
            currentPhaseTotalSeconds = next.durationSeconds
        )
    }
}
