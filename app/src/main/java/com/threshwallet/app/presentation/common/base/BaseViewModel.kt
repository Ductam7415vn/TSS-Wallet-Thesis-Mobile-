package com.threshwallet.app.presentation.common.base

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.threshwallet.app.domain.usecase.base.Result
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Base ViewModel class providing common functionality
 */
abstract class BaseViewModel : ViewModel() {

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /**
     * Global exception handler for coroutines
     */
    protected val exceptionHandler = CoroutineExceptionHandler { _, exception ->
        handleException(exception)
    }

    /**
     * Launch coroutine with loading state management
     */
    protected fun launchWithLoading(
        showLoading: Boolean = true,
        block: suspend () -> Unit
    ) {
        viewModelScope.launch(exceptionHandler) {
            try {
                if (showLoading) _isLoading.value = true
                block()
            } finally {
                if (showLoading) _isLoading.value = false
            }
        }
    }

    /**
     * Handle use case result and update UI state
     */
    protected suspend fun <T> handleResult(
        result: Result<T>,
        onSuccess: (T) -> Unit,
        onError: ((Exception) -> Unit)? = null
    ) {
        when (result) {
            is Result.Success -> {
                _error.value = null
                onSuccess(result.data)
            }
            is Result.Error -> {
                val errorMessage = result.exception.message ?: "Unknown error occurred"
                _error.value = errorMessage
                onError?.invoke(result.exception) ?: handleException(result.exception)
            }
        }
    }

    /**
     * Handle exceptions globally
     */
    protected open fun handleException(exception: Throwable) {
        _error.value = exception.message ?: "An unexpected error occurred"
        // Log exception
        exception.printStackTrace()
    }

    /**
     * Clear error state
     */
    fun clearError() {
        _error.value = null
    }
}

/**
 * Example Usage:
 *
 * class UserViewModel @Inject constructor(
 *     private val getUsersUseCase: GetUsersUseCase
 * ) : BaseViewModel() {
 *
 *     private val _usersState = MutableStateFlow<UIState<List<User>>>(UIState.Idle)
 *     val usersState: StateFlow<UIState<List<User>>> = _usersState.asStateFlow()
 *
 *     fun loadUsers() {
 *         launchWithLoading {
 *             _usersState.value = UIState.Loading
 *             val result = getUsersUseCase(Unit)
 *             handleResult(
 *                 result = result,
 *                 onSuccess = { users ->
 *                     _usersState.value = UIState.Success(users)
 *                 },
 *                 onError = { exception ->
 *                     _usersState.value = UIState.Error(exception.message ?: "Failed to load users")
 *                 }
 *             )
 *         }
 *     }
 * }
 */
