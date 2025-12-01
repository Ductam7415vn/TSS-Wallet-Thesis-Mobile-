package com.threshwallet.app.domain.usecase.tss

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.model.tss.Signature
import com.threshwallet.app.domain.repository.tss.SigningRepository
import com.threshwallet.app.tss.coordinator.TssCoordinator
import com.threshwallet.app.tss.engine.TssEngineMode
import com.threshwallet.app.tss.models.SigningConfig
import java.util.UUID
import javax.inject.Inject

/**
 * Unified Signing UseCase - Supports both MVP and Production modes
 *
 * This UseCase wraps:
 * - SigningUseCase (MVP/Server-side mode)
 * - TssCoordinator (Production/Client-side mode)
 *
 * Mode selection:
 * - SERVER_SIDE: Uses existing SigningRepository (backend does computation)
 * - CLIENT_SIDE: Uses TssCoordinator with Gomobile engine
 * - HYBRID: Tries client-side first, falls back to server-side
 */
class UnifiedSigningUseCase @Inject constructor(
    private val signingUseCase: SigningUseCase,
    private val signingRepository: SigningRepository,
    private val tssCoordinator: TssCoordinator
) {
    companion object {
        private const val TAG = "UnifiedSigningUseCase"
    }

    /**
     * Get current mode
     */
    val mode: TssEngineMode
        get() = tssCoordinator.mode

    /**
     * Execute signing with automatic mode selection
     *
     * @param keyShare The key share from KeyGen
     * @param messageHash The hash to sign (hex string, 32 bytes)
     * @param signerIds The party IDs participating in signing (2 of 3)
     * @param onProgress Callback for progress updates
     * @return Signature if successful
     */
    suspend fun executeSigning(
        keyShare: KeyShare,
        messageHash: String,
        signerIds: List<String> = listOf(
            AppConfig.DEFAULT_PARTY_ID,
            AppConfig.DEFAULT_PARTY_IDS.split(",")[1]
        ),
        onProgress: (Int) -> Unit = {}
    ): Result<Signature> {
        Log.d(TAG, "ExecuteSigning: mode=$mode, sessionId=${keyShare.sessionId}")

        return when (mode) {
            TssEngineMode.SERVER_SIDE -> {
                executeServerSideSigning(keyShare, messageHash, signerIds, onProgress)
            }
            TssEngineMode.CLIENT_SIDE -> {
                executeClientSideSigning(keyShare, messageHash, signerIds, onProgress)
            }
            TssEngineMode.HYBRID -> {
                executeHybridSigning(keyShare, messageHash, signerIds, onProgress)
            }
        }
    }

    /**
     * Execute signing using server-side (MVP) mode
     */
    private suspend fun executeServerSideSigning(
        keyShare: KeyShare,
        messageHash: String,
        signerIds: List<String>,
        onProgress: (Int) -> Unit
    ): Result<Signature> {
        Log.d(TAG, "Using SERVER_SIDE mode (MVP)")
        return signingUseCase.executeSigning(
            keygenSessionId = keyShare.sessionId,
            messageHash = messageHash,
            signerIds = signerIds,
            onProgress = onProgress
        )
    }

    /**
     * Execute signing using client-side (Production) mode
     */
    private suspend fun executeClientSideSigning(
        keyShare: KeyShare,
        messageHash: String,
        signerIds: List<String>,
        onProgress: (Int) -> Unit
    ): Result<Signature> {
        Log.d(TAG, "Using CLIENT_SIDE mode (Production)")

        return try {
            // Initialize coordinator if needed
            val initResult = tssCoordinator.initialize()
            if (initResult.isFailure) {
                Log.e(TAG, "Failed to initialize coordinator")
                return Result.failure(initResult.exceptionOrNull()!!)
            }

            // Convert messageHash from hex to bytes
            val messageHashBytes = hexToBytes(messageHash)

            // Create config
            val config = SigningConfig(
                sessionId = "signing_${UUID.randomUUID()}",
                partyId = keyShare.partyId,
                partyIds = signerIds,
                threshold = keyShare.threshold,
                shareData = keyShare.shareData.toByteArray(),
                messageHash = messageHashBytes
            )

            // Execute via coordinator
            val result = tssCoordinator.executeSigning(config, onProgress)

            if (result.isFailure) {
                return Result.failure(result.exceptionOrNull()!!)
            }

            val sigResult = result.getOrThrow()

            // Convert to domain model
            val signature = Signature(
                signingId = config.sessionId,
                r = bytesToHex(sigResult.r),
                s = bytesToHex(sigResult.s),
                v = sigResult.v,
                messageHash = messageHash
            )

            // Save locally
            signingRepository.saveSignature(signature)

            Log.d(TAG, "Client-side Signing completed")
            Result.success(signature)

        } catch (e: Exception) {
            Log.e(TAG, "Client-side Signing failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Execute signing in hybrid mode
     */
    private suspend fun executeHybridSigning(
        keyShare: KeyShare,
        messageHash: String,
        signerIds: List<String>,
        onProgress: (Int) -> Unit
    ): Result<Signature> {
        Log.d(TAG, "Using HYBRID mode - trying client-side first")

        val clientResult = executeClientSideSigning(
            keyShare, messageHash, signerIds, onProgress
        )

        if (clientResult.isSuccess) {
            Log.d(TAG, "Client-side Signing succeeded in hybrid mode")
            return clientResult
        }

        Log.w(TAG, "Client-side failed, falling back to server-side")
        return executeServerSideSigning(
            keyShare, messageHash, signerIds, onProgress
        )
    }

    /**
     * Sign a message (convenience method with hashing)
     */
    suspend fun signMessage(
        keyShare: KeyShare,
        message: String,
        onProgress: (Int) -> Unit = {}
    ): Result<Signature> {
        val messageHash = hashMessage(message)
        return executeSigning(keyShare, messageHash, onProgress = onProgress)
    }

    /**
     * Verify a signature
     */
    suspend fun verifySignature(
        keygenSessionId: String,
        messageHash: String,
        signature: String
    ): Result<Boolean> {
        return signingUseCase.verifySignature(keygenSessionId, messageHash, signature)
    }

    /**
     * Get signature history
     */
    suspend fun getSignatureHistory(): Result<List<Signature>> {
        return signingUseCase.getSignatureHistory()
    }

    /**
     * Get mode description
     */
    fun getModeDescription(): String {
        return when (mode) {
            TssEngineMode.SERVER_SIDE -> "Server-Side (MVP)"
            TssEngineMode.CLIENT_SIDE -> "Client-Side (Production)"
            TssEngineMode.HYBRID -> "Hybrid (Client-first with Server fallback)"
        }
    }

    // ============================================================
    // UTILITIES
    // ============================================================

    /**
     * Hash a message using Ethereum's personal_sign format
     */
    private fun hashMessage(message: String): String {
        val prefix = "\u0019Ethereum Signed Message:\n${message.length}"
        val fullMessage = prefix + message
        val hash = org.web3j.crypto.Hash.sha3(fullMessage.toByteArray())
        return hash.joinToString("") { String.format("%02x", it) }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val cleanHex = hex.removePrefix("0x")
        return cleanHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    private fun bytesToHex(bytes: ByteArray): String {
        return bytes.joinToString("") { String.format("%02x", it) }
    }
}
