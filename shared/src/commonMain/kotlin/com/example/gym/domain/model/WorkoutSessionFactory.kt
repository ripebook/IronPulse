package com.example.gym.domain.model

data class StrengthWorkoutSummary(
    val exercisesCompleted: Int,
    val totalExercises: Int,
    val setsCompleted: Int,
    val setsPartial: Int,
    val setsSkipped: Int,
    val totalSets: Int,
    val muscleSetCounts: Map<MuscleGroup, Int>,
    val setDetails: List<SetDetail>
)

fun summarizeStrengthWorkout(snapshot: StrengthWorkoutSnapshot): StrengthWorkoutSummary {
    return summarizeStrengthWorkout(snapshot.routine, snapshot.dayIndex, snapshot.setStatuses)
}

fun summarizeStrengthWorkout(
    routine: Routine,
    dayIndex: Int,
    setStatuses: Map<String, Map<Int, SetStatus>>
): StrengthWorkoutSummary {
    val day = routine.days.getOrNull(dayIndex)
        ?: return StrengthWorkoutSummary(0, 0, 0, 0, 0, 0, emptyMap(), emptyList())
    val details = day.exercises.flatMap { exercise ->
        exercise.sets.map { set ->
            SetDetail(
                exerciseId = exercise.id,
                exerciseName = exercise.name,
                setNumber = set.setNumber,
                status = setStatuses[exercise.id]?.get(set.setNumber) ?: SetStatus.SKIPPED
            )
        }
    }
    val exercisesCompleted = day.exercises.count { exercise ->
        exercise.sets.any { set ->
            setStatuses[exercise.id]?.get(set.setNumber) in setOf(SetStatus.COMPLETED, SetStatus.PARTIAL)
        }
    }
    val muscleCounts = day.exercises
        .groupBy { it.muscleGroup }
        .mapValues { (_, exercises) ->
            exercises.sumOf { exercise ->
                exercise.sets.count { set ->
                    setStatuses[exercise.id]?.get(set.setNumber) in setOf(SetStatus.COMPLETED, SetStatus.PARTIAL)
                }
            }
        }
        .filterValues { it > 0 }
    return StrengthWorkoutSummary(
        exercisesCompleted = exercisesCompleted,
        totalExercises = day.exercises.size,
        setsCompleted = details.count { it.status == SetStatus.COMPLETED },
        setsPartial = details.count { it.status == SetStatus.PARTIAL },
        setsSkipped = details.count { it.status == SetStatus.SKIPPED },
        totalSets = details.size,
        muscleSetCounts = muscleCounts,
        setDetails = details
    )
}

fun ActiveWorkoutSnapshot.toWorkoutSession(completedAtMillis: Long): WorkoutSession = when (this) {
    is StrengthWorkoutSnapshot -> {
        val completionTime = this.completedAtMillis ?: completedAtMillis
        val summary = summarizeStrengthWorkout(this)
        val day = routine.days.getOrNull(dayIndex)
        WorkoutSession(
            id = sessionId,
            sessionId = sessionId,
            routineId = routineId,
            dayId = dayId,
            routineName = routineName,
            type = RoutineType.STRENGTH,
            date = completionTime,
            durationMinutes = (elapsedWorkoutMillis(completionTime) / 60_000L).toInt().coerceAtLeast(1),
            exercisesCompleted = summary.exercisesCompleted,
            totalExercises = summary.totalExercises,
            setsCompleted = summary.setsCompleted,
            totalSets = summary.totalSets,
            notes = day?.name.orEmpty(),
            muscleSetCounts = summary.muscleSetCounts,
            setDetails = summary.setDetails
        )
    }
    is CardioWorkoutSnapshot -> {
        val completionTime = this.completedAtMillis ?: completedAtMillis
        val completedIds = timerState?.completedPhaseIds.orEmpty()
        val completedWork = timerState?.sequence?.phases.orEmpty().count { phase ->
            phase.type == TimerPhaseType.CARDIO_WORK && phase.id in completedIds
        }
        val totalWork = routine.exercises.count { it.type == CardioExerciseType.WORK }
        WorkoutSession(
            id = sessionId,
            sessionId = sessionId,
            routineId = routineId,
            routineName = routineName,
            type = RoutineType.CARDIO,
            date = completionTime,
            durationMinutes = (elapsedWorkoutMillis(completionTime) / 60_000L).toInt().coerceAtLeast(1),
            exercisesCompleted = completedWork,
            totalExercises = totalWork,
            setsCompleted = 0,
            totalSets = 0,
            notes = routine.name
        )
    }
}
