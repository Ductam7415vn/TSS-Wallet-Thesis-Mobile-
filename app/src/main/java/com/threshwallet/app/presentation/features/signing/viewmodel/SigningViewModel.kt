package com.threshwallet.app.presentation.features.signing.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.model.tss.Signature
import com.threshwallet.app.domain.usecase.tss.KeyGenUseCase
import com.threshwallet.app.domain.usecase.tss.SigningUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SigningViewModel @Inject constructor(
    private val signingUseCase: SigningUseCase,
    private val keyGenUseCase: KeyGenUseCase
) : ViewModel() {

    companion object {
        private const val TAG = "SigningViewModel"
    }

    private val _signingState = MutableStateFlow<SigningState>(SigningState.Idle)
    val signingState: StateFlow<SigningState> = _signingState.asStateFlow()

    private val _keyShare = MutableStateFlow<KeyShare?>(null)
    val keyShare: StateFlow<KeyShare?> = _keyShare.asStateFlow()

    private val _messageToSign = MutableStateFlow("")
    val messageToSign: StateFlow<String> = _messageToSign.asStateFlow()

    private val _verifyState = MutableStateFlow<VerifyState>(VerifyState.Idle)
    val verifyState: StateFlow<VerifyState> = _verifyState.asStateFlow()

    // Store the keygen session ID for signing
    private var keygenSessionId: String = ""

    // Store message hash for verification
    private var lastMessageHash: String = ""

    init {
        loadKeyShare()
    }

    private fun loadKeyShare() {
        viewModelScope.launch {
            try {
                val result = keyGenUseCase.getExistingKeyShare(AppConfig.DEFAULT_PARTY_ID)
                result.getOrNull()?.let { share ->
                    _keyShare.value = share
                    // Use actual sessionId from KeyGen
                    keygenSessionId = share.sessionId.ifEmpty { share.walletId }
                    Log.d(TAG, "Loaded key share: ${share.publicAddress}, SessionId: $keygenSessionId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error loading key share: ${e.message}")
            }
        }
    }

    fun updateMessage(message: String) {
        _messageToSign.value = message
    }

    /**
     * Sign a message using TSS
     */
    fun signMessage() {
        val message = _messageToSign.value
        if (message.isBlank()) {
            _signingState.value = SigningState.Error("Please enter a message to sign")
            return
        }

        if (_keyShare.value == null) {
            _signingState.value = SigningState.Error("No key share found. Please complete KeyGen first.")
            return
        }

        viewModelScope.launch {
            try {
                _signingState.value = SigningState.InProgress(0)
                Log.d(TAG, "Starting signing for message: $message")

                val result = signingUseCase.signMessage(
                    keygenSessionId = keygenSessionId,
                    message = message,
                    onProgress = { progress ->
                        _signingState.value = SigningState.InProgress(progress)
                    }
                )

                if (result.isSuccess) {
                    val signature = result.getOrNull()!!
                    _signingState.value = SigningState.Success(signature)
                    // Store message hash for verification
                    lastMessageHash = signature.messageHash
                    Log.d(TAG, "Signing success! Signature: ${signature.toEthereumFormat()}")
                    Log.d(TAG, "Message hash: $lastMessageHash")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Unknown error"
                    _signingState.value = SigningState.Error(error)
                    Log.e(TAG, "Signing failed: $error")
                }
            } catch (e: Exception) {
                _signingState.value = SigningState.Error(e.message ?: "Unknown error")
                Log.e(TAG, "Exception during signing: ${e.message}", e)
            }
        }
    }

    /**
     * Sign a raw hash (for transaction signing)
     */
    fun signHash(hash: String) {
        if (_keyShare.value == null) {
            _signingState.value = SigningState.Error("No key share found")
            return
        }

        viewModelScope.launch {
            try {
                _signingState.value = SigningState.InProgress(0)

                val result = signingUseCase.executeSigning(
                    keygenSessionId = keygenSessionId,
                    messageHash = hash,
                    onProgress = { progress ->
                        _signingState.value = SigningState.InProgress(progress)
                    }
                )

                if (result.isSuccess) {
                    val signature = result.getOrNull()!!
                    _signingState.value = SigningState.Success(signature)
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Unknown error"
                    _signingState.value = SigningState.Error(error)
                }
            } catch (e: Exception) {
                _signingState.value = SigningState.Error(e.message ?: "Unknown error")
            }
        }
    }

    fun resetState() {
        _signingState.value = SigningState.Idle
        _messageToSign.value = ""
    }

    fun getSignatureHistory() {
        viewModelScope.launch {
            val result = signingUseCase.getSignatureHistory()
            result.getOrNull()?.let { signatures ->
                Log.d(TAG, "Found ${signatures.size} signatures in history")
            }
        }
    }

    /**
     * Verify signature using backend API
     */
    fun verifySignature(signature: Signature) {
        viewModelScope.launch {
            try {
                _verifyState.value = VerifyState.Verifying
                Log.d(TAG, "Verifying signature...")
                Log.d(TAG, "KeyGen Session: $keygenSessionId")
                Log.d(TAG, "Message Hash: ${signature.messageHash}")
                Log.d(TAG, "Signature: ${signature.toHex()}")

                val result = signingUseCase.verifySignature(
                    keygenSessionId = keygenSessionId,
                    messageHash = signature.messageHash,
                    signature = signature.toHex()
                )

                if (result.isSuccess) {
                    val isValid = result.getOrNull() ?: false
                    _verifyState.value = if (isValid) {
                        VerifyState.Valid
                    } else {
                        VerifyState.Invalid
                    }
                    Log.d(TAG, "Verify result: $isValid")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Verification failed"
                    _verifyState.value = VerifyState.Error(error)
                    Log.e(TAG, "Verify error: $error")
                }
            } catch (e: Exception) {
                _verifyState.value = VerifyState.Error(e.message ?: "Unknown error")
                Log.e(TAG, "Verify exception: ${e.message}", e)
            }
        }
    }

    fun resetVerifyState() {
        _verifyState.value = VerifyState.Idle
    }
}

/**
 * States for signing flow
 */
sealed class SigningState {
    data object Idle : SigningState()
    data class InProgress(val progress: Int) : SigningState()
    data class Success(val signature: Signature) : SigningState()
    data class Error(val message: String) : SigningState()
}

/**
 * States for verification
 */
sealed class VerifyState {
    data object Idle : VerifyState()
    data object Verifying : VerifyState()
    data object Valid : VerifyState()
    data object Invalid : VerifyState()
    data class Error(val message: String) : VerifyState()
}
