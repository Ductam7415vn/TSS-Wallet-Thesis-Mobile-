package com.threshwallet.app.domain.usecase.auth

import com.threshwallet.app.domain.model.auth.AuthState
import com.threshwallet.app.domain.model.auth.PinValidationResult
import com.threshwallet.app.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Use case for validating PIN during unlock
 */
class ValidatePinUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    /**
     * Validate the entered PIN
     * @param pin The PIN entered by user
     * @return PinValidationResult indicating success or failure
     */
    suspend operator fun invoke(pin: String): PinValidationResult {
        // Check if already locked out
        val currentAttempts = authRepository.getFailedAttempts()
        if (currentAttempts >= AuthState.MAX_ATTEMPTS) {
            return PinValidationResult.LockedOut
        }

        // Validate PIN
        val result = authRepository.validatePin(pin)

        // Update auth state based on result
        when (result) {
            is PinValidationResult.Success -> {
                authRepository.resetFailedAttempts()
                authRepository.setAuthenticated()
            }
            is PinValidationResult.InvalidPin -> {
                authRepository.setFailed(result.attempts)
            }
            is PinValidationResult.LockedOut -> {
                authRepository.setFailed(AuthState.MAX_ATTEMPTS)
            }
        }

        return result
    }
}
