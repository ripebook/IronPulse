package com.example.gym.domain.repository

enum class RepositoryErrorCode {
    ACTIVE_WORKOUT_EXISTS,
    ACTIVE_WORKOUT_NOT_FOUND,
    SESSION_MISMATCH,
    INVALID_DATA,
    SERIALIZATION_FAILED,
    PERSISTENCE_FAILED
}

data class RepositoryError(
    val code: RepositoryErrorCode,
    val technicalMessage: String
)

sealed interface RepositoryResult<out T> {
    data class Success<T>(val value: T) : RepositoryResult<T>
    data class Failure(val error: RepositoryError) : RepositoryResult<Nothing>
}

inline fun <T> RepositoryResult<T>.onSuccess(block: (T) -> Unit): RepositoryResult<T> {
    if (this is RepositoryResult.Success) block(value)
    return this
}
