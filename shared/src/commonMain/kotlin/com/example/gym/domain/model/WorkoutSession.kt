package com.example.gym.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class SetDetail(
    val exerciseId: String,
    val exerciseName: String,
    val setNumber: Int,
    val status: SetStatus
)

@Serializable
data class WorkoutSession(
    val id: String,
    val sessionId: String = "",
    val routineId: String,
    val dayId: String = "",
    val routineName: String,
    val type: RoutineType,
    val date: Long,
    val durationMinutes: Int,
    val exercisesCompleted: Int,
    val totalExercises: Int,
    val setsCompleted: Int,
    val totalSets: Int,
    val notes: String = "",
    val muscleSetCounts: Map<MuscleGroup, Int> = emptyMap(),
    val setDetails: List<SetDetail> = emptyList()
) {
    val stableSessionId: String
        get() = sessionId.ifBlank { id }
}
