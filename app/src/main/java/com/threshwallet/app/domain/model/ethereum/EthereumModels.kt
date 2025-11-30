package com.threshwallet.app.domain.model.ethereum

import java.math.BigDecimal
import java.math.BigInteger

/**
 * Wallet balance information
 */
data class WalletBalance(
    val address: String,
    val balanceWei: BigInteger,
    val balanceEth: BigDecimal,
    val formattedBalance: String,
    val networkName: String
)

/**
 * Ethereum transaction to be signed
 */
data class EthTransaction(
    val from: String,
    val to: String,
    val value: BigInteger,           // Amount in Wei
    val gasPrice: BigInteger,
    val gasLimit: BigInteger,
    val nonce: BigInteger,
    val chainId: Long,
    val data: String = ""            // For contract calls
) {
    /**
     * Get the raw transaction hash to be signed by TSS
     */
    fun getSigningHash(): ByteArray {
        // RLP encode the transaction and hash it
        // This will be implemented using web3j
        return byteArrayOf()
    }

    /**
     * Calculate total cost (value + gas)
     */
    fun totalCost(): BigInteger {
        return value + (gasPrice * gasLimit)
    }
}

/**
 * Signed Ethereum transaction ready for broadcast
 */
data class SignedEthTransaction(
    val rawTransaction: String,      // RLP encoded signed tx (hex with 0x)
    val transactionHash: String,     // Transaction hash
    val from: String,
    val to: String,
    val value: BigInteger,
    val gasPrice: BigInteger,
    val gasLimit: BigInteger,
    val nonce: BigInteger
)

/**
 * Transaction receipt after broadcast
 */
data class TransactionReceipt(
    val transactionHash: String,
    val blockNumber: BigInteger?,
    val blockHash: String?,
    val from: String,
    val to: String?,
    val gasUsed: BigInteger,
    val status: TransactionStatus,
    val confirmations: Int = 0
)

/**
 * Transaction status
 */
sealed class TransactionStatus {
    data object Pending : TransactionStatus()
    data object Success : TransactionStatus()
    data object Failed : TransactionStatus()
    data class Unknown(val statusCode: String) : TransactionStatus()

    companion object {
        fun fromStatusCode(code: String?): TransactionStatus {
            return when (code) {
                null -> Pending
                "0x1" -> Success
                "0x0" -> Failed
                else -> Unknown(code)
            }
        }
    }
}

/**
 * Network information
 */
data class NetworkInfo(
    val chainId: Long,
    val networkName: String,
    val latestBlockNumber: BigInteger,
    val gasPrice: BigInteger,
    val isConnected: Boolean
)

/**
 * Gas estimation result
 */
data class GasEstimation(
    val estimatedGas: BigInteger,
    val gasPrice: BigInteger,
    val totalCostWei: BigInteger,
    val totalCostEth: BigDecimal
)

/**
 * Transaction history item
 */
data class TransactionHistoryItem(
    val hash: String,
    val from: String,
    val to: String?,
    val value: BigInteger,
    val gasUsed: BigInteger?,
    val blockNumber: BigInteger?,
    val timestamp: Long?,
    val status: TransactionStatus,
    val isIncoming: Boolean
)
