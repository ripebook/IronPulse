package com.example.gym.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.WorkoutRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.example.gym.core.util.currentTimeMillis
import com.example.gym.domain.repository.RepositoryResult

data class SettingsUiState(
    val routines: List<Routine> = emptyList(),
    val cardioRoutines: List<CardioRoutine> = emptyList(),
    val userName: String = "Atleta",
    val showBodyHighlight: Boolean = true,
    val appLanguage: String = "es",
    val isLoading: Boolean = true
)

class SettingsViewModel(
    private val routineRepository: RoutineRepository,
    private val workoutRepository: WorkoutRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadData()
    }

    private fun loadData() {
        viewModelScope.launch {
            routineRepository.getRoutines().collect { routines ->
                _uiState.update { it.copy(routines = routines, isLoading = false) }
            }
        }
        viewModelScope.launch {
            routineRepository.getCardioRoutines().collect { cardio ->
                _uiState.update { it.copy(cardioRoutines = cardio) }
            }
        }
        viewModelScope.launch {
            workoutRepository.getUserName().collect { name ->
                _uiState.update { it.copy(userName = name) }
            }
        }
        viewModelScope.launch {
            workoutRepository.getShowBodyHighlight().collect { show ->
                _uiState.update { it.copy(showBodyHighlight = show) }
            }
        }
        viewModelScope.launch {
            workoutRepository.getAppLanguage().collect { lang ->
                _uiState.update { it.copy(appLanguage = lang) }
            }
        }
    }

    fun deleteRoutine(id: String) {
        viewModelScope.launch {
            routineRepository.deleteRoutine(id)
        }
    }

    fun deleteCardioRoutine(id: String) {
        viewModelScope.launch {
            routineRepository.deleteCardioRoutine(id)
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch {
            workoutRepository.updateUserName(name)
        }
    }

    fun toggleBodyHighlight() {
        viewModelScope.launch {
            val current = _uiState.value.showBodyHighlight
            workoutRepository.setShowBodyHighlight(!current)
        }
    }

    fun updateAppLanguage(lang: String) {
        viewModelScope.launch {
            workoutRepository.updateAppLanguage(lang)
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            routineRepository.clearAllData()
            workoutRepository.clearAllData()
        }
    }

    fun getRoutinesJson(): String {
        return com.example.gym.data.serialization.RoutineSerializer.serializeDataClean(
            _uiState.value.routines,
            _uiState.value.cardioRoutines
        )
    }

    private fun exercisesHaveSameSupersetStructure(
        list1: List<com.example.gym.domain.model.Exercise>,
        list2: List<com.example.gym.domain.model.Exercise>
    ): Boolean {
        if (list1.size != list2.size) return false
        for (j in list1.indices) {
            for (k in list1.indices) {
                val groupedIn1 = list1[j].supersetGroupId != null && list1[j].supersetGroupId == list1[k].supersetGroupId
                val groupedIn2 = list2[j].supersetGroupId != null && list2[j].supersetGroupId == list2[k].supersetGroupId
                if (groupedIn1 != groupedIn2) return false
            }
        }
        return true
    }

    private fun routinesHaveSameContent(r1: Routine, r2: Routine): Boolean {
        if (r1.name != r2.name || r1.description != r2.description || r1.type != r2.type) return false
        if (r1.days.size != r2.days.size) return false
        for (i in r1.days.indices) {
            val d1 = r1.days[i]
            val d2 = r2.days[i]
            if (d1.dayNumber != d2.dayNumber || d1.name != d2.name) return false
            if (d1.exercises.size != d2.exercises.size) return false
            if (!exercisesHaveSameSupersetStructure(d1.exercises, d2.exercises)) return false
            for (j in d1.exercises.indices) {
                val e1 = d1.exercises[j]
                val e2 = d2.exercises[j]
                if (e1.name != e2.name || e1.muscleGroup != e2.muscleGroup || e1.restSeconds != e2.restSeconds || e1.notes != e2.notes) return false
                if (e1.sets.size != e2.sets.size) return false
                for (k in e1.sets.indices) {
                    val s1 = e1.sets[k]
                    val s2 = e2.sets[k]
                    if (s1.setNumber != s2.setNumber || s1.targetReps != s2.targetReps || s1.isDropSet != s2.isDropSet) return false
                }
            }
        }
        return true
    }

    private fun cardioRoutinesHaveSameContent(r1: CardioRoutine, r2: CardioRoutine): Boolean {
        if (r1.name != r2.name) return false
        if (r1.exercises.size != r2.exercises.size) return false
        for (i in r1.exercises.indices) {
            val e1 = r1.exercises[i]
            val e2 = r2.exercises[i]
            if (e1.name != e2.name || e1.durationSeconds != e2.durationSeconds || e1.type != e2.type) return false
        }
        return true
    }

    fun importRoutinesJson(jsonStr: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val imported = com.example.gym.data.serialization.RoutineSerializer.deserializeValidatedData(jsonStr)
                if (imported.strengthRoutines.isEmpty() && imported.cardioRoutines.isEmpty()) {
                    onError(
                        if (_uiState.value.appLanguage == "en") {
                            "The JSON file does not contain valid routines."
                        } else {
                            "El archivo JSON no contiene rutinas válidas."
                        }
                    )
                    return@launch
                }

                val existingStrength = routineRepository.getRoutines().first()
                val existingStrengthIds = existingStrength.associateBy { it.id }
                val resolvedStrengthRoutines = mutableListOf<Routine>()

                imported.strengthRoutines.forEach { routine ->
                    val tempDays = routine.days.map { day ->
                        val supersetIdMapping = mutableMapOf<String, String>()
                        val tempExercises = mutableListOf<com.example.gym.domain.model.Exercise>()
                        var currentSequentialSupersetId: String? = null
                        val exercises = day.exercises
                        var exIdx = 0
                        while (exIdx < exercises.size) {
                            val ex = exercises[exIdx]
                            val originalGroupId = ex.supersetGroupId?.takeIf { it.isNotBlank() }
                            val hasIsSupersetFlag = ex.isSuperset == true
                            val resolvedGroupId = if (originalGroupId != null) {
                                currentSequentialSupersetId = null
                                supersetIdMapping.getOrPut(originalGroupId) {
                                    "ss-temp-$originalGroupId"
                                }
                            } else if (hasIsSupersetFlag) {
                                val nextEx = exercises.getOrNull(exIdx + 1)
                                val nextHasSuperset = nextEx != null &&
                                    nextEx.supersetGroupId.isNullOrBlank() &&
                                    nextEx.isSuperset == true
                                if (currentSequentialSupersetId != null) {
                                    val currentId = currentSequentialSupersetId
                                    if (!nextHasSuperset) {
                                        currentSequentialSupersetId = null
                                    }
                                    currentId
                                } else if (nextHasSuperset) {
                                    val newId = "ss-temp-seq-$exIdx"
                                    currentSequentialSupersetId = newId
                                    newId
                                } else {
                                    currentSequentialSupersetId = null
                                    null
                                }
                            } else {
                                currentSequentialSupersetId = null
                                null
                            }
                            tempExercises.add(
                                ex.copy(
                                    supersetGroupId = resolvedGroupId,
                                    isSuperset = null
                                )
                            )
                            exIdx++
                        }
                        day.copy(exercises = tempExercises)
                    }
                    val tempRoutine = routine.copy(days = tempDays)

                    val exactMatch = existingStrength.find { routinesHaveSameContent(it, tempRoutine) }
                    if (exactMatch != null) {
                        return@forEach
                    }

                    val idConflict = !routine.id.isBlank() && existingStrengthIds.containsKey(routine.id)
                    val nameConflict = routine.id.isBlank() && existingStrength.any { it.name == routine.name }
                    val isConflict = idConflict || nameConflict

                    val isNewWithoutId = routine.id.isBlank()
                    val conflictOrBlank = isConflict || isNewWithoutId

                    val newDays = routine.days.mapIndexed { dayIdx, day ->
                        val dayId = if (day.id.isBlank() || conflictOrBlank) {
                            "day-${currentTimeMillis()}-${dayIdx}-${(1000..9999).random()}"
                        } else {
                            day.id
                        }
                        val supersetIdMapping = mutableMapOf<String, String>()
                        val newExercises = mutableListOf<com.example.gym.domain.model.Exercise>()
                        var currentSequentialSupersetId: String? = null
                        val exercises = day.exercises
                        
                        var exIdx = 0
                        while (exIdx < exercises.size) {
                            val ex = exercises[exIdx]
                            
                            val exId = if (ex.id.isBlank() || conflictOrBlank) {
                                "ex-${currentTimeMillis()}-${exIdx}-${(1000..9999).random()}"
                            } else {
                                ex.id
                            }
                            
                            val newSets = ex.sets.mapIndexed { setIdx, set ->
                                val setId = if (set.id.isBlank() || conflictOrBlank) {
                                    "$exId-set-${setIdx + 1}"
                                } else {
                                    set.id
                                }
                                set.copy(id = setId, isDropSet = set.isDropSet)
                            }
                            
                            val originalGroupId = ex.supersetGroupId?.takeIf { it.isNotBlank() }
                            val hasIsSupersetFlag = ex.isSuperset == true
                            
                            val resolvedGroupId = if (originalGroupId != null) {
                                currentSequentialSupersetId = null
                                supersetIdMapping.getOrPut(originalGroupId) {
                                    "ss-${currentTimeMillis()}-${(1000..9999).random()}"
                                }
                            } else if (hasIsSupersetFlag) {
                                val nextEx = exercises.getOrNull(exIdx + 1)
                                val nextHasSuperset = nextEx != null &&
                                    nextEx.supersetGroupId.isNullOrBlank() &&
                                    nextEx.isSuperset == true
                                
                                if (currentSequentialSupersetId != null) {
                                    val currentId = currentSequentialSupersetId
                                    if (!nextHasSuperset) {
                                        currentSequentialSupersetId = null
                                    }
                                    currentId
                                } else if (nextHasSuperset) {
                                    val newId = "ss-${currentTimeMillis()}-${(1000..9999).random()}"
                                    currentSequentialSupersetId = newId
                                    newId
                                } else {
                                    currentSequentialSupersetId = null
                                    null
                                }
                            } else {
                                currentSequentialSupersetId = null
                                null
                            }
                            
                            newExercises.add(
                                ex.copy(
                                    id = exId,
                                    sets = newSets,
                                    supersetGroupId = resolvedGroupId,
                                    isSuperset = null
                                )
                            )
                            exIdx++
                        }
                        day.copy(id = dayId, exercises = newExercises)
                    }

                    val newId = if (isNewWithoutId) {
                        "custom-${currentTimeMillis()}-${(1000..9999).random()}"
                    } else if (idConflict) {
                        "${routine.id}-${(1000..9999).random()}"
                    } else {
                        routine.id
                    }

                    val newName = if (isConflict) "${routine.name} (Importada)" else routine.name
                    val createdAt = if (routine.createdAt == 0L || conflictOrBlank) currentTimeMillis() else routine.createdAt
                    val updatedAt = if (routine.updatedAt == 0L || conflictOrBlank) currentTimeMillis() else routine.updatedAt

                    val resolvedRoutine = routine.copy(
                        id = newId,
                        name = newName,
                        days = newDays,
                        createdAt = createdAt,
                        updatedAt = updatedAt
                    )

                    resolvedStrengthRoutines += resolvedRoutine
                }

                val existingCardio = routineRepository.getCardioRoutines().first()
                val existingCardioIds = existingCardio.associateBy { it.id }
                val resolvedCardioRoutines = mutableListOf<CardioRoutine>()

                imported.cardioRoutines.forEach { routine ->
                    val exactMatch = existingCardio.find { cardioRoutinesHaveSameContent(it, routine) }
                    if (exactMatch != null) {
                        return@forEach
                    }

                    val idConflict = !routine.id.isBlank() && existingCardioIds.containsKey(routine.id)
                    val nameConflict = routine.id.isBlank() && existingCardio.any { it.name == routine.name }
                    val isConflict = idConflict || nameConflict

                    val isNewWithoutId = routine.id.isBlank()
                    val conflictOrBlank = isConflict || isNewWithoutId

                    val newId = if (isNewWithoutId) {
                        "cardio-custom-${currentTimeMillis()}-${(1000..9999).random()}"
                    } else if (idConflict) {
                        "${routine.id}-${(1000..9999).random()}"
                    } else {
                        routine.id
                    }

                    val newName = if (isConflict) "${routine.name} (Importada)" else routine.name

                    val newExercises = routine.exercises.mapIndexed { exIdx, ex ->
                        val exId = if (ex.id.isBlank() || conflictOrBlank) {
                            "cardio-ex-${currentTimeMillis()}-${exIdx}-${(1000..9999).random()}"
                        } else {
                            ex.id
                        }
                        val order = if (ex.order == 0) exIdx + 1 else ex.order
                        ex.copy(id = exId, order = order)
                    }

                    val totalDuration = newExercises.sumOf { it.durationSeconds }

                    val resolvedRoutine = routine.copy(
                        id = newId,
                        name = newName,
                        exercises = newExercises,
                        totalDurationSeconds = totalDuration
                    )

                    resolvedCardioRoutines += resolvedRoutine
                }

                when (
                    val result = routineRepository.replaceAllRoutines(
                        existingStrength + resolvedStrengthRoutines,
                        existingCardio + resolvedCardioRoutines
                    )
                ) {
                    is RepositoryResult.Success -> onSuccess()
                    is RepositoryResult.Failure -> onError(result.error.technicalMessage)
                }
            } catch (e: Exception) {
                val fallback = if (_uiState.value.appLanguage == "en") {
                    "Invalid file format"
                } else {
                    "Formato de archivo inválido"
                }
                val prefix = if (_uiState.value.appLanguage == "en") "Import error" else "Error al importar"
                onError("$prefix: ${e.message ?: fallback}")
            }
        }
    }
}
