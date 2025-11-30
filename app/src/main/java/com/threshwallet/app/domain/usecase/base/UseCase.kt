package com.threshwallet.app.domain.usecase.base

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Base class for all use cases
 * Use cases encapsulate business logic and orchestrate data flow between
 * repository and presentation layers
 *
 * @param P Parameters type
 * @param R Return type
 */
abstract class UseCase<in P, out R>(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    /**
     * Execute the use case with given parameters
     */
    suspend operator fun invoke(params: P): Result<R> {
        return try {
            withContext(dispatcher) {
                Result.Success(execute(params))
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    /**
     * Implement business logic here
     */
    @Throws(Exception::class)
    protected abstract suspend fun execute(params: P): R
}

/**
 * Base class for use cases that don't require parameters
 */
abstract class NoParamsUseCase<out R>(
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) {

    suspend operator fun invoke(): Result<R> {
        return try {
            withContext(dispatcher) {
                Result.Success(execute())
            }
        } catch (e: Exception) {
            Result.Error(e)
        }
    }

    @Throws(Exception::class)
    protected abstract suspend fun execute(): R
}

/**
 * Result wrapper for use case return values
 */
sealed class Result<out T> {
    data class Success<out T>(val data: T) : Result<T>()
    data class Error(val exception: Exception) : Result<Nothing>()

    val isSuccess: Boolean
        get() = this is Success

    val isError: Boolean
        get() = this is Error

    fun getOrNull(): T? = when (this) {
        is Success -> data
        is Error -> null
    }

    fun exceptionOrNull(): Exception? = when (this) {
        is Success -> null
        is Error -> exception
    }
}

/**
 * Extension function to handle result
 */
inline fun <T> Result<T>.onSuccess(action: (T) -> Unit): Result<T> {
    if (this is Result.Success) {
        action(data)
    }
    return this
}

inline fun <T> Result<T>.onError(action: (Exception) -> Unit): Result<T> {
    if (this is Result.Error) {
        action(exception)
    }
    return this
}
