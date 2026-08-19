package com.example.gym.data.serialization

import com.example.gym.domain.model.CardioExercise
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Exercise
import com.example.gym.domain.model.ExerciseSet
import com.example.gym.domain.model.MuscleGroup
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineDay
import com.example.gym.domain.model.RoutineType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class RoutineSerializerValidationTest {
    @Test
    fun recalculatesCardioDurationFromValidatedIntervals() {
        val data = ExportedData(
            cardioRoutines = listOf(
                CardioRoutine(
                    id = "cardio",
                    name = "Intervals",
                    exercises = listOf(
                        CardioExercise("one", "One", 20),
                        CardioExercise("two", "Two", 40)
                    ),
                    totalDurationSeconds = 999
                )
            )
        )

        val normalized = RoutineSerializer.validateAndNormalize(data)

        assertEquals(60, normalized.cardioRoutines.single().totalDurationSeconds)
    }

    @Test
    fun rejectsDuplicateIdsAndNonPositiveDurations() {
        assertFailsWith<IllegalArgumentException> {
            RoutineSerializer.validateAndNormalize(
                ExportedData(
                    cardioRoutines = listOf(
                        CardioRoutine(
                            id = "cardio",
                            name = "Invalid",
                            exercises = listOf(
                                CardioExercise("same", "One", 20),
                                CardioExercise("same", "Two", 0)
                            )
                        )
                    )
                )
            )
        }
    }

    @Test
    fun rejectsAnOrphanSuperset() {
        val routine = Routine(
            id = "strength",
            name = "Strength",
            type = RoutineType.STRENGTH,
            days = listOf(
                RoutineDay(
                    id = "day",
                    dayNumber = 1,
                    exercises = listOf(
                        Exercise(
                            id = "exercise",
                            name = "Exercise",
                            muscleGroup = MuscleGroup.CHEST,
                            supersetGroupId = "orphan",
                            sets = listOf(ExerciseSet("set", 1, 10))
                        )
                    )
                )
            )
        )

        assertFailsWith<IllegalArgumentException> {
            RoutineSerializer.validateAndNormalize(ExportedData(strengthRoutines = listOf(routine)))
        }
    }

    @Test
    fun rejectsAnOrphanLegacySupersetFlag() {
        val routine = Routine(
            id = "strength",
            name = "Strength",
            type = RoutineType.STRENGTH,
            days = listOf(
                RoutineDay(
                    id = "day",
                    dayNumber = 1,
                    exercises = listOf(
                        Exercise(
                            id = "exercise",
                            name = "Exercise",
                            muscleGroup = MuscleGroup.CHEST,
                            isSuperset = true,
                            sets = listOf(ExerciseSet("set", 1, 10))
                        )
                    )
                )
            )
        )

        assertFailsWith<IllegalArgumentException> {
            RoutineSerializer.validateAndNormalize(ExportedData(strengthRoutines = listOf(routine)))
        }
    }
}
