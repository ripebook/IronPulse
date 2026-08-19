package com.example.gym.data.serialization

import com.example.gym.domain.model.ACTIVE_WORKOUT_SCHEMA_VERSION
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

sealed interface SnapshotDecodeResult {
    data class Success(val snapshot: ActiveWorkoutSnapshot) : SnapshotDecodeResult
    data class Failure(val reason: String) : SnapshotDecodeResult
}

object ActiveWorkoutSnapshotCodec {
    private val json = Json {
        classDiscriminator = "workoutType"
        encodeDefaults = true
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun encode(snapshot: ActiveWorkoutSnapshot): String =
        json.encodeToString(ActiveWorkoutSnapshot.serializer(), snapshot)

    fun decode(value: String): SnapshotDecodeResult {
        return try {
            val snapshot = json.decodeFromString(ActiveWorkoutSnapshot.serializer(), value)
            if (snapshot.schemaVersion > ACTIVE_WORKOUT_SCHEMA_VERSION || snapshot.sessionId.isBlank()) {
                SnapshotDecodeResult.Failure("Unsupported or invalid active workout snapshot")
            } else {
                SnapshotDecodeResult.Success(snapshot)
            }
        } catch (error: SerializationException) {
            SnapshotDecodeResult.Failure(error.message ?: "Invalid active workout snapshot")
        } catch (error: IllegalArgumentException) {
            SnapshotDecodeResult.Failure(error.message ?: "Invalid active workout snapshot")
        }
    }
}
