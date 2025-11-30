package com.threshwallet.app.presentation.features.send.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.ethereum.GasEstimation
import com.threshwallet.app.domain.model.ethereum.TransactionStatus
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.usecase.ethereum.EthereumUseCase
import com.threshwallet.app.domain.usecase.ethereum.SendProgress
import com.threshwallet.app.domain.usecase.ethereum.TransactionResult
import com.threshwallet.app.domain.usecase.tss.KeyGenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal
import javax.inject.Inject

@HiltViewModel
class SendViewModel @Inject constructor(
    private val keyGenUseCase: KeyGenUseCase,
    private val ethereumUseCase: EthereumUseCase
) : ViewModel() {

    companion object {
        private const val TAG = "SendViewModel"
    }

    private val _keyShare = MutableStateFlow<KeyShare?>(null)
    val keyShare: StateFlow<KeyShare?> = _keyShare.asStateFlow()

    private val _recipientAddress = MutableStateFlow("")
    val recipientAddress: StateFlow<String> = _recipientAddress.asStateFlow()

    private val _amount = MutableStateFlow("")
    val amount: StateFlow<String> = _amount.asStateFlow()

    private val _gasEstimation = MutableStateFlow<GasEstimationState>(GasEstimationState.Idle)
    val gasEstimation: StateFlow<GasEstimationState> = _gasEstimation.asStateFlow()

    private val _sendState = MutableStateFlow<SendState>(SendState.Idle)
    val sendState: StateFlow<SendState> = _sendState.asStateFlow()

    private val _validationError = MutableStateFlow<String?>(null)
    val validationError: StateFlow<String?> = _validationError.asStateFlow()

    init {
        loadKeyShare()
    }

    private fun loadKeyShare() {
        viewModelScope.launch {
            val result = keyGenUseCase.getExistingKeyShare(AppConfig.DEFAULT_PARTY_ID)
            result.getOrNull()?.let { share ->
                _keyShare.value = share
            }
        }
    }

    fun setRecipientAddress(address: String) {
        _recipientAddress.value = address
        _validationError.value = null
        // Re-estimate gas when address changes
        if (address.isValidEthereumAddress() && _amount.value.isNotBlank()) {
            estimateGas()
        }
    }

    fun setAmount(value: String) {
        _amount.value = value
        _validationError.value = null
        // Re-estimate gas when amount changes
        if (_recipientAddress.value.isValidEthereumAddress() && value.isNotBlank()) {
            estimateGas()
        }
    }

    fun estimateGas() {
        val from = _keyShare.value?.publicAddress ?: return
        val to = _recipientAddress.value
        val amountEth = _amount.value

        if (!to.isValidEthereumAddress()) {
            _validationError.value = "Invalid recipient address"
            return
        }

        if (amountEth.isBlank() || amountEth.toBigDecimalOrNull() == null) {
            _validationError.value = "Invalid amount"
            return
        }

        viewModelScope.launch {
            _gasEstimation.value = GasEstimationState.Loading
            Log.d(TAG, "Estimating gas for: $from -> $to, $amountEth ETH")

            val result = ethereumUseCase.estimateTransactionFee(from, to, amountEth)
            _gasEstimation.value = result.fold(
                onSuccess = { GasEstimationState.Loaded(it) },
                onFailure = { GasEstimationState.Error(it.message ?: "Estimation failed") }
            )
        }
    }

    fun sendTransaction() {
        val keyShare = _keyShare.value
        if (keyShare == null) {
            _validationError.value = "No key share found"
            return
        }

        val from = keyShare.publicAddress
        val to = _recipientAddress.value
        val amountEth = _amount.value

        // Validation
        if (!to.isValidEthereumAddress()) {
            _validationError.value = "Invalid recipient address"
            return
        }

        if (amountEth.isBlank()) {
            _validationError.value = "Please enter an amount"
            return
        }

        val amountDecimal = amountEth.toBigDecimalOrNull()
        if (amountDecimal == null || amountDecimal <= BigDecimal.ZERO) {
            _validationError.value = "Invalid amount"
            return
        }

        viewModelScope.launch {
            _sendState.value = SendState.InProgress(SendProgress.Building)
            Log.d(TAG, "Starting send: $from -> $to, $amountEth ETH")

            val result = ethereumUseCase.sendTransaction(
                keygenSessionId = keyShare.sessionId,
                from = from,
                to = to,
                amountEth = amountEth,
                onProgress = { progress ->
                    _sendState.value = SendState.InProgress(progress)
                }
            )

            _sendState.value = result.fold(
                onSuccess = { txResult ->
                    Log.d(TAG, "Transaction successful: ${txResult.transactionHash}")
                    SendState.Success(txResult)
                },
                onFailure = { error ->
                    Log.e(TAG, "Transaction failed: ${error.message}")
                    SendState.Error(error.message ?: "Transaction failed")
                }
            )
        }
    }

    fun resetState() {
        _sendState.value = SendState.Idle
        _recipientAddress.value = ""
        _amount.value = ""
        _gasEstimation.value = GasEstimationState.Idle
        _validationError.value = null
    }

    private fun String.isValidEthereumAddress(): Boolean {
        return this.matches(Regex("^0x[a-fA-F0-9]{40}$"))
    }

    private fun String.toBigDecimalOrNull(): BigDecimal? {
        return try {
            BigDecimal(this)
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Gas estimation state
 */
sealed class GasEstimationState {
    data object Idle : GasEstimationState()
    data object Loading : GasEstimationState()
    data class Loaded(val estimation: GasEstimation) : GasEstimationState()
    data class Error(val message: String) : GasEstimationState()
}

/**
 * Send transaction state
 */
sealed class SendState {
    data object Idle : SendState()
    data class InProgress(val progress: SendProgress) : SendState()
    data class Success(val result: TransactionResult) : SendState()
    data class Error(val message: String) : SendState()
}
