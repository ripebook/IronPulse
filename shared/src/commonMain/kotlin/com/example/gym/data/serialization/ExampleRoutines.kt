package com.example.gym.data.serialization

import com.example.gym.domain.model.*

object ExampleRoutines {

    fun getExampleRoutinesJson(strings: com.example.gym.core.util.Strings): String {
        val strengthRoutine = Routine(
            id = "example-strength-routine",
            name = strings.exampleStrengthName,
            type = RoutineType.STRENGTH,
            description = strings.exampleStrengthDesc,
            days = listOf(
                RoutineDay(
                    id = "example-day-1",
                    dayNumber = 1,
                    name = strings.exampleDay1Name,
                    exercises = listOf(
                        Exercise(
                            id = "example-ex-1",
                            name = strings.exampleEx1Name,
                            muscleGroup = MuscleGroup.CHEST,
                            notes = strings.exampleEx1Notes,
                            restSeconds = 90,
                            supersetGroupId = "example-superset-chest",
                            sets = listOf(
                                ExerciseSet(id = "example-ex-1-set-1", setNumber = 1, targetReps = 10),
                                ExerciseSet(id = "example-ex-1-set-2", setNumber = 2, targetReps = 10),
                                ExerciseSet(id = "example-ex-1-set-3", setNumber = 3, targetReps = 8),
                                ExerciseSet(id = "example-ex-1-set-4", setNumber = 4, targetReps = 8)
                            )
                        ),
                        Exercise(
                            id = "example-ex-2",
                            name = strings.exampleEx2Name,
                            muscleGroup = MuscleGroup.CHEST,
                            notes = strings.exampleEx2Notes,
                            restSeconds = 90,
                            supersetGroupId = "example-superset-chest",
                            sets = listOf(
                                ExerciseSet(id = "example-ex-2-set-1", setNumber = 1, targetReps = 12),
                                ExerciseSet(id = "example-ex-2-set-2", setNumber = 2, targetReps = 12),
                                ExerciseSet(id = "example-ex-2-set-3", setNumber = 3, targetReps = 10),
                                ExerciseSet(id = "example-ex-2-set-4", setNumber = 4, targetReps = 10)
                            )
                        ),
                        Exercise(
                            id = "example-ex-3",
                            name = strings.exampleEx3Name,
                            muscleGroup = MuscleGroup.SHOULDERS,
                            notes = strings.exampleEx3Notes,
                            restSeconds = 60,
                            sets = listOf(
                                ExerciseSet(id = "example-ex-3-set-1", setNumber = 1, targetReps = 10),
                                ExerciseSet(id = "example-ex-3-set-2", setNumber = 2, targetReps = 10),
                                ExerciseSet(id = "example-ex-3-set-3", setNumber = 3, targetReps = 8)
                            )
                        )
                    )
                ),
                RoutineDay(
                    id = "example-day-2",
                    dayNumber = 2,
                    name = strings.exampleDay2Name,
                    exercises = listOf(
                        Exercise(
                            id = "example-ex-4",
                            name = strings.exampleEx4Name,
                            muscleGroup = MuscleGroup.BACK,
                            notes = strings.exampleEx4Notes,
                            restSeconds = 90,
                            sets = listOf(
                                ExerciseSet(id = "example-ex-4-set-1", setNumber = 1, targetReps = 10),
                                ExerciseSet(id = "example-ex-4-set-2", setNumber = 2, targetReps = 10),
                                ExerciseSet(id = "example-ex-4-set-3", setNumber = 3, targetReps = 8),
                                ExerciseSet(id = "example-ex-4-set-4", setNumber = 4, targetReps = 8, isDropSet = true)
                            )
                        ),
                        Exercise(
                            id = "example-ex-5",
                            name = strings.exampleEx5Name,
                            muscleGroup = MuscleGroup.ABS,
                            notes = strings.exampleEx5Notes,
                            restSeconds = 45,
                            isTimed = true,
                            sets = listOf(
                                ExerciseSet(id = "example-ex-5-set-1", setNumber = 1, targetReps = 60),
                                ExerciseSet(id = "example-ex-5-set-2", setNumber = 2, targetReps = 60),
                                ExerciseSet(id = "example-ex-5-set-3", setNumber = 3, targetReps = 60)
                            )
                        )
                    )
                )
            )
        )

        val cardioRoutine = CardioRoutine(
            id = "example-cardio-routine",
            name = strings.exampleCardioName,
            exercises = listOf(
                CardioExercise(id = "example-cardio-ex-1", name = strings.exampleCardioEx1Name, durationSeconds = 180, type = CardioExerciseType.WARMUP, order = 1),
                CardioExercise(id = "example-cardio-ex-2", name = strings.exampleCardioEx2Name, durationSeconds = 30, type = CardioExerciseType.WORK, order = 2),
                CardioExercise(id = "example-cardio-ex-3", name = strings.exampleCardioEx3Name, durationSeconds = 60, type = CardioExerciseType.REST, order = 3),
                CardioExercise(id = "example-cardio-ex-4", name = strings.exampleCardioEx4Name, durationSeconds = 30, type = CardioExerciseType.WORK, order = 4),
                CardioExercise(id = "example-cardio-ex-5", name = strings.exampleCardioEx5Name, durationSeconds = 60, type = CardioExerciseType.REST, order = 5),
                CardioExercise(id = "example-cardio-ex-6", name = strings.exampleCardioEx6Name, durationSeconds = 30, type = CardioExerciseType.WORK, order = 6),
                CardioExercise(id = "example-cardio-ex-7", name = strings.exampleCardioEx7Name, durationSeconds = 60, type = CardioExerciseType.REST, order = 7),
                CardioExercise(id = "example-cardio-ex-8", name = strings.exampleCardioEx8Name, durationSeconds = 120, type = CardioExerciseType.COOLDOWN, order = 8)
            ),
            totalDurationSeconds = 570
        )

        return RoutineSerializer.serializeDataClean(
            listOf(strengthRoutine),
            listOf(cardioRoutine)
        )
    }
}
