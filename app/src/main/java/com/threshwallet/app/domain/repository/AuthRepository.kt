package com.threshwallet.app.domain.repository

import com.threshwallet.app.domain.model.auth.AuthState
import com.threshwallet.app.domain.model.auth.BiometricResult
import com.threshwallet.app.domain.model.auth.PinValidationResult
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for authentication operations
 */
interface AuthRepository {

    /**
     * Get the current authentication state as a Flow
     */
    val authState: StateFlow<AuthState>

    // ========================================================================
    // PIN OPERATIONS
    // ========================================================================

    /**
     * Check if a PIN has been set up
     */
    suspend fun isPinSetup(): Boolean

    /**
     * Set up a new PIN
     * @param pin The PIN to set (4-6 digits)
     * @return Result indicating success or failure
     */
    suspend fun setupPin(pin: String): Result<Unit>

    /**
     * Validate the entered PIN
     * @param pin The PIN to validate
     * @return PinValidationResult indicating success or failure with attempt count
     */
    suspend fun validatePin(pin: String): PinValidationResult

    /**
     * Change the existing PIN
     * @param currentPin The current PIN for verification
     * @param newPin The new PIN to set
     * @return Result indicating success or failure
     */
    suspend fun changePin(currentPin: String, newPin: String): Result<Unit>

    /**
     * Reset failed attempts counter (called after successful auth)
     */
    suspend fun resetFailedAttempts()

    /**
     * Get current failed attempts count
     */
    suspend fun getFailedAttempts(): Int

    // ========================================================================
    // BIOMETRIC OPERATIONS
    // ========================================================================

    /**
     * Check if biometric authentication is available on this device
     */
    fun isBiometricAvailable(): Boolean

    /**
     * Check if biometric is enrolled on the device
     */
    fun isBiometricEnrolled(): Boolean

    /**
     * Check if user has enabled biometric authentication
     */
    suspend fun isBiometricEnabled(): Boolean

    /**
     * Enable or disable biometric authentication
     * @param enable Whether to enable biometric
     */
    suspend fun enableBiometric(enable: Boolean): Result<Unit>

    // ========================================================================
    // AUTH STATE OPERATIONS
    // ========================================================================

    /**
     * Set the authentication state to authenticated
     */
    fun setAuthenticated()

    /**
     * Set the authentication state to locked
     */
    fun setLocked()

    /**
     * Set the authentication state to failed
     * @param attempts Number of failed attempts
     */
    fun setFailed(attempts: Int)

    /**
     * Clear all authentication data (for logout/reset)
     */
    suspend fun clearAuthData(): Result<Unit>
}
