package com.threshwallet.app.tss.coordinator

import android.util.Log
import com.threshwallet.app.tss.engine.TssEngine
import com.threshwallet.app.tss.engine.TssEngineMode
import com.threshwallet.app.tss.models.*
import com.threshwallet.app.tss.relay.RelayRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * TssCoordinator - Orchestrates MPC (Multi-Party Computation) sessions
 *
 * This is the main entry point for TSS operations. It coordinates:
 * 1. TssEngine (computation - server-side or client-side)
 * 2. RelayRepository (P2P message relay)
 * 3. Session lifecycle management
 *
 * Supports both:
 * - MVP Mode: Server-side computation (TssEngine delegates to backend)
 * - Production Mode: Client-side MPC (TssEngine uses Gomobile)
 *
 * Usage:
 * ```kotlin
 * val result = coordinator.executeKeyGen(config) { progress ->
 *     updateUI(progress)
 * }
 * ```
 */
interface TssCoordinator {

    /**
     * Current coordinator mode
     */
    val mode: TssEngineMode

    /**
     * Check if coordinator is ready for operations
     */
    fun isReady(): Boolean

    /**
     * Register this device with relay server
     * Must be called before any TSS operations
     */
    suspend fun initialize(): Result<Unit>

    /**
     * Execute complete key generation flow
     *
     * @param config KeyGen configuration (partyId, threshold, etc.)
     * @param onProgress Progress callback (0-100)
     * @return KeyGenResult containing share data and public key
     */
    suspend fun executeKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit = {}
    ): Result<KeyGenResult>

    /**
     * Execute complete signing flow
     *
     * @param config Signing configuration (shareData, messageHash, etc.)
     * @param onProgress Progress callback (0-100)
     * @return SignatureResult containing r, s, v
     */
    suspend fun executeSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit = {}
    ): Result<SignatureResult>

    /**
     * Cancel an active session
     */
    suspend fun cancelSession(sessionId: String): Result<Unit>

    /**
     * Clean up all resources
     */
    fun cleanup()
}

/**
 * Implementation of TssCoordinator
 */
class TssCoordinatorImpl(
    private val tssEngine: TssEngine,
    private val relayRepository: RelayRepository,
    private val deviceId: String
) : TssCoordinator {

    companion object {
        private const val TAG = "TssCoordinator"
        private const val MESSAGE_TIMEOUT_MS = 30_000L
        private const val SESSION_TIMEOUT_MS = 120_000L
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Active sessions
    private val activeSessions = mutableMapOf<String, TssSession>()

    // Message collection jobs
    private val messageJobs = mutableMapOf<String, Job>()

    override val mode: TssEngineMode
        get() = tssEngine.getMode()

    override fun isReady(): Boolean {
        return tssEngine.isReady()
    }

    override suspend fun initialize(): Result<Unit> {
        return try {
            Log.d(TAG, "Initializing TssCoordinator in ${mode} mode")

            // Register device with relay
            val registerResult = relayRepository.registerDevice()
            if (registerResult.isFailure) {
                return Result.failure(
                    TssException("Failed to register device: ${registerResult.exceptionOrNull()?.message}")
                )
            }

            // Connect to relay WebSocket
            val connectResult = relayRepository.connect()
            if (connectResult.isFailure) {
                Log.w(TAG, "WebSocket connection failed, will use HTTP fallback")
            }

            Log.d(TAG, "TssCoordinator initialized successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Initialization failed: ${e.message}", e)
            Result.failure(TssException("Initialization failed: ${e.message}", e))
        }
    }

    override suspend fun executeKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit
    ): Result<KeyGenResult> {
        return try {
            Log.d(TAG, "Starting KeyGen: mode=$mode, partyId=${config.partyId}")
            onProgress(5)

            when (mode) {
                TssEngineMode.SERVER_SIDE -> {
                    // MVP Mode: Delegate entirely to server
                    executeServerSideKeyGen(config, onProgress)
                }
                TssEngineMode.CLIENT_SIDE -> {
                    // Production Mode: Local MPC with relay
                    executeClientSideKeyGen(config, onProgress)
                }
                TssEngineMode.HYBRID -> {
                    // Hybrid: Try client-side first, fallback to server
                    executeHybridKeyGen(config, onProgress)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "KeyGen failed: ${e.message}", e)
            Result.failure(TssException("KeyGen failed: ${e.message}", e))
        }
    }

    override suspend fun executeSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit
    ): Result<SignatureResult> {
        return try {
            Log.d(TAG, "Starting Signing: mode=$mode, partyId=${config.partyId}")
            onProgress(5)

            when (mode) {
                TssEngineMode.SERVER_SIDE -> {
                    executeServerSideSigning(config, onProgress)
                }
                TssEngineMode.CLIENT_SIDE -> {
                    executeClientSideSigning(config, onProgress)
                }
                TssEngineMode.HYBRID -> {
                    executeHybridSigning(config, onProgress)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Signing failed: ${e.message}", e)
            Result.failure(TssException("Signing failed: ${e.message}", e))
        }
    }

    override suspend fun cancelSession(sessionId: String): Result<Unit> {
        return try {
            // Cancel message collection job
            messageJobs[sessionId]?.cancel()
            messageJobs.remove(sessionId)

            // Cancel on engine
            tssEngine.cancelSession(sessionId)

            // Unsubscribe from relay
            relayRepository.unsubscribeFromSession(sessionId)

            activeSessions.remove(sessionId)

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(TssException("Cancel failed: ${e.message}", e))
        }
    }

    override fun cleanup() {
        scope.cancel()
        messageJobs.values.forEach { it.cancel() }
        messageJobs.clear()
        activeSessions.clear()
        relayRepository.cleanup()
    }

    // ============================================================
    // SERVER-SIDE (MVP) IMPLEMENTATIONS
    // ============================================================

    private suspend fun executeServerSideKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit
    ): Result<KeyGenResult> {
        // In server-side mode, the engine handles everything
        // No relay coordination needed - server does MPC internally
        return tssEngine.executeKeyGen(config, onProgress)
    }

    private suspend fun executeServerSideSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit
    ): Result<SignatureResult> {
        return tssEngine.executeSigning(config, onProgress)
    }

    // ============================================================
    // CLIENT-SIDE (PRODUCTION) IMPLEMENTATIONS
    // ============================================================

    private suspend fun executeClientSideKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit
    ): Result<KeyGenResult> {
        return withContext(Dispatchers.IO) {
            try {
                onProgress(10)

                // 1. Create session on relay
                val createResult = relayRepository.createSession(
                    sessionId = config.sessionId,
                    parties = config.partyIds,
                    type = TssSessionType.KEYGEN,
                    threshold = config.threshold
                )
                if (createResult.isFailure) {
                    return@withContext Result.failure(
                        createResult.exceptionOrNull() ?: TssException("Create session failed")
                    )
                }
                onProgress(15)

                // 2. Start local KeyGen
                val startResult = tssEngine.startKeyGen(config)
                val session = startResult.getOrElse {
                    return@withContext Result.failure(it)
                }
                activeSessions[session.sessionId] = session
                onProgress(20)

                // 3. Subscribe to session messages
                relayRepository.subscribeToSession(session.sessionId)

                // 4. Start message loop
                val result = runMpcProtocol(
                    sessionId = session.sessionId,
                    isKeyGen = true,
                    onProgress = { progress ->
                        // Map 20-90 range for MPC rounds
                        onProgress(20 + (progress * 0.7).toInt())
                    }
                )

                if (result.isFailure) {
                    return@withContext Result.failure(result.exceptionOrNull()!!)
                }

                onProgress(95)

                // 5. Get result
                val keyGenResult = tssEngine.getKeyGenResult(session.sessionId)
                onProgress(100)

                // Cleanup
                relayRepository.unsubscribeFromSession(session.sessionId)
                activeSessions.remove(session.sessionId)

                keyGenResult
            } catch (e: Exception) {
                Result.failure(TssException("Client-side KeyGen failed: ${e.message}", e))
            }
        }
    }

    private suspend fun executeClientSideSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit
    ): Result<SignatureResult> {
        return withContext(Dispatchers.IO) {
            try {
                onProgress(10)

                // 1. Create session on relay
                val createResult = relayRepository.createSession(
                    sessionId = config.sessionId,
                    parties = config.partyIds,
                    type = TssSessionType.SIGNING,
                    threshold = config.threshold
                )
                if (createResult.isFailure) {
                    return@withContext Result.failure(
                        createResult.exceptionOrNull() ?: TssException("Create session failed")
                    )
                }
                onProgress(15)

                // 2. Start local Signing
                val startResult = tssEngine.startSigning(config)
                val session = startResult.getOrElse {
                    return@withContext Result.failure(it)
                }
                activeSessions[session.sessionId] = session
                onProgress(20)

                // 3. Subscribe to session messages
                relayRepository.subscribeToSession(session.sessionId)

                // 4. Run MPC protocol
                val result = runMpcProtocol(
                    sessionId = session.sessionId,
                    isKeyGen = false,
                    onProgress = { progress ->
                        onProgress(20 + (progress * 0.7).toInt())
                    }
                )

                if (result.isFailure) {
                    return@withContext Result.failure(result.exceptionOrNull()!!)
                }

                onProgress(95)

                // 5. Get result
                val signingResult = tssEngine.getSigningResult(session.sessionId)
                onProgress(100)

                // Cleanup
                relayRepository.unsubscribeFromSession(session.sessionId)
                activeSessions.remove(session.sessionId)

                signingResult
            } catch (e: Exception) {
                Result.failure(TssException("Client-side Signing failed: ${e.message}", e))
            }
        }
    }

    // ============================================================
    // HYBRID MODE IMPLEMENTATIONS
    // ============================================================

    private suspend fun executeHybridKeyGen(
        config: KeyGenConfig,
        onProgress: (Int) -> Unit
    ): Result<KeyGenResult> {
        // Try client-side first
        val clientResult = executeClientSideKeyGen(config, onProgress)
        if (clientResult.isSuccess) {
            return clientResult
        }

        // Fallback to server-side
        Log.w(TAG, "Client-side KeyGen failed, falling back to server-side")
        return executeServerSideKeyGen(config, onProgress)
    }

    private suspend fun executeHybridSigning(
        config: SigningConfig,
        onProgress: (Int) -> Unit
    ): Result<SignatureResult> {
        val clientResult = executeClientSideSigning(config, onProgress)
        if (clientResult.isSuccess) {
            return clientResult
        }

        Log.w(TAG, "Client-side Signing failed, falling back to server-side")
        return executeServerSideSigning(config, onProgress)
    }

    // ============================================================
    // MPC PROTOCOL RUNNER
    // ============================================================

    /**
     * Run the MPC protocol - handles message exchange between parties
     */
    @Suppress("UNREACHABLE_CODE")
    private suspend fun runMpcProtocol(
        sessionId: String,
        isKeyGen: Boolean,
        onProgress: (Int) -> Unit
    ): Result<Unit> {
        try {
            return withContext(Dispatchers.IO) {
                val startTime = System.currentTimeMillis()
                var lastMessageTime = startTime
                var roundProgress = 0

                // Collect outgoing messages and send them
                val outgoingJob = scope.launch {
                    while (isActive) {
                        val outMessages = if (isKeyGen) {
                            tssEngine.getKeyGenOutgoingMessages(sessionId)
                        } else {
                            tssEngine.getSigningOutgoingMessages(sessionId)
                        }

                        outMessages.getOrNull()?.forEach { msg ->
                            relayRepository.sendMessage(msg)
                        }

                        delay(100) // Small delay between checks
                    }
                }

                // Process incoming messages
                val incomingJob = scope.launch {
                    relayRepository.incomingMessages
                        .filter { it.sessionId == sessionId }
                        .collect { message ->
                            lastMessageTime = System.currentTimeMillis()

                            val processResult = if (isKeyGen) {
                                tssEngine.processKeyGenMessage(sessionId, message)
                            } else {
                                tssEngine.processSigningMessage(sessionId, message)
                            }

                            processResult.getOrNull()?.forEach { outMsg ->
                                relayRepository.sendMessage(outMsg)
                            }

                            // Update progress based on round
                            roundProgress = minOf(roundProgress + 10, 90)
                            onProgress(roundProgress)
                        }
                }

                // Store jobs for cancellation
                messageJobs[sessionId] = outgoingJob

                // Wait for completion or timeout
                while (true) {
                    val isComplete = if (isKeyGen) {
                        tssEngine.isKeyGenComplete(sessionId).getOrNull() ?: false
                    } else {
                        tssEngine.isSigningComplete(sessionId).getOrNull() ?: false
                    }

                    if (isComplete) {
                        outgoingJob.cancel()
                        incomingJob.cancel()
                        onProgress(100)
                        return@withContext Result.success(Unit)
                    }

                    // Check timeouts
                    val elapsed = System.currentTimeMillis() - startTime
                    val sinceLast = System.currentTimeMillis() - lastMessageTime

                    if (elapsed > SESSION_TIMEOUT_MS) {
                        outgoingJob.cancel()
                        incomingJob.cancel()
                        return@withContext Result.failure(
                            TssTimeoutException("Session timeout", sessionId)
                        )
                    }

                    if (sinceLast > MESSAGE_TIMEOUT_MS) {
                        // Try HTTP polling as fallback
                        val pollResult = relayRepository.pollMessages(sessionId)
                        pollResult.getOrNull()?.forEach { message ->
                            lastMessageTime = System.currentTimeMillis()
                            if (isKeyGen) {
                                tssEngine.processKeyGenMessage(sessionId, message)
                            } else {
                                tssEngine.processSigningMessage(sessionId, message)
                            }
                        }
                    }

                    delay(500)
                }

                // Unreachable but needed for type inference
                @Suppress("UNREACHABLE_CODE")
                Result.success(Unit)
            }
        } catch (e: Exception) {
            return Result.failure(TssException("MPC protocol error: ${e.message}", e))
        }
    }
}

/**
 * Factory for creating TssCoordinator instances
 */
object TssCoordinatorFactory {

    fun create(
        tssEngine: TssEngine,
        relayRepository: RelayRepository,
        deviceId: String
    ): TssCoordinator {
        return TssCoordinatorImpl(
            tssEngine = tssEngine,
            relayRepository = relayRepository,
            deviceId = deviceId
        )
    }
}
