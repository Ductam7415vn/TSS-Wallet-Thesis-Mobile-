package com.threshwallet.app.presentation.features.user.viewmodel

import androidx.lifecycle.viewModelScope
import com.threshwallet.app.domain.model.User
import com.threshwallet.app.domain.usecase.GetUsersUseCase
import com.threshwallet.app.presentation.common.base.BaseViewModel
import com.threshwallet.app.presentation.common.base.UIState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for User feature
 * Demonstrates Clean Architecture in action:
 * - ViewModel depends only on domain layer (UseCase)
 * - Uses UIState pattern for state management
 * - Handles UI logic and state transformations
 */
@HiltViewModel
class UserViewModel @Inject constructor(
    private val getUsersUseCase: GetUsersUseCase
) : BaseViewModel() {

    private val _usersState = MutableStateFlow<UIState<List<User>>>(UIState.Idle)
    val usersState: StateFlow<UIState<List<User>>> = _usersState.asStateFlow()

    init {
        // Load users when ViewModel is created
        loadUsers()
    }

    /**
     * Load users from repository via use case
     */
    fun loadUsers() {
        viewModelScope.launch(exceptionHandler) {
            _usersState.value = UIState.Loading

            val result = getUsersUseCase()

            handleResult(
                result = result,
                onSuccess = { users ->
                    if (users.isEmpty()) {
                        _usersState.value = UIState.Error("No users found")
                    } else {
                        _usersState.value = UIState.Success(users)
                    }
                },
                onError = { exception ->
                    _usersState.value = UIState.Error(
                        message = exception.message ?: "Failed to load users",
                        exception = exception
                    )
                }
            )
        }
    }

    /**
     * Retry loading users after error
     */
    fun retry() {
        loadUsers()
    }
}
