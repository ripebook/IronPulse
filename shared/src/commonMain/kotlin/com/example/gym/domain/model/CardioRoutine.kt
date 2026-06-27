package com.example.gym.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CardioRoutine(
    val id: String = "",
    val name: String,
    val exercises: List<CardioExercise> = emptyList(),
    val totalDurationSeconds: Int = 0
)

@Serializable
data class CardioExercise(
    val id: String = "",
    val name: String,
    val durationSeconds: Int,
    val type: CardioExerciseType = CardioExerciseType.WORK,
    val order: Int = 0
)

@Serializable
enum class CardioExerciseType {
    WARMUP,
    WORK,
    REST,
    COOLDOWN
}
