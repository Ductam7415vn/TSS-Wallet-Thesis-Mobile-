package com.threshwallet.app.domain.usecase.tss

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.repository.tss.KeyGenRepository
import kotlinx.coroutines.delay
import javax.inject.Inject

/**
 * Orchestrates KeyGen flow for one party
 */
class KeyGenUseCase @Inject constructor(
    private val repository: KeyGenRepository
) {
    companion object {
        private const val TAG = "KeyGenUseCase"
    }

    /**
     * Execute 2-of-3 KeyGen for this device
     *
     * Happy case flow:
     * 1. Start session on backend
     * 2. Poll for initial messages
     * 3. Relay messages between parties (via backend)
     * 4. Repeat until protocol complete
     * 5. Download key share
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
        return try {
            Log.d(TAG, "Starting KeyGen for $partyId")
            onProgress(5)

            // Step 1: Check backend health
            val healthResult = repository.healthCheck()
            if (healthResult.isFailure) {
                Log.e(TAG, "Backend not reachable")
                return Result.failure(Exception("Backend not reachable: ${healthResult.exceptionOrNull()?.message}"))
            }
            onProgress(10)

            // Step 2: Create session
            val sessionResult = repository.startKeyGen(threshold, parties, partyIds)
            val session = sessionResult.getOrElse {
                Log.e(TAG, "Failed to start session: ${it.message}")
                return Result.failure(it)
            }

            val sessionId = session.sessionId
            Log.d(TAG, "Session created: $sessionId")
            Log.d(TAG, "Session status: ${session.status}")
            onProgress(50)

            // Backend runs KeyGen SYNCHRONOUSLY in /keygen/start
            // So when we get response, KeyGen is already completed (or failed)

            // Check if already completed (backend runs KeyGen synchronously)
            if (session.status == "completed") {
                Log.d(TAG, "KeyGen already completed in /start response!")
                onProgress(80)

                // Go directly to download share
                val shareResult = repository.getShare(sessionId, partyId)
                val shareResponse = shareResult.getOrElse {
                    Log.e(TAG, "Failed to get share: ${it.message}")
                    return Result.failure(it)
                }

                val actualShareData = shareResponse.getShareDataOrNull()
                if (actualShareData == null) {
                    val errorMsg = shareResponse.error ?: "Share not available"
                    Log.e(TAG, "Share is null: $errorMsg")
                    return Result.failure(Exception(errorMsg))
                }

                val keyShare = KeyShare(
                    partyId = partyId,
                    walletId = walletId,
                    sessionId = sessionId,  // Store sessionId for signing
                    threshold = threshold,
                    parties = parties,
                    shareData = actualShareData,
                    publicAddress = shareResponse.ethAddress ?: "pending"
                )

                repository.saveKeyShare(keyShare)
                onProgress(100)
                Log.d(TAG, "KeyShare saved! Address: ${keyShare.publicAddress}, SessionId: $sessionId")
                return Result.success(keyShare)
            }

            // If not completed yet, poll for status (fallback)
            val maxWaitTime = AppConfig.POLL_TIMEOUT_MS
            val startTime = System.currentTimeMillis()
            var progressPercent = 50

            while (System.currentTimeMillis() - startTime < maxWaitTime) {
                // Check if session complete
                val statusResult = repository.getStatus(sessionId)
                val status = statusResult.getOrNull()

                if (status != null) {
                    Log.d(TAG, "Status: ${status.status}, completedParties: ${status.completedParties}/$parties")

                    // Update progress based on completed parties
                    val newProgress = 40 + (status.completedParties * 40 / parties)
                    if (newProgress > progressPercent) {
                        progressPercent = newProgress
                        onProgress(progressPercent)
                    }

                    if (status.status == "completed") {
                        Log.d(TAG, "KeyGen session completed!")
                        onProgress(85)

                        // Download key share
                        val shareResult = repository.getShare(sessionId, partyId)
                        val shareResponse = shareResult.getOrElse {
                            Log.e(TAG, "Failed to get share: ${it.message}")
                            return Result.failure(it)
                        }

                        // Check if share data exists
                        val actualShareData = shareResponse.getShareDataOrNull()
                        if (actualShareData == null) {
                            val errorMsg = shareResponse.error ?: "Share not available yet"
                            Log.e(TAG, "Share is null: $errorMsg")
                            return Result.failure(Exception(errorMsg))
                        }

                        val keyShare = KeyShare(
                            partyId = partyId,
                            walletId = walletId,
                            sessionId = sessionId,  // Store sessionId for signing
                            threshold = threshold,
                            parties = parties,
                            shareData = actualShareData,
                            publicAddress = shareResponse.ethAddress ?: "pending"
                        )

                        // Save locally
                        repository.saveKeyShare(keyShare)
                        onProgress(100)

                        Log.d(TAG, "KeyShare saved! Address: ${keyShare.publicAddress}, SessionId: $sessionId")
                        return Result.success(keyShare)
                    }

                    // Check for error status
                    if (status.status == "failed" || status.status == "error") {
                        Log.e(TAG, "KeyGen failed on backend")
                        return Result.failure(Exception("KeyGen failed on backend: ${status.status}"))
                    }
                }

                // Poll with interval
                delay(AppConfig.POLL_INTERVAL_MS)
                val elapsedSeconds = (System.currentTimeMillis() - startTime) / 1000
                Log.d(TAG, "Polling... (${elapsedSeconds}s)")
            }

            Result.failure(Exception("KeyGen timeout after ${AppConfig.POLL_TIMEOUT_MS / 1000}s"))

        } catch (e: Exception) {
            Log.e(TAG, "KeyGen failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Check if this device already has a key share
     */
    suspend fun hasExistingKeyShare(partyId: String): Boolean {
        return repository.hasLocalKeyShare(partyId)
    }

    /**
     * Get existing key share
     */
    suspend fun getExistingKeyShare(partyId: String): Result<KeyShare?> {
        return repository.getLocalKeyShare(partyId)
    }

    /**
     * Get all local key shares
     */
    suspend fun getAllLocalKeyShares(): Result<List<KeyShare>> {
        return repository.getAllLocalKeyShares()
    }
}
