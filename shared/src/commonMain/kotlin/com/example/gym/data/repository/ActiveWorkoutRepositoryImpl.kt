package com.example.gym.data.repository

import com.example.gym.core.util.getStringData
import com.example.gym.core.util.removeStringDataAtomically
import com.example.gym.core.util.saveStringDataAtomically
import com.example.gym.data.serialization.ActiveWorkoutSnapshotCodec
import com.example.gym.data.serialization.SnapshotDecodeResult
import com.example.gym.domain.model.ActiveWorkoutSnapshot
import com.example.gym.domain.repository.ActiveWorkoutRepository
import com.example.gym.domain.repository.RepositoryError
import com.example.gym.domain.repository.RepositoryErrorCode
import com.example.gym.domain.repository.RepositoryResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ActiveWorkoutRepositoryImpl : ActiveWorkoutRepository {
    private val mutex = Mutex()
    private val activeWorkout = MutableStateFlow<ActiveWorkoutSnapshot?>(null)
    private val lastError = MutableStateFlow<RepositoryError?>(null)

    init {
        loadPersistedSnapshot()
    }

    override fun observe(): StateFlow<ActiveWorkoutSnapshot?> = activeWorkout.asStateFlow()

    override fun observeLastError(): StateFlow<RepositoryError?> = lastError.asStateFlow()

    override suspend fun create(
        snapshot: ActiveWorkoutSnapshot,
        replaceExisting: Boolean
    ): RepositoryResult<ActiveWorkoutSnapshot> = mutex.withLock {
        val current = activeWorkout.value
        if (current != null && current.sessionId != snapshot.sessionId && !replaceExisting) {
            return@withLock failure(
                RepositoryErrorCode.ACTIVE_WORKOUT_EXISTS,
                "An active workout already exists"
            )
        }
        persist(snapshot)
    }

    override suspend fun update(
        sessionId: String,
        transform: (ActiveWorkoutSnapshot) -> ActiveWorkoutSnapshot
    ): RepositoryResult<ActiveWorkoutSnapshot> = mutex.withLock {
        val current = activeWorkout.value ?: return@withLock failure(
            RepositoryErrorCode.ACTIVE_WORKOUT_NOT_FOUND,
            "No active workout exists"
        )
        if (current.sessionId != sessionId) {
            return@withLock failure(
                RepositoryErrorCode.SESSION_MISMATCH,
                "The active workout belongs to another session"
            )
        }
        val updated = try {
            transform(current)
        } catch (error: IllegalArgumentException) {
            return@withLock failure(
                RepositoryErrorCode.INVALID_DATA,
                error.message ?: "Invalid active workout update"
            )
        }
        if (updated.sessionId != sessionId) {
            return@withLock failure(
                RepositoryErrorCode.SESSION_MISMATCH,
                "An update cannot change the active session identifier"
            )
        }
        persist(updated)
    }

    override suspend fun complete(sessionId: String): RepositoryResult<Unit> = remove(sessionId)

    override suspend fun discard(sessionId: String): RepositoryResult<Unit> = remove(sessionId)

    private suspend fun remove(sessionId: String): RepositoryResult<Unit> = mutex.withLock {
        val current = activeWorkout.value ?: return@withLock RepositoryResult.Success(Unit)
        if (current.sessionId != sessionId) {
            return@withLock failure(
                RepositoryErrorCode.SESSION_MISMATCH,
                "The active workout belongs to another session"
            )
        }
        if (!removeStringDataAtomically(ACTIVE_WORKOUT_KEY)) {
            return@withLock failure(
                RepositoryErrorCode.PERSISTENCE_FAILED,
                "Unable to remove the active workout snapshot"
            )
        }
        activeWorkout.value = null
        lastError.value = null
        RepositoryResult.Success(Unit)
    }

    private fun persist(snapshot: ActiveWorkoutSnapshot): RepositoryResult<ActiveWorkoutSnapshot> {
        val encoded = try {
            ActiveWorkoutSnapshotCodec.encode(snapshot)
        } catch (error: Exception) {
            return failure(
                RepositoryErrorCode.SERIALIZATION_FAILED,
                error.message ?: "Unable to serialize the active workout snapshot"
            )
        }
        if (!saveStringDataAtomically(ACTIVE_WORKOUT_KEY, encoded)) {
            return failure(
                RepositoryErrorCode.PERSISTENCE_FAILED,
                "Unable to persist the active workout snapshot"
            )
        }
        activeWorkout.value = snapshot
        lastError.value = null
        return RepositoryResult.Success(snapshot)
    }

    private fun loadPersistedSnapshot() {
        val encoded = getStringData(ACTIVE_WORKOUT_KEY) ?: return
        when (val decoded = ActiveWorkoutSnapshotCodec.decode(encoded)) {
            is SnapshotDecodeResult.Success -> activeWorkout.value = decoded.snapshot
            is SnapshotDecodeResult.Failure -> {
                val error = RepositoryError(RepositoryErrorCode.INVALID_DATA, decoded.reason)
                lastError.value = error
                saveStringDataAtomically(CORRUPT_ACTIVE_WORKOUT_KEY, encoded)
                removeStringDataAtomically(ACTIVE_WORKOUT_KEY)
                println("IronPulse active workout recovery failed: ${decoded.reason}")
            }
        }
    }

    private fun <T> failure(code: RepositoryErrorCode, message: String): RepositoryResult<T> {
        val error = RepositoryError(code, message)
        lastError.value = error
        println("IronPulse persistence error [$code]: $message")
        return RepositoryResult.Failure(error)
    }

    private companion object {
        const val ACTIVE_WORKOUT_KEY = "active_workout_snapshot"
        const val CORRUPT_ACTIVE_WORKOUT_KEY = "active_workout_snapshot_corrupt"
    }
}
