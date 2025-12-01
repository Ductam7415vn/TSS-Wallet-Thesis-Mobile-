package com.threshwallet.app.tss.relay

import android.util.Log
import com.threshwallet.app.tss.crypto.E2ECrypto
import com.threshwallet.app.tss.crypto.E2ECryptoFactory
import com.threshwallet.app.tss.crypto.E2EKeyPair
import com.threshwallet.app.tss.models.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Repository for Relay Server communication
 *
 * Handles:
 * - Device registration with E2E key exchange
 * - Session management
 * - Message sending/receiving (both HTTP and WebSocket)
 * - E2E encryption/decryption of messages
 */
interface RelayRepository {

    /**
     * Connection state
     */
    val connectionState: StateFlow<ConnectionState>

    /**
     * Incoming messages (decrypted)
     */
    val incomingMessages: SharedFlow<TssMessage>

    /**
     * Session events
     */
    val sessionEvents: SharedFlow<WsSessionEvent>

    /**
     * Register this device with the relay server
     * @return Device registration info
     */
    suspend fun registerDevice(): Result<RelayRegisterResponse>

    /**
     * Connect to relay server via WebSocket
     */
    suspend fun connect(): Result<Unit>

    /**
     * Disconnect from relay server
     */
    suspend fun disconnect()

    /**
     * Create a new MPC session
     */
    suspend fun createSession(
        sessionId: String,
        parties: List<String>,
        type: TssSessionType,
        threshold: Int
    ): Result<RelayCreateSessionResponse>

    /**
     * Join an existing session
     */
    suspend fun joinSession(sessionId: String): Result<RelaySessionStatusResponse>

    /**
     * Subscribe to session messages via WebSocket
     */
    suspend fun subscribeToSession(sessionId: String)

    /**
     * Unsubscribe from session
     */
    suspend fun unsubscribeFromSession(sessionId: String)

    /**
     * Send message to peer(s) - will be E2E encrypted
     */
    suspend fun sendMessage(message: TssMessage): Result<RelaySendMessageResponse>

    /**
     * Poll for messages (HTTP fallback)
     */
    suspend fun pollMessages(sessionId: String? = null): Result<List<TssMessage>>

    /**
     * Get peer's public key for E2E encryption
     */
    suspend fun getPeerPublicKey(peerId: String): Result<ByteArray>

    /**
     * Clean up resources
     */
    fun cleanup()
}

/**
 * Implementation of RelayRepository
 */
class RelayRepositoryImpl(
    private val relayApiService: RelayApiService,
    private val deviceId: String,
    private val authToken: String,
    private val baseUrl: String
) : RelayRepository {

    companion object {
        private const val TAG = "RelayRepository"
    }

    // Coroutine scope for background operations
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // E2E Crypto
    private val e2eCrypto: E2ECrypto = E2ECryptoFactory.getInstance()
    private var keyPair: E2EKeyPair? = null

    // Peer public keys cache
    private val peerPublicKeys = mutableMapOf<String, ByteArray>()

    // Shared secrets cache (deviceId -> sharedSecret)
    private val sharedSecrets = mutableMapOf<String, ByteArray>()

    // WebSocket client
    private var wsClient: RelayWebSocketClient? = null

    // Incoming messages (decrypted)
    private val _incomingMessages = kotlinx.coroutines.flow.MutableSharedFlow<TssMessage>(
        replay = 0,
        extraBufferCapacity = 100
    )
    override val incomingMessages: SharedFlow<TssMessage> = _incomingMessages

    // Connection state (delegated from WebSocket)
    override val connectionState: StateFlow<ConnectionState>
        get() = wsClient?.connectionState
            ?: kotlinx.coroutines.flow.MutableStateFlow(ConnectionState.Disconnected)

    // Session events
    override val sessionEvents: SharedFlow<WsSessionEvent>
        get() = wsClient?.sessionEvents
            ?: kotlinx.coroutines.flow.MutableSharedFlow()

    init {
        // Generate key pair on initialization
        keyPair = e2eCrypto.generateKeyPair()
        Log.d(TAG, "E2E key pair generated")
    }

    override suspend fun registerDevice(): Result<RelayRegisterResponse> {
        return try {
            val publicKey = keyPair?.publicKeyBase64()
                ?: return Result.failure(TssException("Key pair not initialized"))

            val request = RelayRegisterRequest(
                deviceId = deviceId,
                publicKey = publicKey,
                pushToken = null  // TODO: Add FCM token
            )

            val response = relayApiService.registerDevice(request)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))
                Log.d(TAG, "Device registered: ${body.deviceId}")
                Result.success(body)
            } else {
                Result.failure(TssException("Registration failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Registration error: ${e.message}", e)
            Result.failure(TssException("Registration error: ${e.message}", e))
        }
    }

    override suspend fun connect(): Result<Unit> {
        return try {
            // Create WebSocket client if not exists
            if (wsClient == null) {
                wsClient = RelayWebSocketClient(baseUrl, deviceId, authToken)

                // Subscribe to incoming messages and decrypt them
                scope.launch {
                    wsClient?.incomingMessages?.collect { notification ->
                        handleIncomingMessage(notification)
                    }
                }
            }

            wsClient?.connect()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(TssException("Connect error: ${e.message}", e))
        }
    }

    override suspend fun disconnect() {
        wsClient?.disconnect()
    }

    override suspend fun createSession(
        sessionId: String,
        parties: List<String>,
        type: TssSessionType,
        threshold: Int
    ): Result<RelayCreateSessionResponse> {
        return try {
            val request = RelayCreateSessionRequest(
                sessionId = sessionId,
                parties = parties,
                type = when (type) {
                    TssSessionType.KEYGEN -> "keygen"
                    TssSessionType.SIGNING -> "signing"
                },
                threshold = threshold
            )

            val response = relayApiService.createSession(request)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))

                // Pre-fetch peer public keys
                parties.filter { it != deviceId }.forEach { peerId ->
                    getPeerPublicKey(peerId)
                }

                Result.success(body)
            } else {
                Result.failure(TssException("Create session failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Create session error: ${e.message}", e))
        }
    }

    override suspend fun joinSession(sessionId: String): Result<RelaySessionStatusResponse> {
        return try {
            val response = relayApiService.joinSession(
                sessionId = sessionId,
                request = mapOf("deviceId" to deviceId)
            )

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))

                // Pre-fetch peer public keys
                body.parties.filter { it != deviceId }.forEach { peerId ->
                    getPeerPublicKey(peerId)
                }

                Result.success(body)
            } else {
                Result.failure(TssException("Join session failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Join session error: ${e.message}", e))
        }
    }

    override suspend fun subscribeToSession(sessionId: String) {
        wsClient?.subscribeToSession(sessionId)
    }

    override suspend fun unsubscribeFromSession(sessionId: String) {
        wsClient?.unsubscribeFromSession(sessionId)
    }

    override suspend fun sendMessage(message: TssMessage): Result<RelaySendMessageResponse> {
        return try {
            // Encrypt payload for each recipient
            val encryptedPayload = if (message.isBroadcast || message.to.size > 1) {
                // For broadcast, we need to encrypt for each recipient separately
                // For simplicity in MVP, we'll use a common key (not ideal for production)
                // Production should encrypt separately for each recipient
                encryptForRecipient(message.payload, message.to.first())
            } else {
                encryptForRecipient(message.payload, message.to.first())
            }

            val request = RelaySendMessageRequest(
                sessionId = message.sessionId,
                from = message.from,
                to = message.to,
                payload = encryptedPayload,
                round = message.round,
                isBroadcast = message.isBroadcast
            )

            val response = relayApiService.sendMessage(request)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))
                Result.success(body)
            } else {
                Result.failure(TssMessageException(
                    "Send message failed: ${response.code()}",
                    null
                ))
            }
        } catch (e: Exception) {
            Result.failure(TssMessageException("Send message error: ${e.message}", null, e))
        }
    }

    override suspend fun pollMessages(sessionId: String?): Result<List<TssMessage>> {
        return try {
            val response = relayApiService.getMessages(
                deviceId = deviceId,
                sessionId = sessionId
            )

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))

                // Decrypt messages
                val decryptedMessages = body.messages.mapNotNull { relayMsg ->
                    try {
                        decryptMessage(relayMsg)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to decrypt message: ${e.message}")
                        null
                    }
                }

                // Acknowledge messages
                body.messages.forEach { msg ->
                    try {
                        val ackRequest = RelayAckRequest(
                            messageId = msg.messageId,
                            deviceId = deviceId
                        )
                        relayApiService.acknowledgeMessage(ackRequest)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to ack message: ${msg.messageId}")
                    }
                }

                Result.success(decryptedMessages)
            } else {
                Result.failure(TssException("Poll messages failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Poll messages error: ${e.message}", e))
        }
    }

    override suspend fun getPeerPublicKey(peerId: String): Result<ByteArray> {
        // Check cache first
        peerPublicKeys[peerId]?.let { return Result.success(it) }

        return try {
            val response = relayApiService.getDevicePublicKey(peerId)

            if (response.isSuccessful) {
                val body = response.body()
                    ?: return Result.failure(TssException("Empty response"))

                val publicKey = android.util.Base64.decode(
                    body.publicKey,
                    android.util.Base64.NO_WRAP
                )

                peerPublicKeys[peerId] = publicKey

                // Pre-compute shared secret
                keyPair?.let { kp ->
                    val sharedSecret = e2eCrypto.computeSharedSecret(kp.privateKey, publicKey)
                    sharedSecrets[peerId] = sharedSecret
                }

                Result.success(publicKey)
            } else {
                Result.failure(TssException("Get peer public key failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(TssException("Get peer public key error: ${e.message}", e))
        }
    }

    override fun cleanup() {
        wsClient?.cleanup()
        wsClient = null
        peerPublicKeys.clear()
        sharedSecrets.clear()
    }

    // ============================================================
    // PRIVATE HELPERS
    // ============================================================

    /**
     * Handle incoming WebSocket message - decrypt and emit
     */
    private suspend fun handleIncomingMessage(notification: WsMessageNotification) {
        try {
            val tssMessage = decryptNotification(notification)
            _incomingMessages.emit(tssMessage)

            // Acknowledge
            wsClient?.acknowledgeMessage(notification.sessionId) // Using sessionId as messageId placeholder
        } catch (e: Exception) {
            Log.e(TAG, "Failed to handle incoming message: ${e.message}", e)
        }
    }

    /**
     * Encrypt payload for a specific recipient
     */
    private fun encryptForRecipient(payload: ByteArray, recipientId: String): String {
        val sharedSecret = sharedSecrets[recipientId]
            ?: throw TssException("No shared secret for $recipientId - call getPeerPublicKey first")

        return e2eCrypto.encryptToBase64(sharedSecret, payload)
    }

    /**
     * Decrypt a relay message
     */
    private fun decryptMessage(relayMsg: RelayMessage): TssMessage {
        val sharedSecret = sharedSecrets[relayMsg.from]
            ?: throw TssException("No shared secret for ${relayMsg.from}")

        val decryptedPayload = e2eCrypto.decryptFromBase64(sharedSecret, relayMsg.payload)

        return TssMessage(
            sessionId = relayMsg.sessionId,
            round = relayMsg.round,
            from = relayMsg.from,
            to = listOf(deviceId),
            payload = decryptedPayload,
            isBroadcast = false,
            timestamp = relayMsg.timestamp
        )
    }

    /**
     * Decrypt a WebSocket notification
     */
    private fun decryptNotification(notification: WsMessageNotification): TssMessage {
        val sharedSecret = sharedSecrets[notification.from]
            ?: throw TssException("No shared secret for ${notification.from}")

        val decryptedPayload = e2eCrypto.decryptFromBase64(sharedSecret, notification.payload)

        return TssMessage(
            sessionId = notification.sessionId,
            round = notification.round,
            from = notification.from,
            to = listOf(deviceId),
            payload = decryptedPayload,
            isBroadcast = false,
            timestamp = notification.timestamp
        )
    }
}
