package com.threshwallet.app.domain.usecase.tss

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.repository.tss.KeyGenRepository
import com.threshwallet.app.tss.coordinator.TssCoordinator
import com.threshwallet.app.tss.engine.TssEngineMode
import com.threshwallet.app.tss.models.KeyGenConfig
import java.util.UUID
import javax.inject.Inject

/**
 * Unified KeyGen UseCase - Supports both MVP and Production modes
 *
 * This UseCase wraps:
 * - KeyGenUseCase (MVP/Server-side mode)
 * - TssCoordinator (Production/Client-side mode)
 *
 * Mode selection:
 * - SERVER_SIDE: Uses existing KeyGenRepository (backend does computation)
 * - CLIENT_SIDE: Uses TssCoordinator with Gomobile engine
 * - HYBRID: Tries client-side first, falls back to server-side
 *
 * Usage:
 * ```kotlin
 * val result = unifiedKeyGenUseCase.executeKeyGen(partyId, walletId) { progress ->
 *     updateUI(progress)
 * }
 * ```
 */
class UnifiedKeyGenUseCase @Inject constructor(
    private val keyGenUseCase: KeyGenUseCase,
    private val keyGenRepository: KeyGenRepository,
    private val tssCoordinator: TssCoordinator
) {
    companion object {
        private const val TAG = "UnifiedKeyGenUseCase"
    }

    /**
     * Get current mode
     */
    val mode: TssEngineMode
        get() = tssCoordinator.mode

    /**
     * Execute KeyGen with automatic mode selection
     *
     * @param partyId The party ID for this device
     * @param walletId The wallet ID
     * @param threshold Number of parties required to sign (default 2)
     * @param parties Total number of parties (default 3)
     * @param partyIds List of all party IDs
     * @param onProgress Callback for progress updates (0-100)
     * @return KeyShare if successful
     */
    suspend fun executeKeyGen(
        partyId: String,
        walletId: String,
        threshold: Int = AppConfig.DEFAULT_THRESHOLD,
        parties: Int = AppConfig.DEFAULT_PARTIES,
        partyIds: List<String> = AppConfig.DEFAULT_PARTY_IDS.split(","),
        onProgress: (Int) -> Unit = {}
    ): Result<KeyShare> {
        Log.d(TAG, "ExecuteKeyGen: mode=$mode, partyId=$partyId")

        return when (mode) {
            TssEngineMode.SERVER_SIDE -> {
                // Use existing MVP implementation
                executeServerSideKeyGen(partyId, walletId, threshold, parties, partyIds, onProgress)
            }
            TssEngineMode.CLIENT_SIDE -> {
                // Use new TssCoordinator with Gomobile
                executeClientSideKeyGen(partyId, walletId, threshold, parties, partyIds, onProgress)
            }
            TssEngineMode.HYBRID -> {
                // Try client-side first, fallback to server-side
                executeHybridKeyGen(partyId, walletId, threshold, parties, partyIds, onProgress)
            }
        }
    }

    /**
     * Execute KeyGen using server-side (MVP) mode
     * Delegates to existing KeyGenUseCase
     */
    private suspend fun executeServerSideKeyGen(
        partyId: String,
        walletId: String,
        threshold: Int,
        parties: Int,
        partyIds: List<String>,
        onProgress: (Int) -> Unit
    ): Result<KeyShare> {
        Log.d(TAG, "Using SERVER_SIDE mode (MVP)")
        return keyGenUseCase.executeKeyGen(
            partyId = partyId,
            walletId = walletId,
            threshold = threshold,
            parties = parties,
            partyIds = partyIds,
            onProgress = onProgress
        )
    }

    /**
     * Execute KeyGen using client-side (Production) mode
     * Uses TssCoordinator with Gomobile engine
     */
    private suspend fun executeClientSideKeyGen(
        partyId: String,
        walletId: String,
        threshold: Int,
        parties: Int,
        partyIds: List<String>,
        onProgress: (Int) -> Unit
    ): Result<KeyShare> {
        Log.d(TAG, "Using CLIENT_SIDE mode (Production)")

        return try {
            // Initialize coordinator if needed
            val initResult = tssCoordinator.initialize()
            if (initResult.isFailure) {
                Log.e(TAG, "Failed to initialize coordinator: ${initResult.exceptionOrNull()?.message}")
                return Result.failure(initResult.exceptionOrNull()!!)
            }

            // Create config
            val config = KeyGenConfig(
                sessionId = "keygen_${UUID.randomUUID()}",
                partyId = partyId,
                partyIds = partyIds,
                threshold = threshold,
                totalParties = parties
            )

            // Execute via coordinator
            val result = tssCoordinator.executeKeyGen(config, onProgress)

            if (result.isFailure) {
                return Result.failure(result.exceptionOrNull()!!)
            }

            val keyGenResult = result.getOrThrow()

            // Convert to domain model
            val keyShare = KeyShare(
                partyId = partyId,
                walletId = walletId,
                sessionId = config.sessionId,
                threshold = threshold,
                parties = parties,
                shareData = keyGenResult.shareData.decodeToString(),
                publicAddress = keyGenResult.ethAddress
            )

            // Save locally
            keyGenRepository.saveKeyShare(keyShare)

            Log.d(TAG, "Client-side KeyGen completed: ${keyShare.publicAddress}")
            Result.success(keyShare)

        } catch (e: Exception) {
            Log.e(TAG, "Client-side KeyGen failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Execute KeyGen in hybrid mode
     * Tries client-side first, falls back to server-side on failure
     */
    private suspend fun executeHybridKeyGen(
        partyId: String,
        walletId: String,
        threshold: Int,
        parties: Int,
        partyIds: List<String>,
        onProgress: (Int) -> Unit
    ): Result<KeyShare> {
        Log.d(TAG, "Using HYBRID mode - trying client-side first")

        // Try client-side first
        val clientResult = executeClientSideKeyGen(
            partyId, walletId, threshold, parties, partyIds, onProgress
        )

        if (clientResult.isSuccess) {
            Log.d(TAG, "Client-side KeyGen succeeded in hybrid mode")
            return clientResult
        }

        // Fallback to server-side
        Log.w(TAG, "Client-side failed, falling back to server-side: ${clientResult.exceptionOrNull()?.message}")
        return executeServerSideKeyGen(
            partyId, walletId, threshold, parties, partyIds, onProgress
        )
    }

    /**
     * Check if this device already has a key share
     */
    suspend fun hasExistingKeyShare(partyId: String): Boolean {
        return keyGenUseCase.hasExistingKeyShare(partyId)
    }

    /**
     * Get existing key share
     */
    suspend fun getExistingKeyShare(partyId: String): Result<KeyShare?> {
        return keyGenUseCase.getExistingKeyShare(partyId)
    }

    /**
     * Get all local key shares
     */
    suspend fun getAllLocalKeyShares(): Result<List<KeyShare>> {
        return keyGenUseCase.getAllLocalKeyShares()
    }

    /**
     * Force use of a specific mode (for testing)
     */
    fun getModeDescription(): String {
        return when (mode) {
            TssEngineMode.SERVER_SIDE -> "Server-Side (MVP)"
            TssEngineMode.CLIENT_SIDE -> "Client-Side (Production)"
            TssEngineMode.HYBRID -> "Hybrid (Client-first with Server fallback)"
        }
    }
}
