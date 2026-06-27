package com.example.gym.data.serialization

import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.Required
import kotlinx.serialization.json.Json

@Serializable
data class Metadata(
    @Required val version: Int = 1,
    @Required val description: String = "GymApp Routine Export. Use these lists to verify correct enum values.",
    @Required val validRoutineTypes: List<String> = listOf("STRENGTH", "CARDIO"),
    @Required val validMuscleGroups: List<String> = listOf(
        "CHEST", "BACK", "SHOULDERS", "BICEPS", "TRICEPS", "QUADRICEPS", 
        "HAMSTRINGS", "GLUTES", "CALVES", "ABS", "FOREARMS"
    ),
    @Required val validCardioTypes: List<String> = listOf(
        "WARMUP", "WORK", "REST", "COOLDOWN"
    )
)

@Serializable
data class ExportedData(
    val _metadata: Metadata? = null,
    val strengthRoutines: List<Routine> = emptyList(),
    val cardioRoutines: List<CardioRoutine> = emptyList()
)

object RoutineSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = false
    }

    fun serializeData(strength: List<Routine>, cardio: List<CardioRoutine>): String {
        return json.encodeToString(ExportedData(strengthRoutines = strength, cardioRoutines = cardio))
    }

    fun serializeDataClean(strength: List<Routine>, cardio: List<CardioRoutine>): String {
        val cleanStrength = strength.map { routine ->
            routine.copy(
                id = "",
                createdAt = 0L,
                updatedAt = 0L,
                days = routine.days.map { day ->
                    day.copy(
                        id = "",
                        exercises = day.exercises.map { ex ->
                            ex.copy(
                                id = "",
                                supersetGroupId = null,
                                isSuperset = if (ex.supersetGroupId != null) true else null,
                                sets = ex.sets.map { set ->
                                    set.copy(id = "")
                                }
                            )
                        }
                    )
                }
            )
        }
        val cleanCardio = cardio.map { routine ->
            routine.copy(
                id = "",
                exercises = routine.exercises.map { ex ->
                    ex.copy(id = "")
                }
            )
        }
        return json.encodeToString(ExportedData(_metadata = Metadata(), strengthRoutines = cleanStrength, cardioRoutines = cleanCardio))
    }

    fun deserializeData(jsonStr: String): ExportedData {
        return json.decodeFromString<ExportedData>(jsonStr)
    }
}
