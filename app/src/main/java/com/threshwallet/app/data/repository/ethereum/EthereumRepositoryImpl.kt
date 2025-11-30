package com.threshwallet.app.data.repository.ethereum

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.ethereum.*
import com.threshwallet.app.domain.repository.ethereum.EthereumRepository
import org.web3j.crypto.RawTransaction
import org.web3j.crypto.Sign
import org.web3j.crypto.TransactionEncoder
import org.web3j.protocol.Web3j
import org.web3j.protocol.core.DefaultBlockParameterName
import org.web3j.protocol.core.methods.request.Transaction
import org.web3j.protocol.http.HttpService
import org.web3j.utils.Convert
import org.web3j.utils.Numeric
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of EthereumRepository using web3j
 * Connects to Sepolia testnet
 */
@Singleton
class EthereumRepositoryImpl @Inject constructor() : EthereumRepository {

    companion object {
        private const val TAG = "EthereumRepository"
        private val WEI_PER_ETH = BigDecimal("1000000000000000000")
        private val GWEI_PER_WEI = BigInteger.valueOf(1_000_000_000)

        // RPC timeout settings (increased for public RPC reliability)
        private const val RPC_CONNECT_TIMEOUT_SECONDS = 30L
        private const val RPC_READ_TIMEOUT_SECONDS = 60L
        private const val RPC_WRITE_TIMEOUT_SECONDS = 60L
    }

    // Custom OkHttpClient with longer timeouts for public RPC
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(RPC_CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(RPC_READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .writeTimeout(RPC_WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val web3j: Web3j by lazy {
        Log.d(TAG, "Connecting to Sepolia: ${AppConfig.Ethereum.SEPOLIA_RPC_URL}")
        Log.d(TAG, "Timeouts: connect=${RPC_CONNECT_TIMEOUT_SECONDS}s, read=${RPC_READ_TIMEOUT_SECONDS}s")
        Web3j.build(HttpService(AppConfig.Ethereum.SEPOLIA_RPC_URL, httpClient))
    }

    override suspend fun isConnected(): Boolean = withContext(Dispatchers.IO) {
        try {
            val version = web3j.web3ClientVersion().send()
            val connected = !version.hasError()
            Log.d(TAG, "Web3 connected: $connected, version: ${version.web3ClientVersion}")
            connected
        } catch (e: Exception) {
            Log.e(TAG, "Connection check failed: ${e.message}")
            false
        }
    }

    override suspend fun getNetworkInfo(): Result<NetworkInfo> = withContext(Dispatchers.IO) {
        try {
            val chainIdResponse = web3j.ethChainId().send()
            val blockNumberResponse = web3j.ethBlockNumber().send()
            val gasPriceResponse = web3j.ethGasPrice().send()

            if (chainIdResponse.hasError() || blockNumberResponse.hasError() || gasPriceResponse.hasError()) {
                return@withContext Result.failure(Exception("Failed to get network info"))
            }

            val chainId = chainIdResponse.chainId.toLong()
            val networkName = when (chainId) {
                1L -> "Ethereum Mainnet"
                11155111L -> "Sepolia Testnet"
                5L -> "Goerli Testnet"
                else -> "Unknown Network (Chain ID: $chainId)"
            }

            val networkInfo = NetworkInfo(
                chainId = chainId,
                networkName = networkName,
                latestBlockNumber = blockNumberResponse.blockNumber,
                gasPrice = gasPriceResponse.gasPrice,
                isConnected = true
            )

            Log.d(TAG, "Network info: $networkName, block: ${networkInfo.latestBlockNumber}")
            Result.success(networkInfo)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get network info: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun getBalance(address: String): Result<WalletBalance> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting balance for: $address")

            val balanceResponse = web3j.ethGetBalance(
                address,
                DefaultBlockParameterName.LATEST
            ).send()

            if (balanceResponse.hasError()) {
                return@withContext Result.failure(Exception(balanceResponse.error.message))
            }

            val balanceWei = balanceResponse.balance
            val balanceEth = BigDecimal(balanceWei).divide(WEI_PER_ETH, 18, RoundingMode.HALF_UP)
            val formattedBalance = balanceEth.setScale(6, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()

            val walletBalance = WalletBalance(
                address = address,
                balanceWei = balanceWei,
                balanceEth = balanceEth,
                formattedBalance = "$formattedBalance ETH",
                networkName = AppConfig.Ethereum.NETWORK_NAME
            )

            Log.d(TAG, "Balance: $formattedBalance ETH")
            Result.success(walletBalance)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get balance: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun getGasPrice(): Result<BigInteger> = withContext(Dispatchers.IO) {
        try {
            val gasPriceResponse = web3j.ethGasPrice().send()

            if (gasPriceResponse.hasError()) {
                return@withContext Result.failure(Exception(gasPriceResponse.error.message))
            }

            val gasPrice = gasPriceResponse.gasPrice
            val gasPriceGwei = gasPrice.divide(GWEI_PER_WEI)
            Log.d(TAG, "Gas price: $gasPriceGwei Gwei")

            Result.success(gasPrice)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get gas price: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun estimateGas(
        from: String,
        to: String,
        value: BigInteger,
        data: String
    ): Result<GasEstimation> = withContext(Dispatchers.IO) {
        try {
            val transaction = Transaction.createEtherTransaction(
                from,
                null, // nonce
                null, // gasPrice
                null, // gasLimit
                to,
                value
            )

            val gasEstimateResponse = web3j.ethEstimateGas(transaction).send()
            val gasPriceResponse = web3j.ethGasPrice().send()

            if (gasEstimateResponse.hasError()) {
                // Use default gas limit for simple ETH transfer
                val estimatedGas = BigInteger.valueOf(AppConfig.Ethereum.DEFAULT_GAS_LIMIT_ETH_TRANSFER)
                val gasPrice = if (gasPriceResponse.hasError()) {
                    Convert.toWei(
                        BigDecimal.valueOf(AppConfig.Ethereum.DEFAULT_GAS_PRICE_GWEI),
                        Convert.Unit.GWEI
                    ).toBigInteger()
                } else {
                    gasPriceResponse.gasPrice
                }

                val totalCostWei = estimatedGas * gasPrice
                val totalCostEth = BigDecimal(totalCostWei).divide(WEI_PER_ETH, 18, RoundingMode.HALF_UP)

                return@withContext Result.success(
                    GasEstimation(
                        estimatedGas = estimatedGas,
                        gasPrice = gasPrice,
                        totalCostWei = totalCostWei,
                        totalCostEth = totalCostEth
                    )
                )
            }

            val estimatedGas = gasEstimateResponse.amountUsed
            val gasPrice = gasPriceResponse.gasPrice
            val totalCostWei = estimatedGas * gasPrice
            val totalCostEth = BigDecimal(totalCostWei).divide(WEI_PER_ETH, 18, RoundingMode.HALF_UP)

            val estimation = GasEstimation(
                estimatedGas = estimatedGas,
                gasPrice = gasPrice,
                totalCostWei = totalCostWei,
                totalCostEth = totalCostEth
            )

            Log.d(TAG, "Gas estimation: ${estimatedGas}, cost: ${totalCostEth.toPlainString()} ETH")
            Result.success(estimation)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to estimate gas: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun getTransactionCount(address: String): Result<BigInteger> = withContext(Dispatchers.IO) {
        try {
            val nonceResponse = web3j.ethGetTransactionCount(
                address,
                DefaultBlockParameterName.PENDING
            ).send()

            if (nonceResponse.hasError()) {
                return@withContext Result.failure(Exception(nonceResponse.error.message))
            }

            val nonce = nonceResponse.transactionCount
            Log.d(TAG, "Nonce for $address: $nonce")
            Result.success(nonce)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get nonce: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun buildTransaction(
        from: String,
        to: String,
        valueEth: String,
        gasPrice: BigInteger?,
        gasLimit: BigInteger?
    ): Result<EthTransaction> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Building transaction: $from -> $to, value: $valueEth ETH")

            // Convert ETH to Wei
            val valueWei = Convert.toWei(BigDecimal(valueEth), Convert.Unit.ETHER).toBigInteger()

            // Get nonce
            val nonceResult = getTransactionCount(from)
            if (nonceResult.isFailure) {
                return@withContext Result.failure(nonceResult.exceptionOrNull()!!)
            }
            val nonce = nonceResult.getOrThrow()

            // Get gas price if not provided
            val finalGasPrice = gasPrice ?: run {
                val gasPriceResult = getGasPrice()
                if (gasPriceResult.isFailure) {
                    return@withContext Result.failure(gasPriceResult.exceptionOrNull()!!)
                }
                gasPriceResult.getOrThrow()
            }

            // Use default gas limit for ETH transfer if not provided
            val finalGasLimit = gasLimit
                ?: BigInteger.valueOf(AppConfig.Ethereum.DEFAULT_GAS_LIMIT_ETH_TRANSFER)

            val transaction = EthTransaction(
                from = from,
                to = to,
                value = valueWei,
                gasPrice = finalGasPrice,
                gasLimit = finalGasLimit,
                nonce = nonce,
                chainId = AppConfig.Ethereum.SEPOLIA_CHAIN_ID,
                data = ""
            )

            Log.d(TAG, "Transaction built: nonce=$nonce, gasPrice=${finalGasPrice}, gasLimit=${finalGasLimit}")
            Result.success(transaction)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to build transaction: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun createSignedTransaction(
        transaction: EthTransaction,
        r: String,
        s: String,
        v: Int
    ): Result<SignedEthTransaction> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Creating signed transaction with TSS signature")

            // Convert signature components
            val rBytes = Numeric.hexStringToByteArray(if (r.startsWith("0x")) r else "0x$r")
            val sBytes = Numeric.hexStringToByteArray(if (s.startsWith("0x")) s else "0x$s")

            // Calculate v for EIP-155
            // v = chainId * 2 + 35 + recId (0 or 1)
            // If v is 27 or 28 (legacy), convert to recId first
            val recId = if (v >= 27) v - 27 else v
            val eip155V = BigInteger.valueOf(transaction.chainId * 2 + 35 + recId)

            // Create signature data
            val signatureData = Sign.SignatureData(
                eip155V.toByteArray(),
                rBytes,
                sBytes
            )

            // Manually encode signed transaction using RLP
            val signedTxBytes = encodeSignedTransaction(transaction, signatureData)
            val signedTxHex = Numeric.toHexString(signedTxBytes)

            // Calculate transaction hash
            val txHash = org.web3j.crypto.Hash.sha3(signedTxBytes)
            val txHashHex = Numeric.toHexString(txHash)

            val signedTransaction = SignedEthTransaction(
                rawTransaction = signedTxHex,
                transactionHash = txHashHex,
                from = transaction.from,
                to = transaction.to,
                value = transaction.value,
                gasPrice = transaction.gasPrice,
                gasLimit = transaction.gasLimit,
                nonce = transaction.nonce
            )

            Log.d(TAG, "Signed transaction created, hash: $txHashHex")
            Result.success(signedTransaction)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create signed transaction: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Manually encode signed transaction using RLP
     * Format: RLP([nonce, gasPrice, gasLimit, to, value, data, v, r, s])
     */
    private fun encodeSignedTransaction(
        transaction: EthTransaction,
        signatureData: Sign.SignatureData
    ): ByteArray {
        val values = listOf(
            org.web3j.rlp.RlpString.create(transaction.nonce),
            org.web3j.rlp.RlpString.create(transaction.gasPrice),
            org.web3j.rlp.RlpString.create(transaction.gasLimit),
            org.web3j.rlp.RlpString.create(Numeric.hexStringToByteArray(transaction.to)),
            org.web3j.rlp.RlpString.create(transaction.value),
            org.web3j.rlp.RlpString.create(transaction.data.ifEmpty { "0x" }.let {
                if (it == "0x") byteArrayOf() else Numeric.hexStringToByteArray(it)
            }),
            org.web3j.rlp.RlpString.create(signatureData.v),
            org.web3j.rlp.RlpString.create(trimLeadingZeroes(signatureData.r)),
            org.web3j.rlp.RlpString.create(trimLeadingZeroes(signatureData.s))
        )

        val rlpList = org.web3j.rlp.RlpList(values)
        return org.web3j.rlp.RlpEncoder.encode(rlpList)
    }

    /**
     * Trim leading zero bytes from byte array
     */
    private fun trimLeadingZeroes(bytes: ByteArray): ByteArray {
        var offset = 0
        while (offset < bytes.size - 1 && bytes[offset].toInt() == 0) {
            offset++
        }
        return bytes.copyOfRange(offset, bytes.size)
    }

    override suspend fun broadcastTransaction(signedTransaction: String): Result<String> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Broadcasting transaction...")

            val response = web3j.ethSendRawTransaction(signedTransaction).send()

            if (response.hasError()) {
                Log.e(TAG, "Broadcast failed: ${response.error.message}")
                return@withContext Result.failure(Exception(response.error.message))
            }

            val txHash = response.transactionHash
            Log.d(TAG, "Transaction broadcast successful, hash: $txHash")
            Result.success(txHash)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to broadcast transaction: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun waitForConfirmation(
        txHash: String,
        timeoutMs: Long
    ): Result<TransactionReceipt> = withContext(Dispatchers.IO) {
        val startTime = System.currentTimeMillis()
        val pollInterval = AppConfig.Ethereum.TX_POLL_INTERVAL_MS

        Log.d(TAG, "Waiting for confirmation of: $txHash")

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            val receiptResult = getTransactionReceipt(txHash)

            receiptResult.getOrNull()?.let { receipt ->
                if (receipt != null) {
                    Log.d(TAG, "Transaction confirmed in block: ${receipt.blockNumber}")
                    return@withContext Result.success(receipt)
                }
            }

            delay(pollInterval)
        }

        Log.e(TAG, "Transaction confirmation timeout")
        Result.failure(Exception("Transaction confirmation timeout after ${timeoutMs}ms"))
    }

    override suspend fun getTransactionReceipt(txHash: String): Result<TransactionReceipt?> = withContext(Dispatchers.IO) {
        try {
            val response = web3j.ethGetTransactionReceipt(txHash).send()

            if (response.hasError()) {
                return@withContext Result.failure(Exception(response.error.message))
            }

            val receipt = response.transactionReceipt.orElse(null)

            if (receipt == null) {
                return@withContext Result.success(null) // Still pending
            }

            val transactionReceipt = TransactionReceipt(
                transactionHash = receipt.transactionHash,
                blockNumber = receipt.blockNumber,
                blockHash = receipt.blockHash,
                from = receipt.from,
                to = receipt.to,
                gasUsed = receipt.gasUsed,
                status = TransactionStatus.fromStatusCode(receipt.status),
                confirmations = 0 // Would need to calculate from current block
            )

            Result.success(transactionReceipt)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get receipt: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun getTransactionStatus(txHash: String): Result<TransactionStatus> = withContext(Dispatchers.IO) {
        try {
            val receiptResult = getTransactionReceipt(txHash)

            receiptResult.getOrNull()?.let { receipt ->
                if (receipt != null) {
                    return@withContext Result.success(receipt.status)
                }
            }

            // No receipt yet means pending
            Result.success(TransactionStatus.Pending)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get transaction status: ${e.message}")
            Result.failure(e)
        }
    }

    override fun getExplorerUrl(txHash: String): String {
        return "${AppConfig.Ethereum.EXPLORER_URL}/tx/$txHash"
    }

    override fun getAddressExplorerUrl(address: String): String {
        return "${AppConfig.Ethereum.EXPLORER_URL}/address/$address"
    }
}
