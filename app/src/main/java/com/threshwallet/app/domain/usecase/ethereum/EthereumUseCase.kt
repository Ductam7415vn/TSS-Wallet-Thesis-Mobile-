package com.threshwallet.app.domain.usecase.ethereum

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.ethereum.*
import com.threshwallet.app.domain.model.tss.Signature
import com.threshwallet.app.domain.repository.ethereum.EthereumRepository
import com.threshwallet.app.domain.usecase.tss.SigningUseCase
import java.math.BigDecimal
import java.math.BigInteger
import javax.inject.Inject

/**
 * UseCase for Ethereum blockchain operations
 *
 * Handles:
 * - Wallet balance checking
 * - Transaction building
 * - Transaction signing with TSS
 * - Transaction broadcasting
 */
class EthereumUseCase @Inject constructor(
    private val ethereumRepository: EthereumRepository,
    private val signingUseCase: SigningUseCase
) {
    companion object {
        private const val TAG = "EthereumUseCase"
    }

    /**
     * Check connection to Ethereum network
     */
    suspend fun checkConnection(): Result<NetworkInfo> {
        Log.d(TAG, "Checking network connection...")
        return ethereumRepository.getNetworkInfo()
    }

    /**
     * Get wallet balance for an address
     */
    suspend fun getBalance(address: String): Result<WalletBalance> {
        Log.d(TAG, "Getting balance for: $address")
        return ethereumRepository.getBalance(address)
    }

    /**
     * Estimate transaction fee
     */
    suspend fun estimateTransactionFee(
        from: String,
        to: String,
        amountEth: String
    ): Result<GasEstimation> {
        Log.d(TAG, "Estimating fee for: $from -> $to, amount: $amountEth ETH")

        val amountWei = try {
            org.web3j.utils.Convert.toWei(
                BigDecimal(amountEth),
                org.web3j.utils.Convert.Unit.ETHER
            ).toBigInteger()
        } catch (e: Exception) {
            return Result.failure(Exception("Invalid amount: $amountEth"))
        }

        return ethereumRepository.estimateGas(from, to, amountWei)
    }

    /**
     * Prepare a transaction for signing
     * Returns the unsigned transaction and its hash for TSS signing
     */
    suspend fun prepareTransaction(
        from: String,
        to: String,
        amountEth: String
    ): Result<PreparedTransaction> {
        Log.d(TAG, "Preparing transaction: $from -> $to, amount: $amountEth ETH")

        // Build the transaction
        val txResult = ethereumRepository.buildTransaction(from, to, amountEth)
        if (txResult.isFailure) {
            return Result.failure(txResult.exceptionOrNull()!!)
        }
        val transaction = txResult.getOrThrow()

        // Get the signing hash (RLP encoded transaction hash)
        val signingHash = getTransactionSigningHash(transaction)

        return Result.success(
            PreparedTransaction(
                transaction = transaction,
                signingHash = signingHash,
                estimatedFeeEth = calculateFeeEth(transaction.gasPrice, transaction.gasLimit)
            )
        )
    }

    /**
     * Execute full send flow:
     * 1. Build transaction
     * 2. Sign with TSS
     * 3. Broadcast to network
     * 4. Wait for confirmation
     */
    suspend fun sendTransaction(
        keygenSessionId: String,
        from: String,
        to: String,
        amountEth: String,
        onProgress: (SendProgress) -> Unit = {}
    ): Result<TransactionResult> {
        return try {
            Log.d(TAG, "Starting send transaction flow")
            onProgress(SendProgress.Building)

            // Step 1: Prepare transaction
            val prepareResult = prepareTransaction(from, to, amountEth)
            if (prepareResult.isFailure) {
                return Result.failure(prepareResult.exceptionOrNull()!!)
            }
            val prepared = prepareResult.getOrThrow()
            Log.d(TAG, "Transaction prepared, hash: ${prepared.signingHash}")

            onProgress(SendProgress.Signing)

            // Step 2: Sign with TSS
            val signResult = signingUseCase.executeSigning(
                keygenSessionId = keygenSessionId,
                messageHash = prepared.signingHash,
                onProgress = { progress ->
                    if (progress < 100) {
                        onProgress(SendProgress.SigningProgress(progress))
                    }
                }
            )
            if (signResult.isFailure) {
                return Result.failure(signResult.exceptionOrNull()!!)
            }
            val signature = signResult.getOrThrow()
            Log.d(TAG, "Transaction signed with TSS")

            onProgress(SendProgress.CreatingSignedTx)

            // Step 3: Create signed transaction
            val signedTxResult = ethereumRepository.createSignedTransaction(
                transaction = prepared.transaction,
                r = signature.r,
                s = signature.s,
                v = signature.v
            )
            if (signedTxResult.isFailure) {
                return Result.failure(signedTxResult.exceptionOrNull()!!)
            }
            val signedTx = signedTxResult.getOrThrow()
            Log.d(TAG, "Signed transaction created")

            onProgress(SendProgress.Broadcasting)

            // Step 4: Broadcast to network
            val broadcastResult = ethereumRepository.broadcastTransaction(signedTx.rawTransaction)
            if (broadcastResult.isFailure) {
                return Result.failure(broadcastResult.exceptionOrNull()!!)
            }
            val txHash = broadcastResult.getOrThrow()
            Log.d(TAG, "Transaction broadcast, hash: $txHash")

            onProgress(SendProgress.WaitingConfirmation)

            // Step 5: Wait for confirmation
            val confirmResult = ethereumRepository.waitForConfirmation(
                txHash = txHash,
                timeoutMs = AppConfig.Ethereum.TX_TIMEOUT_MS
            )

            val receipt = confirmResult.getOrNull()
            val status = receipt?.status ?: TransactionStatus.Pending

            onProgress(SendProgress.Completed)

            Result.success(
                TransactionResult(
                    transactionHash = txHash,
                    from = from,
                    to = to,
                    amountEth = amountEth,
                    feeEth = prepared.estimatedFeeEth,
                    status = status,
                    blockNumber = receipt?.blockNumber,
                    explorerUrl = ethereumRepository.getExplorerUrl(txHash)
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "Send transaction failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Get transaction status
     */
    suspend fun getTransactionStatus(txHash: String): Result<TransactionStatus> {
        return ethereumRepository.getTransactionStatus(txHash)
    }

    /**
     * Get block explorer URL for transaction
     */
    fun getExplorerUrl(txHash: String): String {
        return ethereumRepository.getExplorerUrl(txHash)
    }

    /**
     * Get block explorer URL for address
     */
    fun getAddressExplorerUrl(address: String): String {
        return ethereumRepository.getAddressExplorerUrl(address)
    }

    /**
     * Get the hash of transaction for signing (RLP encoded, keccak256)
     */
    private fun getTransactionSigningHash(transaction: EthTransaction): String {
        // Use web3j to create raw transaction and get signing hash
        val rawTx = org.web3j.crypto.RawTransaction.createEtherTransaction(
            transaction.nonce,
            transaction.gasPrice,
            transaction.gasLimit,
            transaction.to,
            transaction.value
        )

        // Encode for signing with chain ID (EIP-155)
        val encodedTx = org.web3j.crypto.TransactionEncoder.encode(
            rawTx,
            transaction.chainId
        )

        // Hash the encoded transaction
        val hash = org.web3j.crypto.Hash.sha3(encodedTx)

        // Return as hex string without 0x prefix (for TSS signing)
        return org.web3j.utils.Numeric.toHexStringNoPrefix(hash)
    }

    /**
     * Calculate fee in ETH
     */
    private fun calculateFeeEth(gasPrice: BigInteger, gasLimit: BigInteger): String {
        val feeWei = gasPrice * gasLimit
        val feeEth = BigDecimal(feeWei).divide(
            BigDecimal("1000000000000000000"),
            8,
            java.math.RoundingMode.HALF_UP
        )
        return feeEth.stripTrailingZeros().toPlainString()
    }
}

/**
 * Prepared transaction ready for signing
 */
data class PreparedTransaction(
    val transaction: EthTransaction,
    val signingHash: String,
    val estimatedFeeEth: String
)

/**
 * Send transaction progress
 */
sealed class SendProgress {
    data object Building : SendProgress()
    data object Signing : SendProgress()
    data class SigningProgress(val percent: Int) : SendProgress()
    data object CreatingSignedTx : SendProgress()
    data object Broadcasting : SendProgress()
    data object WaitingConfirmation : SendProgress()
    data object Completed : SendProgress()
}

/**
 * Transaction result after broadcast
 */
data class TransactionResult(
    val transactionHash: String,
    val from: String,
    val to: String,
    val amountEth: String,
    val feeEth: String,
    val status: TransactionStatus,
    val blockNumber: BigInteger?,
    val explorerUrl: String
)
