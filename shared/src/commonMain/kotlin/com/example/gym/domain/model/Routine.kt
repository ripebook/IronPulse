package com.example.gym.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Routine(
    val id: String = "",
    val name: String,
    val type: RoutineType,
    val description: String = "",
    val days: List<RoutineDay> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Serializable
enum class RoutineType {
    STRENGTH,
    CARDIO
}

@Serializable
data class RoutineDay(
    val id: String = "",
    val dayNumber: Int,
    val name: String = "",
    val exercises: List<Exercise> = emptyList()
)
