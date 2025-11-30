package com.threshwallet.app.presentation.common.base

/**
 * Sealed class representing different UI states
 * Use this to manage loading, success, and error states in ViewModels
 *
 * @param T Data type for success state
 */
sealed class UIState<out T> {
    /**
     * Initial/Idle state
     */
    data object Idle : UIState<Nothing>()

    /**
     * Loading state - show progress indicator
     */
    data object Loading : UIState<Nothing>()

    /**
     * Success state with data
     */
    data class Success<T>(val data: T) : UIState<T>()

    /**
     * Error state with message
     */
    data class Error(val message: String, val exception: Exception? = null) : UIState<Nothing>()

    /**
     * Check if state is loading
     */
    val isLoading: Boolean
        get() = this is Loading

    /**
     * Check if state is success
     */
    val isSuccess: Boolean
        get() = this is Success

    /**
     * Check if state is error
     */
    val isError: Boolean
        get() = this is Error

    /**
     * Get data if success, null otherwise
     */
    fun getOrNull(): T? = when (this) {
        is Success -> data
        else -> null
    }
}

/**
 * Extension function to handle UI state
 */
inline fun <T> UIState<T>.onLoading(action: () -> Unit): UIState<T> {
    if (this is UIState.Loading) {
        action()
    }
    return this
}

inline fun <T> UIState<T>.onSuccess(action: (T) -> Unit): UIState<T> {
    if (this is UIState.Success) {
        action(data)
    }
    return this
}

inline fun <T> UIState<T>.onError(action: (String, Exception?) -> Unit): UIState<T> {
    if (this is UIState.Error) {
        action(message, exception)
    }
    return this
}

/**
 * Example Usage in Fragment/Activity:
 *
 * viewModel.userState.observe(viewLifecycleOwner) { state ->
 *     state
 *         .onLoading {
 *             binding.progressBar.isVisible = true
 *         }
 *         .onSuccess { user ->
 *             binding.progressBar.isVisible = false
 *             displayUser(user)
 *         }
 *         .onError { message, _ ->
 *             binding.progressBar.isVisible = false
 *             Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
 *         }
 * }
 */
