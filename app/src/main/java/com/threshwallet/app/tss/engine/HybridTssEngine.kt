package com.threshwallet.app.tss.engine

import android.util.Log
import com.threshwallet.app.tss.models.*

/**
 * Hybrid TSS Engine Implementation (Transitional Mode)
 *
 * This implementation allows gradual migration from server-side to client-side:
 * - Some operations run server-side (MVP mode)
 * - Some operations run client-side (when Gomobile is ready)
 *
 * Use cases:
 * 1. Testing Gomobile integration incrementally
 * 2. Fallback when client-side fails
 * 3. A/B testing between modes
 *
 * Configuration:
 * - keyGenMode: SERVER_SIDE or CLIENT_SIDE
 * - signingMode: SERVER_SIDE or CLIENT_SIDE
 */
class HybridTssEngine(
    private val keyGenMode: TssEngineMode = TssEngineMode.SERVER_SIDE,
    private val signingMode: TssEngineMode = TssEngineMode.SERVER_SIDE
) : TssEngine {

    companion object {
        private const val TAG = "HybridTssEngine"
    }

    // Delegate engines
    private val serverEngine = ServerSideTssEngine()
    private val clientEngine: GomobileTssEngine? = if (GomobileTssEngine.isLibraryLoaded()) {
        GomobileTssEngine()
    } else {
        null
    }

    init {
        Log.d(TAG, "HybridTssEngine initialized - KeyGen: $keyGenMode, Signing: $signingMode")
        if (clientEngine == null && (keyGenMode == TssEngineMode.CLIENT_SIDE || signingMode == TssEngineMode.CLIENT_SIDE)) {
            Log.w(TAG, "Client-side mode requested but Gomobile not available - will fallback to server-side")
        }
    }

    override fun getMode(): TssEngineMode = TssEngineMode.HYBRID

    override fun isReady(): Boolean {
        val serverReady = serverEngine.isReady()
        val clientReady = clientEngine?.isReady() ?: false

        return when {
            keyGenMode == TssEngineMode.CLIENT_SIDE && !clientReady -> false
            signingMode == TssEngineMode.CLIENT_SIDE && !clientReady -> false
            else -> serverReady || clientReady
        }
    }

    /**
     * Initialize server-side engine with API services
     */
    fun initializeServerEngine(
        keyGenApi: com.threshwallet.app.data.remote.api.tss.KeyGenApiService,
        signingApi: com.threshwallet.app.data.remote.api.tss.SigningApiService
    ) {
        serverEngine.initialize(keyGenApi, signingApi)
    }

    // ============================================================
    // KEYGEN - Delegates to appropriate engine
    // ============================================================

    private fun getKeyGenEngine(): TssEngine {
        return when (keyGenMode) {
            TssEngineMode.CLIENT_SIDE -> clientEngine ?: serverEngine
            else -> serverEngine
        }
    }

    override suspend fun startKeyGen(config: KeyGenConfig): Result<TssSession> {
        return getKeyGenEngine().startKeyGen(config)
    }

    override suspend fun processKeyGenMessage(
        sessionId: String,
        message: TssMessage
    ): Result<List<TssMessage>> {
        return getKeyGenEngine().processKeyGenMessage(sessionId, message)
    }

    override suspend fun getKeyGenOutgoingMessages(sessionId: String): Result<List<TssMessage>> {
        return getKeyGenEngine().getKeyGenOutgoingMessages(sessionId)
    }

    override suspend fun isKeyGenComplete(sessionId: String): Result<Boolean> {
        return getKeyGenEngine().isKeyGenComplete(sessionId)
    }

    override suspend fun getKeyGenResult(sessionId: String): Result<KeyGenResult> {
        return getKeyGenEngine().getKeyGenResult(sessionId)
    }

    override suspend fun executeKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit
    ): Result<KeyGenResult> {
        Log.d(TAG, "executeKeyGen using ${keyGenMode} mode")
        return getKeyGenEngine().executeKeyGen(config, onProgress)
    }

    // ============================================================
    // SIGNING - Delegates to appropriate engine
    // ============================================================

    private fun getSigningEngine(): TssEngine {
        return when (signingMode) {
            TssEngineMode.CLIENT_SIDE -> clientEngine ?: serverEngine
            else -> serverEngine
        }
    }

    override suspend fun startSigning(config: SigningConfig): Result<TssSession> {
        return getSigningEngine().startSigning(config)
    }

    override suspend fun processSigningMessage(
        sessionId: String,
        message: TssMessage
    ): Result<List<TssMessage>> {
        return getSigningEngine().processSigningMessage(sessionId, message)
    }

    override suspend fun getSigningOutgoingMessages(sessionId: String): Result<List<TssMessage>> {
        return getSigningEngine().getSigningOutgoingMessages(sessionId)
    }

    override suspend fun isSigningComplete(sessionId: String): Result<Boolean> {
        return getSigningEngine().isSigningComplete(sessionId)
    }

    override suspend fun getSigningResult(sessionId: String): Result<SignatureResult> {
        return getSigningEngine().getSigningResult(sessionId)
    }

    override suspend fun executeSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit
    ): Result<SignatureResult> {
        Log.d(TAG, "executeSigning using ${signingMode} mode")
        return getSigningEngine().executeSigning(config, onProgress)
    }

    // ============================================================
    // SESSION MANAGEMENT - Uses both engines
    // ============================================================

    override suspend fun getSessionStatus(sessionId: String): Result<TssSession> {
        // Try both engines
        val serverResult = serverEngine.getSessionStatus(sessionId)
        if (serverResult.isSuccess) return serverResult

        return clientEngine?.getSessionStatus(sessionId)
            ?: serverResult
    }

    override suspend fun cancelSession(sessionId: String): Result<Unit> {
        serverEngine.cancelSession(sessionId)
        clientEngine?.cancelSession(sessionId)
        return Result.success(Unit)
    }

    override suspend fun cleanupSessions(): Result<Unit> {
        serverEngine.cleanupSessions()
        clientEngine?.cleanupSessions()
        return Result.success(Unit)
    }
}
