package com.threshwallet.app.presentation.features.wallet.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.ethereum.NetworkInfo
import com.threshwallet.app.domain.model.ethereum.WalletBalance
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.usecase.ethereum.EthereumUseCase
import com.threshwallet.app.domain.usecase.tss.KeyGenUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WalletViewModel @Inject constructor(
    private val keyGenUseCase: KeyGenUseCase,
    private val ethereumUseCase: EthereumUseCase
) : ViewModel() {

    companion object {
        private const val TAG = "WalletViewModel"
    }

    private val _keyShare = MutableStateFlow<KeyShare?>(null)
    val keyShare: StateFlow<KeyShare?> = _keyShare.asStateFlow()

    private val _balanceState = MutableStateFlow<BalanceState>(BalanceState.Idle)
    val balanceState: StateFlow<BalanceState> = _balanceState.asStateFlow()

    private val _networkState = MutableStateFlow<NetworkState>(NetworkState.Disconnected)
    val networkState: StateFlow<NetworkState> = _networkState.asStateFlow()

    init {
        loadKeyShare()
        checkNetwork()
    }

    private fun loadKeyShare() {
        viewModelScope.launch {
            // Try to get existing key share for the default party ID
            val result = keyGenUseCase.getExistingKeyShare(AppConfig.DEFAULT_PARTY_ID)
            result.getOrNull()?.let { share ->
                _keyShare.value = share
                // Load balance once we have the address
                loadBalance(share.publicAddress)
            }
        }
    }

    private fun checkNetwork() {
        viewModelScope.launch {
            _networkState.value = NetworkState.Checking
            val result = ethereumUseCase.checkConnection()
            _networkState.value = result.fold(
                onSuccess = { NetworkState.Connected(it) },
                onFailure = { NetworkState.Error(it.message ?: "Connection failed") }
            )
        }
    }

    private fun loadBalance(address: String) {
        viewModelScope.launch {
            _balanceState.value = BalanceState.Loading
            Log.d(TAG, "Loading balance for: $address")

            val result = ethereumUseCase.getBalance(address)
            _balanceState.value = result.fold(
                onSuccess = { balance ->
                    Log.d(TAG, "Balance loaded: ${balance.formattedBalance}")
                    BalanceState.Loaded(balance)
                },
                onFailure = { error ->
                    Log.e(TAG, "Failed to load balance: ${error.message}")
                    BalanceState.Error(error.message ?: "Failed to load balance")
                }
            )
        }
    }

    fun refreshKeyShare() {
        loadKeyShare()
    }

    fun refreshBalance() {
        _keyShare.value?.let { share ->
            loadBalance(share.publicAddress)
        }
    }

    fun refreshAll() {
        checkNetwork()
        refreshKeyShare()
    }

    /**
     * Get explorer URL for the current wallet address
     */
    fun getAddressExplorerUrl(): String? {
        return _keyShare.value?.let { share ->
            ethereumUseCase.getAddressExplorerUrl(share.publicAddress)
        }
    }
}

/**
 * Balance loading state
 */
sealed class BalanceState {
    data object Idle : BalanceState()
    data object Loading : BalanceState()
    data class Loaded(val balance: WalletBalance) : BalanceState()
    data class Error(val message: String) : BalanceState()
}

/**
 * Network connection state
 */
sealed class NetworkState {
    data object Disconnected : NetworkState()
    data object Checking : NetworkState()
    data class Connected(val info: NetworkInfo) : NetworkState()
    data class Error(val message: String) : NetworkState()
}
