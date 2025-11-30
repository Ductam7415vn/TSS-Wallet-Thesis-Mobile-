package com.threshwallet.app.domain.repository.tss

import com.threshwallet.app.domain.model.tss.Signature
import com.threshwallet.app.domain.model.tss.SigningSession
import com.threshwallet.app.domain.model.tss.SigningStatus

/**
 * Repository interface for TSS Signing operations
 *
 * Abstracts the data layer from the domain layer
 */
interface SigningRepository {

    /**
     * Start a new signing session
     *
     * @param keygenSessionId The session ID from KeyGen (to identify which keys to use)
     * @param message The hash to sign (hex string)
     * @param signerIds List of party IDs that will participate (2 of 3)
     * @return Result containing the SigningSession or error
     */
    suspend fun startSigning(
        keygenSessionId: String,
        message: String,
        signerIds: List<String>
    ): Result<SigningSession>

    /**
     * Get the current status of a signing session
     *
     * @param signingId The signing session ID
     * @return Result containing SigningStatus
     */
    suspend fun getSigningStatus(signingId: String): Result<SigningStatus>

    /**
     * Get the final signature after signing completes
     *
     * @param signingId The signing session ID
     * @return Result containing the Signature or error
     */
    suspend fun getSignature(signingId: String): Result<Signature>

    /**
     * Poll for signing completion
     * Waits until signing is complete or timeout
     *
     * @param signingId The signing session ID
     * @param timeoutMs Maximum time to wait
     * @param pollIntervalMs Interval between status checks
     * @return Result containing final SigningStatus
     */
    suspend fun waitForCompletion(
        signingId: String,
        timeoutMs: Long,
        pollIntervalMs: Long
    ): Result<SigningStatus>

    /**
     * Save signature locally for transaction history
     *
     * @param signature The signature to save
     */
    suspend fun saveSignature(signature: Signature)

    /**
     * Get all locally saved signatures
     */
    suspend fun getLocalSignatures(): Result<List<Signature>>

    /**
     * Verify a signature
     *
     * @param keygenSessionId The KeyGen session ID (for public key)
     * @param messageHash The message that was signed
     * @param signature The signature to verify (hex string)
     * @return Result containing true if valid, false otherwise
     */
    suspend fun verifySignature(
        keygenSessionId: String,
        messageHash: String,
        signature: String
    ): Result<Boolean>
}
