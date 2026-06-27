package com.example.gym.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class Exercise(
    val id: String = "",
    val name: String,
    val sets: List<ExerciseSet> = emptyList(),
    val muscleGroup: MuscleGroup,
    val notes: String = "",
    val restSeconds: Int = 90,
    val supersetGroupId: String? = null,
    val isSuperset: Boolean? = null,
    val isTimed: Boolean = false
)

@Serializable
data class ExerciseSet(
    val id: String = "",
    val setNumber: Int,
    val targetReps: Int,
    val isCompleted: Boolean = false,
    val actualReps: Int? = null,
    val isDropSet: Boolean = false
)

@Serializable
enum class SetStatus {
    COMPLETED,
    PARTIAL,
    SKIPPED
}

@Serializable
enum class MuscleGroup {
    CHEST,
    BACK,
    SHOULDERS,
    BICEPS,
    TRICEPS,
    QUADRICEPS,
    HAMSTRINGS,
    GLUTES,
    CALVES,
    ABS,
    FOREARMS
}

fun MuscleGroup.toSpanishName(): String = when (this) {
    MuscleGroup.CHEST -> "Pecho"
    MuscleGroup.BACK -> "Espalda"
    MuscleGroup.SHOULDERS -> "Hombros"
    MuscleGroup.BICEPS -> "Bíceps"
    MuscleGroup.TRICEPS -> "Tríceps"
    MuscleGroup.QUADRICEPS -> "Cuádriceps"
    MuscleGroup.HAMSTRINGS -> "Femoral"
    MuscleGroup.GLUTES -> "Glúteos"
    MuscleGroup.CALVES -> "Pantorrilla"
    MuscleGroup.ABS -> "Abdomen"
    MuscleGroup.FOREARMS -> "Antebrazo"
}

fun MuscleGroup.toLocalizedName(strings: com.example.gym.core.util.Strings): String = when (this) {
    MuscleGroup.CHEST -> if (strings is com.example.gym.core.util.Strings.English) "Chest" else "Pecho"
    MuscleGroup.BACK -> if (strings is com.example.gym.core.util.Strings.English) "Back" else "Espalda"
    MuscleGroup.SHOULDERS -> if (strings is com.example.gym.core.util.Strings.English) "Shoulders" else "Hombros"
    MuscleGroup.BICEPS -> if (strings is com.example.gym.core.util.Strings.English) "Biceps" else "Bíceps"
    MuscleGroup.TRICEPS -> if (strings is com.example.gym.core.util.Strings.English) "Triceps" else "Tríceps"
    MuscleGroup.QUADRICEPS -> if (strings is com.example.gym.core.util.Strings.English) "Quadriceps" else "Cuádriceps"
    MuscleGroup.HAMSTRINGS -> if (strings is com.example.gym.core.util.Strings.English) "Hamstrings" else "Femoral"
    MuscleGroup.GLUTES -> if (strings is com.example.gym.core.util.Strings.English) "Glutes" else "Glúteos"
    MuscleGroup.CALVES -> if (strings is com.example.gym.core.util.Strings.English) "Calves" else "Pantorrilla"
    MuscleGroup.ABS -> if (strings is com.example.gym.core.util.Strings.English) "Abs" else "Abdomen"
    MuscleGroup.FOREARMS -> if (strings is com.example.gym.core.util.Strings.English) "Forearms" else "Antebrazo"
}

