package com.example.gym.domain.timer

import com.example.gym.core.util.SoundPlayer
import com.example.gym.core.util.SoundType
import com.example.gym.core.util.TimerNotificationManager
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.getStringData
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.domain.model.TimerAction
import com.example.gym.domain.model.TimerSequence
import com.example.gym.domain.model.TimerState
import com.example.gym.domain.model.TimerStatus
import com.example.gym.domain.model.WorkoutTimerReducer
import com.example.gym.domain.model.applyTimerProgress
import com.example.gym.domain.model.isEntireWorkoutProcessed
import com.example.gym.domain.model.withTimer
import com.example.gym.domain.model.withWorkoutPaused
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryResult
import com.example.gym.domain.repository.WorkoutRepository
import com.example.gym.domain.usecase.WorkoutCompletionCoordinator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

actual class PlatformWorkoutTimerController actual constructor(
    private val activeWorkoutRepository: ActiveWorkoutRepository,
    workoutRepository: WorkoutRepository
) : WorkoutTimerController {
    override val state: Flow<TimerState?> = activeWorkoutRepository.observe().map { it?.timerState }
    private val completionCoordinator = WorkoutCompletionCoordinator(activeWorkoutRepository, workoutRepository)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var ticker: Job? = null

    override suspend fun startSequence(
        sessionId: String,
        sequence: TimerSequence
    ): RepositoryResult<Unit> {
        val now = currentTimeMillis()
        val result = activeWorkoutRepository.update(sessionId) {
            it.withTimer(WorkoutTimerReducer.start(sequence, now), now)
                .withWorkoutPaused(false, now)
        }
        if (result is RepositoryResult.Success) {
            schedule(result.value.timerState)
            startTicker()
        }
        return result.toUnitResult()
    }

    override suspend fun pause(sessionId: String): RepositoryResult<Unit> {
        val result = mutate(sessionId, TimerAction.Pause)
        TimerNotificationManager.cancelTimerNotification()
        return result
    }

    override suspend fun resume(sessionId: String): RepositoryResult<Unit> {
        val result = mutate(sessionId, TimerAction.Resume)
        val snapshot = activeWorkoutRepository.observe().value
        schedule(snapshot?.timerState)
        startTicker()
        return result
    }

    override suspend fun addTime(sessionId: String, seconds: Int): RepositoryResult<Unit> {
        val result = mutate(sessionId, TimerAction.AddTime(seconds))
        schedule(activeWorkoutRepository.observe().value?.timerState)
        return result
    }

    override suspend fun skipPhase(sessionId: String): RepositoryResult<Unit> {
        val result = mutate(sessionId, TimerAction.SkipPhase)
        schedule(activeWorkoutRepository.observe().value?.timerState)
        return result
    }

    override suspend fun cancel(sessionId: String): RepositoryResult<Unit> {
        ticker?.cancel()
        TimerNotificationManager.cancelTimerNotification()
        val now = currentTimeMillis()
        return activeWorkoutRepository.update(sessionId) {
            it.withTimer(null, now).withWorkoutPaused(false, now)
        }.toUnitResult()
    }

    override fun restore(sessionId: String) {
        val snapshot = activeWorkoutRepository.observe().value
        if (snapshot?.sessionId == sessionId && snapshot.timerState != null) {
            schedule(snapshot.timerState)
            startTicker()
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
        if (result is RepositoryResult.Success) handleCompletedState(result.value)
        return result.toUnitResult()
    }

    private fun startTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                val snapshot = activeWorkoutRepository.observe().value ?: break
                val previous = snapshot.timerState ?: break
                if (previous.status != TimerStatus.RUNNING) break
                val now = currentTimeMillis()
                val current = WorkoutTimerReducer.reduce(previous, TimerAction.Tick, now)
                if (current != previous) {
                    val result = activeWorkoutRepository.update(snapshot.sessionId) {
                        it.applyTimerProgress(previous, current, now)
                    }
                    if (result is RepositoryResult.Success) {
                        if (current.completedPhaseIds != previous.completedPhaseIds) {
                            SoundPlayer.playSound(SoundType.COMPLETION)
                        }
                        schedule(current)
                        handleCompletedState(result.value)
                    }
                }
                delay(1_000L)
            }
        }
    }

    private suspend fun handleCompletedState(snapshot: ActiveWorkoutSnapshot) {
        val timer = snapshot.timerState ?: return
        if (timer.status != TimerStatus.COMPLETED) return
        TimerNotificationManager.cancelTimerNotification()
        if (snapshot.isEntireWorkoutProcessed()) {
            completionCoordinator.complete(snapshot)
        } else {
            activeWorkoutRepository.update(snapshot.sessionId) {
                it.withTimer(null, currentTimeMillis())
            }
        }
    }

    private fun schedule(timer: TimerState?) {
        if (timer?.status != TimerStatus.RUNNING) return
        val phase = timer.currentPhase ?: return
        val language = getStringData("app_language") ?: "es"
        TimerNotificationManager.showTimerNotification(
            phase.title.resolve(language),
            timer.remainingSeconds(currentTimeMillis()),
            timer.deadlineMillis
        )
    }
}

private fun <T> RepositoryResult<T>.toUnitResult(): RepositoryResult<Unit> = when (this) {
    is RepositoryResult.Success -> RepositoryResult.Success(Unit)
    is RepositoryResult.Failure -> this
}
