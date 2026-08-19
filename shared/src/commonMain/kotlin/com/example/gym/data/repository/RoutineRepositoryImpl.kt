package com.example.gym.data.repository

import com.example.gym.core.util.currentTimeMillis
import com.example.gym.core.util.getStringData
import com.example.gym.core.util.removeStringDataAtomically
import com.example.gym.core.util.saveStringData
import com.example.gym.core.util.saveStringDataAtomically
import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineType
import com.example.gym.domain.repository.RoutineRepository
import com.example.gym.domain.repository.RepositoryError
import com.example.gym.domain.repository.RepositoryErrorCode
import com.example.gym.domain.repository.RepositoryResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class RoutineRepositoryImpl : RoutineRepository {

    private val routines = MutableStateFlow<List<Routine>>(emptyList())
    private val cardioRoutines = MutableStateFlow<List<CardioRoutine>>(emptyList())
    private val lastError = MutableStateFlow<RepositoryError?>(null)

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
                reportError<Unit>(RepositoryErrorCode.INVALID_DATA, e.message ?: "Invalid routine data")
                saveStringDataAtomically("saved_routines_data_corrupt", jsonStr)
                removeStringDataAtomically("saved_routines_data")
            }
        }
    }

    private fun saveToPrefs(
        strength: List<Routine> = routines.value,
        cardio: List<CardioRoutine> = cardioRoutines.value
    ): RepositoryResult<Unit> {
        return try {
            val jsonStr = com.example.gym.data.serialization.RoutineSerializer.serializeData(
                strength,
                cardio
            )
            if (saveStringDataAtomically("saved_routines_data", jsonStr)) {
                lastError.value = null
                RepositoryResult.Success(Unit)
            } else {
                reportError(RepositoryErrorCode.PERSISTENCE_FAILED, "Unable to persist routines")
            }
        } catch (e: Exception) {
            reportError(RepositoryErrorCode.SERIALIZATION_FAILED, e.message ?: "Unable to serialize routines")
        }
    }

    override fun getRoutines(): Flow<List<Routine>> = routines

    override fun getRoutinesByType(type: RoutineType): Flow<List<Routine>> =
        routines.map { list -> list.filter { it.type == type } }

    override fun getRoutineById(id: String): Flow<Routine?> =
        routines.map { list -> list.find { it.id == id } }

    override suspend fun createRoutine(routine: Routine) {
        val updated = routines.value + routine
        if (saveToPrefs(updated, cardioRoutines.value) is RepositoryResult.Success) routines.value = updated
    }

    override suspend fun updateRoutine(routine: Routine) {
        val updated = routines.value.map { existing ->
            if (existing.id == routine.id) {
                routine.copy(createdAt = existing.createdAt, updatedAt = currentTimeMillis())
            } else {
                existing
            }
        }
        if (saveToPrefs(updated, cardioRoutines.value) is RepositoryResult.Success) routines.value = updated
    }

    override suspend fun deleteRoutine(id: String) {
        val updated = routines.value.filter { it.id != id }
        if (saveToPrefs(updated, cardioRoutines.value) is RepositoryResult.Success) routines.value = updated
    }

    override fun getCardioRoutines(): Flow<List<CardioRoutine>> = cardioRoutines

    override fun getCardioRoutineById(id: String): Flow<CardioRoutine?> =
        cardioRoutines.map { list -> list.find { it.id == id } }

    override fun getLastError(): Flow<RepositoryError?> = lastError

    override suspend fun createCardioRoutine(routine: CardioRoutine) {
        val updated = cardioRoutines.value + routine
        if (saveToPrefs(routines.value, updated) is RepositoryResult.Success) cardioRoutines.value = updated
    }

    override suspend fun updateCardioRoutine(routine: CardioRoutine) {
        val updated = cardioRoutines.value.map { if (it.id == routine.id) routine else it }
        if (saveToPrefs(routines.value, updated) is RepositoryResult.Success) cardioRoutines.value = updated
    }

    override suspend fun deleteCardioRoutine(id: String) {
        val updated = cardioRoutines.value.filter { it.id != id }
        if (saveToPrefs(routines.value, updated) is RepositoryResult.Success) cardioRoutines.value = updated
    }

    override suspend fun replaceAllRoutines(
        strengthRoutines: List<Routine>,
        cardioRoutines: List<CardioRoutine>
    ): RepositoryResult<Unit> {
        val result = saveToPrefs(strengthRoutines, cardioRoutines)
        if (result is RepositoryResult.Success) {
            routines.value = strengthRoutines
            this.cardioRoutines.value = cardioRoutines
        }
        return result
    }

    override suspend fun clearAllData() {
        if (saveToPrefs(emptyList(), emptyList()) is RepositoryResult.Success) {
            routines.value = emptyList()
            cardioRoutines.value = emptyList()
        }
    }

    private fun <T> reportError(code: RepositoryErrorCode, message: String): RepositoryResult<T> {
        val error = RepositoryError(code, message)
        lastError.value = error
        println("IronPulse routine repository error [$code]: $message")
        return RepositoryResult.Failure(error)
    }
}
