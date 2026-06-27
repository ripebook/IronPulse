package com.example.gym.data.repository

import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.getStringData
import com.example.gym.core.util.saveStringData
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineType
import com.example.gym.domain.repository.RoutineRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class RoutineRepositoryImpl : RoutineRepository {

    private val routines = MutableStateFlow<List<Routine>>(emptyList())
    private val cardioRoutines = MutableStateFlow<List<CardioRoutine>>(emptyList())

    init {
        loadFromPrefs()
    }

    private fun loadFromPrefs() {
        val jsonStr = getStringData("saved_routines_data")
        if (jsonStr != null) {
            try {
                val data = com.example.gym.data.serialization.RoutineSerializer.deserializeData(jsonStr)
                routines.value = data.strengthRoutines
                cardioRoutines.value = data.cardioRoutines
            } catch (e: Exception) {

            }
        }
    }

    private fun saveToPrefs() {
        try {
            val jsonStr = com.example.gym.data.serialization.RoutineSerializer.serializeData(
                routines.value,
                cardioRoutines.value
            )
            saveStringData("saved_routines_data", jsonStr)
        } catch (e: Exception) {

        }
    }

    override fun getRoutines(): Flow<List<Routine>> = routines

    override fun getRoutinesByType(type: RoutineType): Flow<List<Routine>> =
        routines.map { list -> list.filter { it.type == type } }

    override fun getRoutineById(id: String): Flow<Routine?> =
        routines.map { list -> list.find { it.id == id } }

    override suspend fun createRoutine(routine: Routine) {
        routines.update { it + routine }
        saveToPrefs()
    }

    override suspend fun updateRoutine(routine: Routine) {
        routines.update { list ->
            list.map { if (it.id == routine.id) routine.copy(updatedAt = currentTimeMillis()) else it }
        }
        saveToPrefs()
    }

    override suspend fun deleteRoutine(id: String) {
        routines.update { list -> list.filter { it.id != id } }
        saveToPrefs()
    }

    override fun getCardioRoutines(): Flow<List<CardioRoutine>> = cardioRoutines

    override fun getCardioRoutineById(id: String): Flow<CardioRoutine?> =
        cardioRoutines.map { list -> list.find { it.id == id } }

    override suspend fun createCardioRoutine(routine: CardioRoutine) {
        cardioRoutines.update { it + routine }
        saveToPrefs()
    }

    override suspend fun updateCardioRoutine(routine: CardioRoutine) {
        cardioRoutines.update { list ->
            list.map { if (it.id == routine.id) routine else it }
        }
        saveToPrefs()
    }

    override suspend fun deleteCardioRoutine(id: String) {
        cardioRoutines.update { list -> list.filter { it.id != id } }
        saveToPrefs()
    }

    override suspend fun clearAllData() {
        routines.value = emptyList()
        cardioRoutines.value = emptyList()
        saveToPrefs()
    }
}
