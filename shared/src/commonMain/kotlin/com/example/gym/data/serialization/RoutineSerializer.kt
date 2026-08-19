package com.example.gym.data.serialization

import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Exercise
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineType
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

    fun deserializeValidatedData(jsonStr: String): ExportedData {
        return validateAndNormalize(deserializeData(jsonStr))
    }

    fun validateAndNormalize(data: ExportedData): ExportedData {
        ensureUnique(data.strengthRoutines.map { it.id }, "routine IDs")
        ensureUnique(data.cardioRoutines.map { it.id }, "cardio routine IDs")
        data.strengthRoutines.forEach { routine ->
            require(routine.type == RoutineType.STRENGTH) { "Strength routines must use type STRENGTH" }
            ensureUnique(routine.days.map { it.id }, "day IDs in ${routine.name}")
            routine.days.forEach { day ->
                ensureUnique(day.exercises.map { it.id }, "exercise IDs in ${routine.name}")
                validateLegacySupersets(day.exercises)
                val explicitGroups = day.exercises.mapIndexedNotNull { index, exercise ->
                    exercise.supersetGroupId?.takeIf { it.isNotBlank() }?.let { it to index }
                }.groupBy({ it.first }, { it.second })
                explicitGroups.forEach { (groupId, indexes) ->
                    require(indexes.size >= 2) { "Superset $groupId must contain at least two exercises" }
                    require(indexes.last() - indexes.first() + 1 == indexes.size) {
                        "Superset $groupId exercises must be contiguous"
                    }
                }
                day.exercises.forEach { exercise ->
                    require(exercise.restSeconds >= 0) { "Rest durations cannot be negative" }
                    ensureUnique(exercise.sets.map { it.id }, "set IDs in ${exercise.name}")
                    require(exercise.sets.map { it.setNumber }.distinct().size == exercise.sets.size) {
                        "Set numbers must be unique in ${exercise.name}"
                    }
                    require(exercise.sets.all { it.setNumber > 0 && it.targetReps > 0 }) {
                        "Sets in ${exercise.name} must use positive numbers and targets"
                    }
                }
            }
        }
        val normalizedCardio = data.cardioRoutines.map { routine ->
            ensureUnique(routine.exercises.map { it.id }, "cardio exercise IDs in ${routine.name}")
            require(routine.exercises.all { it.durationSeconds > 0 }) {
                "Cardio durations in ${routine.name} must be positive"
            }
            routine.copy(totalDurationSeconds = routine.exercises.sumOf { it.durationSeconds })
        }
        return data.copy(cardioRoutines = normalizedCardio)
    }

    private fun ensureUnique(values: List<String>, label: String) {
        val nonBlank = values.filter { it.isNotBlank() }
        require(nonBlank.distinct().size == nonBlank.size) { "Duplicate $label" }
    }

    private fun validateLegacySupersets(exercises: List<Exercise>) {
        var index = 0
        while (index < exercises.size) {
            val exercise = exercises[index]
            if (!exercise.supersetGroupId.isNullOrBlank() || exercise.isSuperset != true) {
                index++
                continue
            }
            var end = index + 1
            while (
                end < exercises.size &&
                exercises[end].supersetGroupId.isNullOrBlank() &&
                exercises[end].isSuperset == true
            ) {
                end++
            }
            require(end - index >= 2) { "Legacy supersets must contain at least two contiguous exercises" }
            index = end
        }
    }
}
