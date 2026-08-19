package com.example.gym.domain.timer

import com.example.gym.core.util.GymContextInitProvider
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.domain.model.TimerAction
import com.example.gym.domain.model.TimerSequence
import com.example.gym.domain.model.TimerState
import com.example.gym.domain.model.TimerStatus
import com.example.gym.domain.model.WorkoutTimerReducer
import com.example.gym.domain.model.applyTimerProgress
import com.example.gym.domain.model.withTimer
import com.example.gym.domain.model.withWorkoutPaused
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.core.util.WorkoutTimerService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

actual class PlatformWorkoutTimerController actual constructor(
    private val activeWorkoutRepository: ActiveWorkoutRepository,
    workoutRepository: WorkoutRepository
) : WorkoutTimerController {
    override val state: Flow<TimerState?> = activeWorkoutRepository.observe().map { it?.timerState }

    override suspend fun startSequence(
        sessionId: String,
        sequence: TimerSequence
    ): RepositoryResult<Unit> {
        val now = currentTimeMillis()
        val result = activeWorkoutRepository.update(sessionId) {
            it.withTimer(WorkoutTimerReducer.start(sequence, now), now)
                .withWorkoutPaused(false, now)
        }
        return finishMutation(result, sessionId)
    }

    override suspend fun pause(sessionId: String): RepositoryResult<Unit> =
        mutate(sessionId, TimerAction.Pause)

    override suspend fun resume(sessionId: String): RepositoryResult<Unit> =
        mutate(sessionId, TimerAction.Resume)

    override suspend fun addTime(sessionId: String, seconds: Int): RepositoryResult<Unit> =
        mutate(sessionId, TimerAction.AddTime(seconds))

    override suspend fun skipPhase(sessionId: String): RepositoryResult<Unit> =
        mutate(sessionId, TimerAction.SkipPhase)

    override suspend fun cancel(sessionId: String): RepositoryResult<Unit> {
        val now = currentTimeMillis()
        val result = activeWorkoutRepository.update(sessionId) {
            it.withTimer(null, now).withWorkoutPaused(false, now)
        }
        WorkoutTimerService.stop(GymContextInitProvider.appContext)
        return result.toUnitResult()
    }

    override fun restore(sessionId: String) {
        val snapshot = activeWorkoutRepository.observe().value
        if (snapshot?.sessionId == sessionId && snapshot.timerState != null) {
            WorkoutTimerService.ensureRunning(GymContextInitProvider.appContext)
        }
    }

    private suspend fun mutate(
        sessionId: String,
        action: TimerAction
    ): RepositoryResult<Unit> {
        val now = currentTimeMillis()
        val result = activeWorkoutRepository.update(sessionId) { snapshot ->
            val previous = snapshot.timerState ?: return@update snapshot
            val current = WorkoutTimerReducer.reduce(previous, action, now)
            snapshot.applyTimerProgress(previous, current, now)
                .withWorkoutPaused(current.status == TimerStatus.PAUSED, now)
        }
        return finishMutation(result, sessionId)
    }

    private fun finishMutation(
        result: RepositoryResult<com.example.gym.domain.model.ActiveWorkoutSnapshot>,
        sessionId: String
    ): RepositoryResult<Unit> {
        if (result is RepositoryResult.Success) {
            WorkoutTimerService.ensureRunning(GymContextInitProvider.appContext)
        }
        return result.toUnitResult()
    }
}

private fun <T> RepositoryResult<T>.toUnitResult(): RepositoryResult<Unit> = when (this) {
    is RepositoryResult.Success -> RepositoryResult.Success(Unit)
    is RepositoryResult.Failure -> this
}
