package com.example.gym.domain.model

import com.example.gym.feature.strength.getChronologicalSets
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WorkoutTimerReducerTest {
    @Test
    fun advancesAcrossExpiredDeadlinesWithoutAccumulatingTickDelay() {
        val sequence = sequence(10, 5, 8)
        val initial = WorkoutTimerReducer.start(sequence, 1_000L)

        val recovered = WorkoutTimerReducer.reduce(initial, TimerAction.Tick, 17_000L)

        assertEquals(2, recovered.phaseIndex)
        assertEquals(setOf("phase-0", "phase-1"), recovered.completedPhaseIds)
        assertEquals(24_000L, recovered.deadlineMillis)
        assertEquals(7, recovered.remainingSeconds(17_000L))
    }

    @Test
    fun pauseResumeAndAddedTimeUseAStableRemainingDuration() {
        val initial = WorkoutTimerReducer.start(sequence(10), 0L)
        val paused = WorkoutTimerReducer.reduce(initial, TimerAction.Pause, 4_000L)
        val extended = WorkoutTimerReducer.reduce(paused, TimerAction.AddTime(5), 50_000L)
        val resumed = WorkoutTimerReducer.reduce(extended, TimerAction.Resume, 100_000L)

        assertEquals(TimerStatus.PAUSED, paused.status)
        assertEquals(6_000L, paused.pausedRemainingMillis)
        assertEquals(11_000L, extended.pausedRemainingMillis)
        assertEquals(111_000L, resumed.deadlineMillis)
        assertEquals(15, resumed.currentPhaseTotalSeconds)
    }

    @Test
    fun skipAndCompletionAreIdempotent() {
        val initial = WorkoutTimerReducer.start(sequence(4, 4), 0L)
        val skipped = WorkoutTimerReducer.reduce(initial, TimerAction.SkipPhase, 1_000L)
        val completed = WorkoutTimerReducer.reduce(skipped, TimerAction.Tick, 5_000L)
        val repeated = WorkoutTimerReducer.reduce(completed, TimerAction.Tick, 50_000L)

        assertEquals(setOf("phase-0"), skipped.skippedPhaseIds)
        assertEquals(setOf("phase-1"), completed.completedPhaseIds)
        assertEquals(TimerStatus.COMPLETED, completed.status)
        assertEquals(completed, repeated)
    }

    @Test
    fun completedTimedSetIsAppliedOnceToStrengthProgress() {
        val routine = strengthRoutine()
        val snapshot = StrengthWorkoutSnapshot(
            sessionId = "session",
            startedAtMillis = 0L,
            updatedAtMillis = 0L,
            routineId = routine.id,
            routineName = routine.name,
            routine = routine,
            dayId = "day",
            dayIndex = 0
        )
        val phase = TimerPhase(
            id = "timed-set",
            title = LocalizedTimerText("Serie", "Set"),
            durationSeconds = 5,
            type = TimerPhaseType.TIMED_SET,
            exerciseId = "exercise",
            setNumber = 1
        )
        val initial = WorkoutTimerReducer.start(TimerSequence("timer", "session", listOf(phase)), 0L)
        val completed = WorkoutTimerReducer.reduce(initial, TimerAction.Tick, 5_000L)

        val once = snapshot.applyTimerProgress(initial, completed, 5_000L) as StrengthWorkoutSnapshot
        val twice = once.applyTimerProgress(completed, completed, 6_000L) as StrengthWorkoutSnapshot

        assertEquals(SetStatus.COMPLETED, once.setStatuses["exercise"]?.get(1))
        assertEquals(once.setStatuses, twice.setStatuses)
        assertTrue(once.isEntireWorkoutProcessed())
    }

    @Test
    fun supersetsAdvanceOneRoundAtATime() {
        val exercises = listOf(
            Exercise(
                id = "a",
                name = "A",
                muscleGroup = MuscleGroup.CHEST,
                supersetGroupId = "group",
                sets = listOf(
                    ExerciseSet("a-1", 1, 10),
                    ExerciseSet("a-2", 2, 10)
                )
            ),
            Exercise(
                id = "b",
                name = "B",
                muscleGroup = MuscleGroup.BACK,
                supersetGroupId = "group",
                sets = listOf(
                    ExerciseSet("b-1", 1, 10),
                    ExerciseSet("b-2", 2, 10)
                )
            )
        )

        val order = getChronologicalSets(exercises).map { "${it.exerciseId}-${it.setNumber}" }

        assertEquals(listOf("a-1", "b-1", "a-2", "b-2"), order)
    }

    @Test
    fun workoutPauseAccountingDoesNotIncludePausedTime() {
        val routine = strengthRoutine()
        val snapshot = StrengthWorkoutSnapshot(
            sessionId = "session",
            startedAtMillis = 0L,
            updatedAtMillis = 0L,
            routineId = routine.id,
            routineName = routine.name,
            routine = routine,
            dayId = "day",
            dayIndex = 0
        )

        val resumed = snapshot
            .withWorkoutPaused(true, 1_000L)
            .withWorkoutPaused(false, 6_000L)

        assertEquals(6_000L, resumed.elapsedWorkoutMillis(11_000L))
    }

    @Test
    fun persistedCompletionTimeKeepsHistoryStableAcrossRetries() {
        val routine = strengthRoutine()
        val snapshot = StrengthWorkoutSnapshot(
            sessionId = "session",
            startedAtMillis = 0L,
            updatedAtMillis = 120_000L,
            completedAtMillis = 120_000L,
            routineId = routine.id,
            routineName = routine.name,
            routine = routine,
            dayId = "day",
            dayIndex = 0
        )

        val session = snapshot.toWorkoutSession(900_000L)

        assertEquals(120_000L, session.date)
        assertEquals(2, session.durationMinutes)
    }

    private fun sequence(vararg durations: Int): TimerSequence = TimerSequence(
        id = "sequence",
        sessionId = "session",
        phases = durations.mapIndexed { index, duration ->
            TimerPhase(
                id = "phase-$index",
                title = LocalizedTimerText("Fase", "Phase"),
                durationSeconds = duration,
                type = TimerPhaseType.CARDIO_WORK,
                cardioExerciseIndex = index
            )
        }
    )

    private fun strengthRoutine(): Routine = Routine(
        id = "routine",
        name = "Routine",
        type = RoutineType.STRENGTH,
        days = listOf(
            RoutineDay(
                id = "day",
                dayNumber = 1,
                exercises = listOf(
                    Exercise(
                        id = "exercise",
                        name = "Timed",
                        muscleGroup = MuscleGroup.ABS,
                        isTimed = true,
                        sets = listOf(ExerciseSet(id = "set", setNumber = 1, targetReps = 5))
                    )
                )
            )
        )
    )
}
