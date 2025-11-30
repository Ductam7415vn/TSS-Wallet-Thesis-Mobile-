package com.threshwallet.app.domain.usecase.tss

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.tss.Signature
import com.threshwallet.app.domain.model.tss.SigningSession
import com.threshwallet.app.domain.model.tss.SigningStatus
import com.threshwallet.app.domain.repository.tss.SigningRepository
import javax.inject.Inject

/**
 * UseCase for TSS Signing operations
 *
 * Orchestrates the signing flow:
 * 1. Start signing session
 * 2. Wait for completion (backend runs TSS protocol)
 * 3. Retrieve signature
 * 4. Save signature locally
 */
class SigningUseCase @Inject constructor(
    private val signingRepository: SigningRepository
) {
    companion object {
        private const val TAG = "SigningUseCase"
    }

    /**
     * Execute the full signing flow
     *
     * @param keygenSessionId The session ID from KeyGen
     * @param messageHash The hash to sign (hex string, 32 bytes)
     * @param signerIds The party IDs participating in signing (2 of 3)
     * @param onProgress Callback for progress updates
     * @return Result containing the Signature or error
     */
    suspend fun executeSigning(
        keygenSessionId: String,
        messageHash: String,
        signerIds: List<String> = listOf(
            AppConfig.DEFAULT_PARTY_ID,
            AppConfig.DEFAULT_PARTY_IDS.split(",")[1]  // device2
        ),
        onProgress: (Int) -> Unit = {}
    ): Result<Signature> {
        return try {
            Log.d(TAG, "Starting signing flow")
            Log.d(TAG, "KeyGen Session: $keygenSessionId")
            Log.d(TAG, "Message Hash: $messageHash")
            Log.d(TAG, "Signers: $signerIds")
            onProgress(5)

            // Step 1: Start signing session
            val sessionResult = signingRepository.startSigning(
                keygenSessionId = keygenSessionId,
                message = messageHash,
                signerIds = signerIds
            )

            val session = sessionResult.getOrElse {
                Log.e(TAG, "Failed to start signing: ${it.message}")
                return Result.failure(it)
            }

            Log.d(TAG, "Signing session created: ${session.signingId}")
            Log.d(TAG, "Session status: ${session.status}")
            onProgress(30)

            // Step 2: Check if already completed (synchronous backend)
            if (session.status == SigningStatus.COMPLETED) {
                Log.d(TAG, "Signing completed in /start response!")
                onProgress(70)
                return getAndSaveSignature(session.signingId, messageHash, onProgress)
            }

            // Step 3: Poll for completion
            onProgress(50)
            val completionResult = signingRepository.waitForCompletion(
                signingId = session.signingId,
                timeoutMs = AppConfig.POLL_TIMEOUT_MS,
                pollIntervalMs = AppConfig.POLL_INTERVAL_MS
            )

            val finalStatus = completionResult.getOrElse {
                Log.e(TAG, "Signing failed: ${it.message}")
                return Result.failure(it)
            }

            if (finalStatus != SigningStatus.COMPLETED) {
                return Result.failure(Exception("Signing ended with status: $finalStatus"))
            }

            onProgress(80)

            // Step 4: Get signature
            return getAndSaveSignature(session.signingId, messageHash, onProgress)

        } catch (e: Exception) {
            Log.e(TAG, "Exception in signing flow: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Get signature from backend and save locally
     */
    private suspend fun getAndSaveSignature(
        signingId: String,
        messageHash: String,
        onProgress: (Int) -> Unit
    ): Result<Signature> {
        val signatureResult = signingRepository.getSignature(signingId)

        val signature = signatureResult.getOrElse {
            Log.e(TAG, "Failed to get signature: ${it.message}")
            return Result.failure(it)
        }

        // Save locally
        signingRepository.saveSignature(signature)
        onProgress(100)

        Log.d(TAG, "Signature saved! r=${signature.r.take(16)}...")
        Log.d(TAG, "Full signature hex: ${signature.toEthereumFormat()}")

        return Result.success(signature)
    }

    /**
     * Sign a simple message (convenience method)
     * Creates a hash of the message first
     */
    suspend fun signMessage(
        keygenSessionId: String,
        message: String,
        onProgress: (Int) -> Unit = {}
    ): Result<Signature> {
        // Create message hash (keccak256 for Ethereum)
        val messageHash = hashMessage(message)
        return executeSigning(keygenSessionId, messageHash, onProgress = onProgress)
    }

    /**
     * Get all locally saved signatures
     */
    suspend fun getSignatureHistory(): Result<List<Signature>> {
        return signingRepository.getLocalSignatures()
    }

    /**
     * Verify a signature
     *
     * @param keygenSessionId The KeyGen session ID
     * @param messageHash The message hash that was signed
     * @param signature The signature to verify (hex string)
     * @return Result containing true if valid
     */
    suspend fun verifySignature(
        keygenSessionId: String,
        messageHash: String,
        signature: String
    ): Result<Boolean> {
        Log.d(TAG, "Verifying signature...")
        return signingRepository.verifySignature(keygenSessionId, messageHash, signature)
    }

    /**
     * Hash a message for signing
     * Uses Ethereum's personal_sign format: "\x19Ethereum Signed Message:\n" + len + message
     * Then hashes with Keccak256
     */
    private fun hashMessage(message: String): String {
        // Ethereum personal_sign prefix
        val prefix = "\u0019Ethereum Signed Message:\n${message.length}"
        val fullMessage = prefix + message

        // Hash with Keccak256
        val hash = keccak256(fullMessage.toByteArray())

        // Return as 64 hex chars (no 0x prefix - backend requirement)
        return hash.joinToString("") { String.format("%02x", it) }
    }

    /**
     * Keccak256 hash function (used by Ethereum)
     * Uses web3j's Hash utility which includes BouncyCastle
     */
    private fun keccak256(data: ByteArray): ByteArray {
        return org.web3j.crypto.Hash.sha3(data)
    }
}
