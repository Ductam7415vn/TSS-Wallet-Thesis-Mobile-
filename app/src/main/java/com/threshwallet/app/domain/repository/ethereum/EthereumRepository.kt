package com.threshwallet.app.domain.repository.ethereum

import com.threshwallet.app.domain.model.ethereum.*
import java.math.BigInteger

/**
 * Repository interface for Ethereum blockchain operations
 */
interface EthereumRepository {

    /**
     * Check if connected to Ethereum network
     */
    suspend fun isConnected(): Boolean

    /**
     * Get network information (chain ID, latest block, gas price)
     */
    suspend fun getNetworkInfo(): Result<NetworkInfo>

    /**
     * Get wallet balance
     * @param address Ethereum address (0x...)
     */
    suspend fun getBalance(address: String): Result<WalletBalance>

    /**
     * Get current gas price from network
     */
    suspend fun getGasPrice(): Result<BigInteger>

    /**
     * Estimate gas for a transaction
     * @param from Sender address
     * @param to Recipient address
     * @param value Amount in Wei
     * @param data Contract data (optional)
     */
    suspend fun estimateGas(
        from: String,
        to: String,
        value: BigInteger,
        data: String = ""
    ): Result<GasEstimation>

    /**
     * Get transaction count (nonce) for address
     * @param address Ethereum address
     */
    suspend fun getTransactionCount(address: String): Result<BigInteger>

    /**
     * Build unsigned transaction
     * @param from Sender address
     * @param to Recipient address
     * @param valueEth Amount in ETH (will be converted to Wei)
     */
    suspend fun buildTransaction(
        from: String,
        to: String,
        valueEth: String,
        gasPrice: BigInteger? = null,
        gasLimit: BigInteger? = null
    ): Result<EthTransaction>

    /**
     * Create signed transaction from TSS signature
     * @param transaction Unsigned transaction
     * @param r Signature R component (hex)
     * @param s Signature S component (hex)
     * @param v Recovery ID (27 or 28)
     */
    suspend fun createSignedTransaction(
        transaction: EthTransaction,
        r: String,
        s: String,
        v: Int
    ): Result<SignedEthTransaction>

    /**
     * Broadcast signed transaction to network
     * @param signedTransaction Signed transaction hex
     */
    suspend fun broadcastTransaction(signedTransaction: String): Result<String>

    /**
     * Wait for transaction confirmation
     * @param txHash Transaction hash
     * @param timeoutMs Timeout in milliseconds
     */
    suspend fun waitForConfirmation(
        txHash: String,
        timeoutMs: Long
    ): Result<TransactionReceipt>

    /**
     * Get transaction receipt
     * @param txHash Transaction hash
     */
    suspend fun getTransactionReceipt(txHash: String): Result<TransactionReceipt?>

    /**
     * Get transaction status
     * @param txHash Transaction hash
     */
    suspend fun getTransactionStatus(txHash: String): Result<TransactionStatus>

    /**
     * Get block explorer URL for transaction
     * @param txHash Transaction hash
     */
    fun getExplorerUrl(txHash: String): String

    /**
     * Get block explorer URL for address
     * @param address Ethereum address
     */
    fun getAddressExplorerUrl(address: String): String
}
