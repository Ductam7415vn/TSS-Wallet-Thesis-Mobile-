package com.threshwallet.app.domain.model.auth

/**
 * Represents the authentication state of the application
 */
sealed class AuthState {
    /**
     * No PIN has been set up yet - first time user
     */
    object NotSetup : AuthState()

    /**
     * App is locked and requires authentication
     */
    object Locked : AuthState()

    /**
     * User has successfully authenticated
     */
    object Authenticated : AuthState()

    /**
     * Authentication failed with attempt count
     * @param attempts Current number of failed attempts
     * @param maxAttempts Maximum allowed attempts before lockout
     */
    data class Failed(
        val attempts: Int,
        val maxAttempts: Int = MAX_ATTEMPTS
    ) : AuthState() {
        val remainingAttempts: Int get() = maxAttempts - attempts
        val isLockedOut: Boolean get() = attempts >= maxAttempts
    }

    companion object {
        const val MAX_ATTEMPTS = 5
    }
}

/**
 * Result of PIN validation
 */
sealed class PinValidationResult {
    object Success : PinValidationResult()
    data class InvalidPin(val attempts: Int, val maxAttempts: Int) : PinValidationResult()
    object LockedOut : PinValidationResult()
}

/**
 * Result of biometric authentication
 */
sealed class BiometricResult {
    object Success : BiometricResult()
    object NotAvailable : BiometricResult()
    object NotEnrolled : BiometricResult()
    object HardwareUnavailable : BiometricResult()
    data class Error(val errorCode: Int, val errorMessage: String) : BiometricResult()
    object Cancelled : BiometricResult()
}
