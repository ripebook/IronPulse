package com.example.gym.domain.model

object TimerSequenceFactory {
    fun strengthRest(sessionId: String, durationSeconds: Int): TimerSequence {
        val duration = durationSeconds.coerceAtLeast(1)
        return TimerSequence(
            id = "$sessionId-strength-rest",
            sessionId = sessionId,
            phases = listOf(
                TimerPhase(
                    id = "$sessionId-strength-rest-phase",
                    title = LocalizedTimerText("Descanso de fuerza", "Strength rest"),
                    durationSeconds = duration,
                    type = TimerPhaseType.STRENGTH_REST
                )
            )
        )
    }

    fun timedExercise(
        sessionId: String,
        exercise: Exercise,
        processedSetNumbers: Set<Int>
    ): TimerSequence {
        val remainingSets = exercise.sets.filterNot { it.setNumber in processedSetNumbers }
        val phases = buildList {
            remainingSets.forEachIndexed { index, set ->
                add(
                    TimerPhase(
                        id = "$sessionId-${exercise.id}-set-${set.setNumber}",
                        title = LocalizedTimerText(
                            "Serie ${set.setNumber}: ${exercise.name}",
                            "Set ${set.setNumber}: ${exercise.name}"
                        ),
                        durationSeconds = set.targetReps.coerceAtLeast(1),
                        type = TimerPhaseType.TIMED_SET,
                        exerciseId = exercise.id,
                        setNumber = set.setNumber
                    )
                )
                if (index < remainingSets.lastIndex && exercise.restSeconds > 0) {
                    add(
                        TimerPhase(
                            id = "$sessionId-${exercise.id}-rest-${set.setNumber}",
                            title = LocalizedTimerText(
                                "Descanso: ${exercise.name}",
                                "Rest: ${exercise.name}"
                            ),
                            durationSeconds = exercise.restSeconds,
                            type = TimerPhaseType.TIMED_REST,
                            exerciseId = exercise.id,
                            setNumber = set.setNumber
                        )
                    )
                }
            }
        }
        return TimerSequence(
            id = "$sessionId-${exercise.id}-timed",
            sessionId = sessionId,
            phases = phases
        )
    }

    fun cardio(sessionId: String, routine: CardioRoutine): TimerSequence {
        val phases = routine.exercises.mapIndexed { index, exercise ->
            TimerPhase(
                id = "$sessionId-cardio-${exercise.id}-$index",
                title = LocalizedTimerText(exercise.name, exercise.name),
                durationSeconds = exercise.durationSeconds.coerceAtLeast(1),
                type = when (exercise.type) {
                    CardioExerciseType.WARMUP -> TimerPhaseType.CARDIO_WARMUP
                    CardioExerciseType.WORK -> TimerPhaseType.CARDIO_WORK
                    CardioExerciseType.REST -> TimerPhaseType.CARDIO_REST
                    CardioExerciseType.COOLDOWN -> TimerPhaseType.CARDIO_COOLDOWN
                },
                cardioExerciseIndex = index
            )
        }
        return TimerSequence(
            id = "$sessionId-cardio",
            sessionId = sessionId,
            phases = phases
        )
    }
}
