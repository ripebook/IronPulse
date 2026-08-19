package com.example.gym.data.serialization

import com.example.gym.domain.model.CardioExercise
import com.example.gym.domain.model.CardioExerciseType
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.CardioWorkoutSnapshot
import com.example.gym.domain.model.RoutineType
import com.example.gym.domain.model.WorkoutSession
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ActiveWorkoutSnapshotCodecTest {
    @Test
    fun roundTripKeepsEmbeddedRoutineWhenSourceRoutineIsUnavailable() {
        val routine = CardioRoutine(
            id = "cardio",
            name = "Intervals",
            exercises = listOf(
                CardioExercise("work", "Sprint", 30, CardioExerciseType.WORK, 1)
            ),
            totalDurationSeconds = 30
        )
        val snapshot = CardioWorkoutSnapshot(
            sessionId = "session",
            startedAtMillis = 100L,
            updatedAtMillis = 100L,
            routineId = routine.id,
            routineName = routine.name,
            routine = routine
        )

        val decoded = ActiveWorkoutSnapshotCodec.decode(ActiveWorkoutSnapshotCodec.encode(snapshot))

        val restored = assertIs<SnapshotDecodeResult.Success>(decoded).snapshot as CardioWorkoutSnapshot
        assertEquals("Sprint", restored.routine.exercises.single().name)
    }

    @Test
    fun corruptSnapshotReturnsARecoverableFailure() {
        val decoded = ActiveWorkoutSnapshotCodec.decode("{not-json")

        assertIs<SnapshotDecodeResult.Failure>(decoded)
    }

    @Test
    fun oldWorkoutHistoryWithoutNewIdentifiersStillDecodes() {
        val oldJson = """
            {
              "id":"legacy-id",
              "routineId":"routine",
              "routineName":"Legacy",
              "type":"STRENGTH",
              "date":1000,
              "durationMinutes":10,
              "exercisesCompleted":1,
              "totalExercises":1,
              "setsCompleted":3,
              "totalSets":3
            }
        """.trimIndent()

        val session = Json.decodeFromString(WorkoutSession.serializer(), oldJson)

        assertEquals("legacy-id", session.stableSessionId)
        assertEquals("", session.dayId)
        assertEquals(RoutineType.STRENGTH, session.type)
        assertTrue(session.setDetails.isEmpty())
    }
}
