package com.threshwallet.app.domain.usecase.auth

import com.threshwallet.app.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Use case for setting up a new PIN
 */
class SetupPinUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    /**
     * Set up a new PIN
     * @param pin The PIN to set (must be 4-6 digits)
     * @return Result indicating success or failure with error message
     */
    suspend operator fun invoke(pin: String): Result<Unit> {
        // Validate PIN format
        if (!isValidPinFormat(pin)) {
            return Result.failure(IllegalArgumentException("PIN must be 4-6 digits"))
        }

        return authRepository.setupPin(pin)
    }

    /**
     * Validate that PIN is in correct format
     */
    private fun isValidPinFormat(pin: String): Boolean {
        return pin.length in 4..6 && pin.all { it.isDigit() }
    }
}
