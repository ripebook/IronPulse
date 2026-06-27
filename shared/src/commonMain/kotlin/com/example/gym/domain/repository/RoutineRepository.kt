package com.example.gym.domain.repository

import com.example.gym.domain.model.CardioRoutine
import com.example.gym.domain.model.Routine
import com.example.gym.domain.model.RoutineType
import kotlinx.coroutines.flow.Flow

interface RoutineRepository {
    fun getRoutines(): Flow<List<Routine>>
    fun getRoutinesByType(type: RoutineType): Flow<List<Routine>>
    fun getRoutineById(id: String): Flow<Routine?>
    suspend fun createRoutine(routine: Routine)
    suspend fun updateRoutine(routine: Routine)
    suspend fun deleteRoutine(id: String)

    fun getCardioRoutines(): Flow<List<CardioRoutine>>
    fun getCardioRoutineById(id: String): Flow<CardioRoutine?>
    suspend fun createCardioRoutine(routine: CardioRoutine)
    suspend fun updateCardioRoutine(routine: CardioRoutine)
    suspend fun deleteCardioRoutine(id: String)
    suspend fun clearAllData()
}
