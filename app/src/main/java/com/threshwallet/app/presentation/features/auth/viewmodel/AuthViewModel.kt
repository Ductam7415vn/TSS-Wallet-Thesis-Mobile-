package com.threshwallet.app.presentation.features.auth.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.threshwallet.app.domain.model.auth.AuthState
import com.threshwallet.app.domain.model.auth.BiometricResult
import com.threshwallet.app.domain.model.auth.PinValidationResult
import com.threshwallet.app.domain.repository.AuthRepository
import com.threshwallet.app.domain.usecase.auth.BiometricAuthUseCase
import com.threshwallet.app.domain.usecase.auth.SetupPinUseCase
import com.threshwallet.app.domain.usecase.auth.ValidatePinUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for authentication screens
 */
@HiltViewModel
class AuthViewModel @Inject constructor(
    private val setupPinUseCase: SetupPinUseCase,
    private val validatePinUseCase: ValidatePinUseCase,
    private val biometricAuthUseCase: BiometricAuthUseCase,
    private val authRepository: AuthRepository
) : ViewModel() {

    companion object {
        const val PIN_LENGTH = 6
    }

    // Auth state from repository
    val authState: StateFlow<AuthState> = authRepository.authState

    // UI State for PIN setup
    private val _pinSetupState = MutableStateFlow<PinSetupState>(PinSetupState.EnterPin)
    val pinSetupState: StateFlow<PinSetupState> = _pinSetupState.asStateFlow()

    // Current PIN being entered
    private val _currentPin = MutableStateFlow("")
    val currentPin: StateFlow<String> = _currentPin.asStateFlow()

    // PIN for confirmation (during setup)
    private var pinToConfirm: String = ""

    // Events for one-time UI actions
    private val _events = MutableSharedFlow<AuthEvent>()
    val events: SharedFlow<AuthEvent> = _events.asSharedFlow()

    // Biometric availability
    private val _biometricAvailable = MutableStateFlow(false)
    val biometricAvailable: StateFlow<Boolean> = _biometricAvailable.asStateFlow()

    private val _biometricEnabled = MutableStateFlow(false)
    val biometricEnabled: StateFlow<Boolean> = _biometricEnabled.asStateFlow()

    init {
        checkBiometricStatus()
        checkInitialState()
    }

    private fun checkInitialState() {
        viewModelScope.launch {
            val isPinSetup = authRepository.isPinSetup()
            if (!isPinSetup) {
                // First time user - need to setup PIN
                _pinSetupState.value = PinSetupState.EnterPin
            }
        }
    }

    private fun checkBiometricStatus() {
        viewModelScope.launch {
            val availability = biometricAuthUseCase.checkBiometricAvailability()
            _biometricAvailable.value = availability == BiometricResult.Success
            _biometricEnabled.value = biometricAuthUseCase.isBiometricEnabled()
        }
    }

    // ========================================================================
    // PIN INPUT
    // ========================================================================

    fun onDigitEntered(digit: Char) {
        if (_currentPin.value.length < PIN_LENGTH) {
            _currentPin.value += digit

            // Auto-submit when PIN is complete (only for setup flow)
            if (_currentPin.value.length == PIN_LENGTH) {
                when (_pinSetupState.value) {
                    is PinSetupState.EnterPin -> onPinEntered()
                    is PinSetupState.ConfirmPin -> onConfirmPinEntered()
                    else -> { /* Do nothing - unlock flow handles this separately */ }
                }
            }
        }
    }

    /**
     * Called when digit is entered in UNLOCK screen
     * Separate from setup flow to avoid state confusion
     */
    fun onUnlockDigitEntered(digit: Char) {
        if (_currentPin.value.length < PIN_LENGTH) {
            _currentPin.value += digit

            // Auto-submit when PIN is complete
            if (_currentPin.value.length == PIN_LENGTH) {
                validatePin()
            }
        }
    }

    fun onBackspace() {
        if (_currentPin.value.isNotEmpty()) {
            _currentPin.value = _currentPin.value.dropLast(1)
        }
    }

    fun clearPin() {
        _currentPin.value = ""
    }

    // ========================================================================
    // PIN SETUP
    // ========================================================================

    private fun onPinEntered() {
        pinToConfirm = _currentPin.value
        _currentPin.value = ""
        _pinSetupState.value = PinSetupState.ConfirmPin
    }

    private fun onConfirmPinEntered() {
        viewModelScope.launch {
            if (_currentPin.value == pinToConfirm) {
                // PINs match, save it
                _pinSetupState.value = PinSetupState.Saving
                val result = setupPinUseCase(pinToConfirm)

                if (result.isSuccess) {
                    _pinSetupState.value = PinSetupState.Success
                    _events.emit(AuthEvent.PinSetupSuccess)

                    // Ask about biometric if available
                    if (_biometricAvailable.value) {
                        _pinSetupState.value = PinSetupState.AskBiometric
                    } else {
                        _events.emit(AuthEvent.NavigateToMain)
                    }
                } else {
                    _pinSetupState.value = PinSetupState.Error("Failed to save PIN")
                    _currentPin.value = ""
                }
            } else {
                // PINs don't match
                _pinSetupState.value = PinSetupState.Error("PINs do not match")
                _currentPin.value = ""
                pinToConfirm = ""

                // Go back to enter PIN
                viewModelScope.launch {
                    kotlinx.coroutines.delay(1500)
                    _pinSetupState.value = PinSetupState.EnterPin
                }
            }
        }
    }

    fun enableBiometric(enable: Boolean) {
        viewModelScope.launch {
            biometricAuthUseCase.enableBiometric(enable)
            _biometricEnabled.value = enable
            _events.emit(AuthEvent.NavigateToMain)
        }
    }

    // ========================================================================
    // PIN VALIDATION (Unlock)
    // ========================================================================

    private fun validatePin() {
        viewModelScope.launch {
            val result = validatePinUseCase(_currentPin.value)

            when (result) {
                is PinValidationResult.Success -> {
                    _events.emit(AuthEvent.UnlockSuccess)
                }
                is PinValidationResult.InvalidPin -> {
                    _currentPin.value = ""
                    _events.emit(
                        AuthEvent.UnlockFailed(
                            message = "Wrong PIN",
                            attemptsRemaining = result.maxAttempts - result.attempts
                        )
                    )
                }
                is PinValidationResult.LockedOut -> {
                    _currentPin.value = ""
                    _events.emit(AuthEvent.LockedOut)
                }
            }
        }
    }

    // ========================================================================
    // BIOMETRIC
    // ========================================================================

    fun onBiometricSuccess() {
        biometricAuthUseCase.onBiometricSuccess()
        viewModelScope.launch {
            _events.emit(AuthEvent.UnlockSuccess)
        }
    }

    fun onBiometricError(errorCode: Int, errorMessage: String) {
        viewModelScope.launch {
            _events.emit(AuthEvent.BiometricError(errorMessage))
        }
    }

    // ========================================================================
    // CHECK STATUS
    // ========================================================================

    suspend fun isPinSetup(): Boolean {
        return authRepository.isPinSetup()
    }

    suspend fun shouldShowBiometric(): Boolean {
        return _biometricAvailable.value && biometricAuthUseCase.isBiometricEnabled()
    }
}

/**
 * States for PIN setup flow
 */
sealed class PinSetupState {
    object EnterPin : PinSetupState()
    object ConfirmPin : PinSetupState()
    object Saving : PinSetupState()
    object Success : PinSetupState()
    object AskBiometric : PinSetupState()
    data class Error(val message: String) : PinSetupState()
}

/**
 * One-time events for UI
 */
sealed class AuthEvent {
    object PinSetupSuccess : AuthEvent()
    object NavigateToMain : AuthEvent()
    object UnlockSuccess : AuthEvent()
    data class UnlockFailed(val message: String, val attemptsRemaining: Int) : AuthEvent()
    object LockedOut : AuthEvent()
    data class BiometricError(val message: String) : AuthEvent()
}
