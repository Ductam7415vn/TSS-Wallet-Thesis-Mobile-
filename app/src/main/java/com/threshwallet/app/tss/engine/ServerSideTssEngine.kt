package com.threshwallet.app.tss.engine

import android.util.Log
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.data.remote.api.tss.KeyGenApiService
import com.threshwallet.app.data.remote.api.tss.SigningApiService
import com.threshwallet.app.data.remote.dto.tss.StartKeyGenRequest
import com.threshwallet.app.data.remote.dto.tss.StartSigningRequest
import com.threshwallet.app.tss.models.*
import kotlinx.coroutines.delay

/**
 * Server-Side TSS Engine Implementation (MVP Mode)
 *
 * This implementation delegates all TSS computation to the backend server.
 * It adapts the existing API services to the TssEngine interface.
 *
 * In production, this will be replaced by GomobileTssEngine which
 * performs computation locally on the device.
 */
class ServerSideTssEngine : TssEngine {

    companion object {
        private const val TAG = "ServerSideTssEngine"
    }

    // These will be injected via DI in production
    // For now, we'll use lazy initialization
    private var keyGenApiService: KeyGenApiService? = null
    private var signingApiService: SigningApiService? = null

    // Session tracking
    private val activeSessions = mutableMapOf<String, TssSession>()

    override fun getMode(): TssEngineMode = TssEngineMode.SERVER_SIDE

    override fun isReady(): Boolean {
        return keyGenApiService != null && signingApiService != null
    }

    /**
     * Initialize with API services (called by DI)
     */
    fun initialize(
        keyGenApi: KeyGenApiService,
        signingApi: SigningApiService
    ) {
        this.keyGenApiService = keyGenApi
        this.signingApiService = signingApi
        Log.d(TAG, "ServerSideTssEngine initialized")
    }

    // ============================================================
    // KEYGEN OPERATIONS
    // ============================================================

    override suspend fun startKeyGen(config: KeyGenConfig): Result<TssSession> {
        return try {
            val api = keyGenApiService
                ?: return Result.failure(TssException("KeyGen API not initialized"))

            Log.d(TAG, "Starting KeyGen: ${config.partyId}, threshold=${config.threshold}")

            val request = StartKeyGenRequest(
                threshold = config.threshold,
                parties = config.totalParties,
                partyIds = config.partyIds
            )

            val response = api.startKeyGen(request)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))

                val session = TssSession(
                    sessionId = body.sessionId,
                    type = TssSessionType.KEYGEN,
                    partyId = config.partyId,
                    partyIds = config.partyIds,
                    threshold = config.threshold,
                    state = mapStatus(body.status)
                )

                activeSessions[session.sessionId] = session
                Result.success(session)
            } else {
                Result.failure(TssException("KeyGen start failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "KeyGen start error: ${e.message}", e)
            Result.failure(TssException("KeyGen start error: ${e.message}", e))
        }
    }

    override suspend fun processKeyGenMessage(
        sessionId: String,
        message: TssMessage
    ): Result<List<TssMessage>> {
        // In server-side mode, messages are handled by the server
        // This method is mainly for client-side MPC
        Log.w(TAG, "processKeyGenMessage called in server-side mode - no-op")
        return Result.success(emptyList())
    }

    override suspend fun getKeyGenOutgoingMessages(sessionId: String): Result<List<TssMessage>> {
        // In server-side mode, no outgoing messages from client
        return Result.success(emptyList())
    }

    override suspend fun isKeyGenComplete(sessionId: String): Result<Boolean> {
        return try {
            val api = keyGenApiService
                ?: return Result.failure(TssException("KeyGen API not initialized"))

            val response = api.getStatus(sessionId)

            if (response.isSuccessful) {
                val status = response.body()?.status ?: "unknown"
                Result.success(status == "completed")
            } else {
                Result.failure(TssException("Status check failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Status check error: ${e.message}", e))
        }
    }

    override suspend fun getKeyGenResult(sessionId: String): Result<KeyGenResult> {
        return try {
            val api = keyGenApiService
                ?: return Result.failure(TssException("KeyGen API not initialized"))

            val session = activeSessions[sessionId]
                ?: return Result.failure(TssException("Session not found"))

            val response = api.getShare(sessionId, session.partyId)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty share response"))

                val shareData = body.getShareDataOrNull()
                    ?: return Result.failure(TssException("Share data is null"))

                val result = KeyGenResult(
                    shareData = shareData.toByteArray(),
                    publicKey = byteArrayOf(),  // Not returned by current API
                    ethAddress = body.ethAddress ?: "unknown"
                )

                Result.success(result)
            } else {
                Result.failure(TssException("Get share failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Get share error: ${e.message}", e))
        }
    }

    override suspend fun executeKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit
    ): Result<KeyGenResult> {
        return try {
            onProgress(10)

            // Start session
            val startResult = startKeyGen(config)
            val session = startResult.getOrElse { return Result.failure(it) }
            onProgress(30)

            // Poll for completion (server does the work synchronously in MVP)
            val maxWait = AppConfig.POLL_TIMEOUT_MS
            val startTime = System.currentTimeMillis()
            var progress = 30

            while (System.currentTimeMillis() - startTime < maxWait) {
                val isComplete = isKeyGenComplete(session.sessionId).getOrNull() ?: false

                if (isComplete) {
                    onProgress(80)
                    val result = getKeyGenResult(session.sessionId)
                    onProgress(100)
                    return result
                }

                // Update progress
                progress = minOf(progress + 5, 75)
                onProgress(progress)

                delay(AppConfig.POLL_INTERVAL_MS)
            }

            Result.failure(TssTimeoutException("KeyGen timeout", session.sessionId))
        } catch (e: Exception) {
            Result.failure(TssException("KeyGen execution error: ${e.message}", e))
        }
    }

    // ============================================================
    // SIGNING OPERATIONS
    // ============================================================

    override suspend fun startSigning(config: SigningConfig): Result<TssSession> {
        return try {
            val api = signingApiService
                ?: return Result.failure(TssException("Signing API not initialized"))

            Log.d(TAG, "Starting Signing: ${config.partyId}")

            // Need keygenSessionId - extract from shareData or use stored value
            // For now, we'll need this to be passed somehow
            // This is a limitation of the current API design

            Result.failure(TssException("startSigning requires keygenSessionId - use executeSigning instead"))
        } catch (e: Exception) {
            Result.failure(TssException("Signing start error: ${e.message}", e))
        }
    }

    override suspend fun processSigningMessage(
        sessionId: String,
        message: TssMessage
    ): Result<List<TssMessage>> {
        // In server-side mode, messages are handled by the server
        return Result.success(emptyList())
    }

    override suspend fun getSigningOutgoingMessages(sessionId: String): Result<List<TssMessage>> {
        return Result.success(emptyList())
    }

    override suspend fun isSigningComplete(sessionId: String): Result<Boolean> {
        return try {
            val api = signingApiService
                ?: return Result.failure(TssException("Signing API not initialized"))

            val response = api.getSigningStatus(sessionId)

            if (response.isSuccessful) {
                val status = response.body()?.status ?: "unknown"
                Result.success(status == "completed" || status == "success" || status == "ready")
            } else {
                Result.failure(TssException("Status check failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Status check error: ${e.message}", e))
        }
    }

    override suspend fun getSigningResult(sessionId: String): Result<SignatureResult> {
        return try {
            val api = signingApiService
                ?: return Result.failure(TssException("Signing API not initialized"))

            val response = api.getSignature(sessionId)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty signature response"))

                val result = SignatureResult(
                    r = hexToBytes(body.r),
                    s = hexToBytes(body.s),
                    v = body.v
                )

                Result.success(result)
            } else {
                Result.failure(TssException("Get signature failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Get signature error: ${e.message}", e))
        }
    }

    override suspend fun executeSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit
    ): Result<SignatureResult> {
        return try {
            val api = signingApiService
                ?: return Result.failure(TssException("Signing API not initialized"))

            onProgress(10)

            // For server-side mode, we need to use the existing API
            // which requires keygenSessionId
            // This is a workaround - the config should include this

            val messageHashHex = config.messageHash.joinToString("") { "%02x".format(it) }

            // We need keygenSessionId from somewhere
            // For now, assume it's encoded in shareData (not ideal)
            // In production, this would be handled differently

            Result.failure(TssException(
                "Server-side signing requires keygenSessionId. " +
                "Use SigningUseCase which has access to stored session info."
            ))
        } catch (e: Exception) {
            Result.failure(TssException("Signing execution error: ${e.message}", e))
        }
    }

    // ============================================================
    // SESSION MANAGEMENT
    // ============================================================

    override suspend fun getSessionStatus(sessionId: String): Result<TssSession> {
        return activeSessions[sessionId]?.let { Result.success(it) }
            ?: Result.failure(TssException("Session not found: $sessionId"))
    }

    override suspend fun cancelSession(sessionId: String): Result<Unit> {
        activeSessions.remove(sessionId)
        return Result.success(Unit)
    }

    override suspend fun cleanupSessions(): Result<Unit> {
        // Remove old sessions
        val now = System.currentTimeMillis()
        val maxAge = 24 * 60 * 60 * 1000L  // 24 hours

        activeSessions.entries.removeIf { (_, session) ->
            now - session.createdAt > maxAge
        }

        return Result.success(Unit)
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private fun mapStatus(status: String): TssSessionState {
        return when (status.lowercase()) {
            "created", "initialized", "pending" -> TssSessionState.WAITING_FOR_PARTIES
            "in_progress", "running" -> TssSessionState.IN_PROGRESS
            "completed", "success", "ready" -> TssSessionState.COMPLETED
            "failed", "error" -> TssSessionState.FAILED
            else -> TssSessionState.IDLE
        }
    }

    private fun hexToBytes(hex: String): ByteArray {
        val cleanHex = hex.removePrefix("0x")
        return cleanHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}
