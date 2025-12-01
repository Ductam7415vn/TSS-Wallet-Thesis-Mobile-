package com.threshwallet.app.tss.engine

import com.threshwallet.app.tss.models.*

/**
 * TSS Engine Interface
 *
 * This interface abstracts the TSS computation layer, allowing:
 * - MVP Mode: Server-side computation (current)
 * - Production Mode: Client-side MPC via Gomobile (future)
 *
 * The implementation can be swapped without changing the rest of the app.
 */
interface TssEngine {

    /**
     * Get engine mode
     */
    fun getMode(): TssEngineMode

    /**
     * Check if engine is ready for operations
     */
    fun isReady(): Boolean

    // ============================================================
    // KEYGEN OPERATIONS
    // ============================================================

    /**
     * Start a new KeyGen session
     *
     * @param config KeyGen configuration
     * @return Session information
     */
    suspend fun startKeyGen(config: KeyGenConfig): Result<TssSession>

    /**
     * Process incoming KeyGen message (for client-side MPC)
     *
     * @param sessionId Session ID
     * @param message Incoming message from peer
     * @return Outgoing messages to send to peers (if any)
     */
    suspend fun processKeyGenMessage(
        sessionId: String,
        message: TssMessage
    ): Result<List<TssMessage>>

    /**
     * Get outgoing KeyGen messages (for client-side MPC)
     *
     * @param sessionId Session ID
     * @return Pending messages to send
     */
    suspend fun getKeyGenOutgoingMessages(sessionId: String): Result<List<TssMessage>>

    /**
     * Check if KeyGen is complete
     *
     * @param sessionId Session ID
     * @return True if complete
     */
    suspend fun isKeyGenComplete(sessionId: String): Result<Boolean>

    /**
     * Get KeyGen result
     *
     * @param sessionId Session ID
     * @return KeyGen result with share data
     */
    suspend fun getKeyGenResult(sessionId: String): Result<KeyGenResult>

    /**
     * Execute full KeyGen flow (convenience method)
     *
     * For MVP: Calls server API
     * For Production: Manages local MPC rounds
     *
     * @param config KeyGen configuration
     * @param onProgress Progress callback (0-100)
     * @return KeyGen result
     */
    suspend fun executeKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit = {}
    ): Result<KeyGenResult>

    // ============================================================
    // SIGNING OPERATIONS
    // ============================================================

    /**
     * Start a new Signing session
     *
     * @param config Signing configuration
     * @return Session information
     */
    suspend fun startSigning(config: SigningConfig): Result<TssSession>

    /**
     * Process incoming Signing message (for client-side MPC)
     *
     * @param sessionId Session ID
     * @param message Incoming message from peer
     * @return Outgoing messages to send to peers (if any)
     */
    suspend fun processSigningMessage(
        sessionId: String,
        message: TssMessage
    ): Result<List<TssMessage>>

    /**
     * Get outgoing Signing messages (for client-side MPC)
     *
     * @param sessionId Session ID
     * @return Pending messages to send
     */
    suspend fun getSigningOutgoingMessages(sessionId: String): Result<List<TssMessage>>

    /**
     * Check if Signing is complete
     *
     * @param sessionId Session ID
     * @return True if complete
     */
    suspend fun isSigningComplete(sessionId: String): Result<Boolean>

    /**
     * Get Signing result
     *
     * @param sessionId Session ID
     * @return Signature result
     */
    suspend fun getSigningResult(sessionId: String): Result<SignatureResult>

    /**
     * Execute full Signing flow (convenience method)
     *
     * @param config Signing configuration
     * @param onProgress Progress callback (0-100)
     * @return Signature result
     */
    suspend fun executeSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit = {}
    ): Result<SignatureResult>

    // ============================================================
    // SESSION MANAGEMENT
    // ============================================================

    /**
     * Get session status
     */
    suspend fun getSessionStatus(sessionId: String): Result<TssSession>

    /**
     * Cancel/abort a session
     */
    suspend fun cancelSession(sessionId: String): Result<Unit>

    /**
     * Clean up completed/failed sessions
     */
    suspend fun cleanupSessions(): Result<Unit>
}

/**
 * TSS Engine operation mode
 */
enum class TssEngineMode {
    /**
     * Server-side computation (MVP)
     * - KeyGen/Signing happens on backend
     * - Android sends config, receives results
     */
    SERVER_SIDE,

    /**
     * Client-side MPC (Production)
     * - KeyGen/Signing happens on device
     * - Backend only relays encrypted messages
     * - Uses Gomobile bindings
     */
    CLIENT_SIDE,

    /**
     * Hybrid mode (transitional)
     * - Some operations server-side
     * - Some operations client-side
     */
    HYBRID
}

/**
 * Factory for creating TssEngine instances
 */
object TssEngineFactory {

    private var instance: TssEngine? = null
    private var mode: TssEngineMode = TssEngineMode.SERVER_SIDE

    /**
     * Get the current TssEngine instance
     *
     * @param forceMode Force a specific mode (optional)
     */
    fun getInstance(forceMode: TssEngineMode? = null): TssEngine {
        val targetMode = forceMode ?: mode

        // Return existing instance if mode matches
        instance?.let {
            if (it.getMode() == targetMode) return it
        }

        // Create new instance based on mode
        val engine = when (targetMode) {
            TssEngineMode.SERVER_SIDE -> ServerSideTssEngine()
            TssEngineMode.CLIENT_SIDE -> {
                // Check if Gomobile library is available
                if (isGomobileAvailable()) {
                    GomobileTssEngine()
                } else {
                    throw IllegalStateException(
                        "Client-side mode requires Gomobile library. " +
                        "Please ensure tsslib.aar is included in the project."
                    )
                }
            }
            TssEngineMode.HYBRID -> HybridTssEngine()
        }

        instance = engine
        return engine
    }

    /**
     * Set the default mode
     */
    fun setMode(newMode: TssEngineMode) {
        if (newMode != mode) {
            mode = newMode
            instance = null  // Force recreation on next getInstance()
        }
    }

    /**
     * Get current mode
     */
    fun getMode(): TssEngineMode = mode

    /**
     * Check if Gomobile TSS library is available
     */
    fun isGomobileAvailable(): Boolean {
        return try {
            // Try to load the Gomobile class
            // When integrated: Class.forName("tsslib.Tsslib")
            false  // Not available yet in MVP
        } catch (e: ClassNotFoundException) {
            false
        }
    }

    /**
     * Reset factory (for testing)
     */
    fun reset() {
        instance = null
        mode = TssEngineMode.SERVER_SIDE
    }
}
