package com.threshwallet.app.data.local.security

import android.util.Log
import com.threshwallet.app.domain.model.auth.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages the authentication state of the application
 */
@Singleton
class AuthStateManager @Inject constructor() {

    companion object {
        private const val TAG = "AuthStateManager"
    }

    private val _authState = MutableStateFlow<AuthState>(AuthState.Locked)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    /**
     * Set state to not setup (first time user)
     */
    fun setNotSetup() {
        Log.d(TAG, "Auth state: NotSetup")
        _authState.value = AuthState.NotSetup
    }

    /**
     * Set state to locked (requires authentication)
     */
    fun setLocked() {
        Log.d(TAG, "Auth state: Locked")
        _authState.value = AuthState.Locked
    }

    /**
     * Set state to authenticated
     */
    fun setAuthenticated() {
        Log.d(TAG, "Auth state: Authenticated")
        _authState.value = AuthState.Authenticated
    }

    /**
     * Set state to failed with attempt count
     */
    fun setFailed(attempts: Int) {
        Log.d(TAG, "Auth state: Failed (attempts: $attempts)")
        _authState.value = AuthState.Failed(attempts = attempts)
    }

    /**
     * Check if currently authenticated
     */
    fun isAuthenticated(): Boolean {
        return _authState.value == AuthState.Authenticated
    }

    /**
     * Check if PIN setup is required
     */
    fun requiresSetup(): Boolean {
        return _authState.value == AuthState.NotSetup
    }

    /**
     * Check if locked out due to too many attempts
     */
    fun isLockedOut(): Boolean {
        val state = _authState.value
        return state is AuthState.Failed && state.isLockedOut
    }

    /**
     * Get current failed attempts (if in failed state)
     */
    fun getCurrentAttempts(): Int {
        val state = _authState.value
        return if (state is AuthState.Failed) state.attempts else 0
    }
}
