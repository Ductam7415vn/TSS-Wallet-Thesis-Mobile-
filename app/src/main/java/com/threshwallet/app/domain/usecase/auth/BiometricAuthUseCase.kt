package com.threshwallet.app.domain.usecase.auth

import com.threshwallet.app.domain.model.auth.BiometricResult
import com.threshwallet.app.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * Use case for biometric authentication
 */
class BiometricAuthUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    /**
     * Check if biometric authentication can be used
     * @return BiometricResult indicating availability status
     */
    fun checkBiometricAvailability(): BiometricResult {
        return when {
            !authRepository.isBiometricAvailable() -> BiometricResult.HardwareUnavailable
            !authRepository.isBiometricEnrolled() -> BiometricResult.NotEnrolled
            else -> BiometricResult.Success
        }
    }

    /**
     * Check if biometric is enabled by user
     */
    suspend fun isBiometricEnabled(): Boolean {
        return authRepository.isBiometricEnabled()
    }

    /**
     * Enable biometric authentication
     */
    suspend fun enableBiometric(enable: Boolean): Result<Unit> {
        return authRepository.enableBiometric(enable)
    }

    /**
     * Called when biometric authentication succeeds
     */
    fun onBiometricSuccess() {
        authRepository.setAuthenticated()
    }

    /**
     * Called when biometric authentication fails
     */
    fun onBiometricError(errorCode: Int, errorMessage: String): BiometricResult {
        return BiometricResult.Error(errorCode, errorMessage)
    }
}
