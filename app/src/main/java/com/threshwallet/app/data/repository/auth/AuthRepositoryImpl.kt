package com.threshwallet.app.data.repository.auth

import android.util.Log
import com.threshwallet.app.data.local.security.AuthStateManager
import com.threshwallet.app.data.local.security.BiometricHelper
import com.threshwallet.app.data.local.security.PinManager
import com.threshwallet.app.domain.model.auth.AuthState
import com.threshwallet.app.domain.model.auth.PinValidationResult
import com.threshwallet.app.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of AuthRepository
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val pinManager: PinManager,
    private val biometricHelper: BiometricHelper,
    private val authStateManager: AuthStateManager
) : AuthRepository {

    companion object {
        private const val TAG = "AuthRepository"
    }

    override val authState: StateFlow<AuthState> = authStateManager.authState

    // ========================================================================
    // PIN OPERATIONS
    // ========================================================================

    override suspend fun isPinSetup(): Boolean = withContext(Dispatchers.IO) {
        pinManager.isPinSet()
    }

    override suspend fun setupPin(pin: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val result = pinManager.savePin(pin)
            if (result.isSuccess) {
                authStateManager.setAuthenticated()
                Log.d(TAG, "PIN setup successful")
            }
            result
        } catch (e: Exception) {
            Log.e(TAG, "PIN setup failed", e)
            Result.failure(e)
        }
    }

    override suspend fun validatePin(pin: String): PinValidationResult = withContext(Dispatchers.IO) {
        // Check for lockout first
        val currentAttempts = pinManager.getFailedAttempts()
        if (currentAttempts >= AuthState.MAX_ATTEMPTS) {
            val remainingTime = pinManager.getRemainingLockoutTime()
            if (remainingTime > 0) {
                return@withContext PinValidationResult.LockedOut
            }
            // Lockout expired, reset
            pinManager.resetFailedAttempts()
        }

        // Verify PIN
        val isValid = pinManager.verifyPin(pin)

        if (isValid) {
            PinValidationResult.Success
        } else {
            val attempts = pinManager.getFailedAttempts()
            if (attempts >= AuthState.MAX_ATTEMPTS) {
                PinValidationResult.LockedOut
            } else {
                PinValidationResult.InvalidPin(attempts, AuthState.MAX_ATTEMPTS)
            }
        }
    }

    override suspend fun changePin(currentPin: String, newPin: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            // Verify current PIN first
            if (!pinManager.verifyPin(currentPin)) {
                return@withContext Result.failure(IllegalArgumentException("Current PIN is incorrect"))
            }

            // Set new PIN
            pinManager.savePin(newPin)
        } catch (e: Exception) {
            Log.e(TAG, "Change PIN failed", e)
            Result.failure(e)
        }
    }

    override suspend fun resetFailedAttempts() = withContext(Dispatchers.IO) {
        pinManager.resetFailedAttempts()
    }

    override suspend fun getFailedAttempts(): Int = withContext(Dispatchers.IO) {
        pinManager.getFailedAttempts()
    }

    // ========================================================================
    // BIOMETRIC OPERATIONS
    // ========================================================================

    override fun isBiometricAvailable(): Boolean {
        return biometricHelper.isBiometricAvailable()
    }

    override fun isBiometricEnrolled(): Boolean {
        return biometricHelper.isBiometricEnrolled()
    }

    override suspend fun isBiometricEnabled(): Boolean = withContext(Dispatchers.IO) {
        pinManager.isBiometricEnabled()
    }

    override suspend fun enableBiometric(enable: Boolean): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (enable && !biometricHelper.isBiometricAvailable()) {
                return@withContext Result.failure(
                    IllegalStateException("Biometric is not available on this device")
                )
            }
            pinManager.setBiometricEnabled(enable)
            Log.d(TAG, "Biometric ${if (enable) "enabled" else "disabled"}")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set biometric", e)
            Result.failure(e)
        }
    }

    // ========================================================================
    // AUTH STATE OPERATIONS
    // ========================================================================

    override fun setAuthenticated() {
        authStateManager.setAuthenticated()
    }

    override fun setLocked() {
        authStateManager.setLocked()
    }

    override fun setFailed(attempts: Int) {
        authStateManager.setFailed(attempts)
    }

    override suspend fun clearAuthData(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            pinManager.clearAll()
            authStateManager.setNotSetup()
            Log.d(TAG, "Auth data cleared")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear auth data", e)
            Result.failure(e)
        }
    }
}
