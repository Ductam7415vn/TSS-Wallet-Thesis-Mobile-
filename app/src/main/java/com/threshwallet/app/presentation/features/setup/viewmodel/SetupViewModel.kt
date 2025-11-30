package com.threshwallet.app.presentation.features.setup.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.usecase.tss.KeyGenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Setup/KeyGen ViewModel
 */
@HiltViewModel
class SetupViewModel @Inject constructor(
    private val keyGenUseCase: KeyGenUseCase
) : ViewModel() {

    companion object {
        private const val TAG = "SetupViewModel"
    }

    private val _setupState = MutableStateFlow<SetupState>(SetupState.Idle)
    val setupState: StateFlow<SetupState> = _setupState.asStateFlow()

    init {
        checkExistingKeyShare()
    }

    /**
     * Check if there's an existing key share
     */
    private fun checkExistingKeyShare() {
        viewModelScope.launch {
            try {
                val hasShare = keyGenUseCase.hasExistingKeyShare(AppConfig.DEFAULT_PARTY_ID)
                if (hasShare) {
                    val shareResult = keyGenUseCase.getExistingKeyShare(AppConfig.DEFAULT_PARTY_ID)
                    shareResult.getOrNull()?.let { keyShare ->
                        _setupState.value = SetupState.HasExistingKey(keyShare)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error checking existing key: ${e.message}")
            }
        }
    }

    /**
     * Start KeyGen process
     */
    fun startKeyGen(
        partyId: String = AppConfig.DEFAULT_PARTY_ID,
        walletId: String = "wallet1"
    ) {
        viewModelScope.launch {
            try {
                _setupState.value = SetupState.KeyGenInProgress(progress = 0)
                Log.d(TAG, "Starting KeyGen for $partyId...")

                val result = keyGenUseCase.executeKeyGen(
                    partyId = partyId,
                    walletId = walletId,
                    threshold = AppConfig.DEFAULT_THRESHOLD,
                    parties = AppConfig.DEFAULT_PARTIES,
                    partyIds = AppConfig.DEFAULT_PARTY_IDS.split(","),
                    onProgress = { progress ->
                        _setupState.value = SetupState.KeyGenInProgress(progress)
                    }
                )

                if (result.isSuccess) {
                    val keyShare = result.getOrNull()!!
                    _setupState.value = SetupState.KeyGenSuccess(keyShare)
                    Log.d(TAG, "KeyGen success!")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Unknown error"
                    _setupState.value = SetupState.KeyGenFailed(error)
                    Log.e(TAG, "KeyGen failed: $error")
                }
            } catch (e: Exception) {
                _setupState.value = SetupState.KeyGenFailed(e.message ?: "Unknown error")
                Log.e(TAG, "Exception: ${e.message}", e)
            }
        }
    }

    /**
     * Reset to idle state
     */
    fun resetState() {
        _setupState.value = SetupState.Idle
    }
}

/**
 * Setup state sealed class
 */
sealed class SetupState {
    data object Idle : SetupState()
    data class HasExistingKey(val keyShare: KeyShare) : SetupState()
    data class KeyGenInProgress(val progress: Int = 0) : SetupState()
    data class KeyGenSuccess(val keyShare: KeyShare) : SetupState()
    data class KeyGenFailed(val error: String) : SetupState()
}
