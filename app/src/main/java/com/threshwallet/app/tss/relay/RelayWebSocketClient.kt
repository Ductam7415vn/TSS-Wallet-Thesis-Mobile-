package com.threshwallet.app.tss.relay

import android.util.Log
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.threshwallet.app.tss.models.*
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import okhttp3.*
import java.util.concurrent.TimeUnit

/**
 * WebSocket client for Relay Server communication
 *
 * Handles:
 * - Connection management with auto-reconnect
 * - Authentication
 * - Session subscription
 * - Message sending/receiving
 * - Heartbeat (ping/pong)
 */
class RelayWebSocketClient(
    private val baseUrl: String,
    private val deviceId: String,
    private val authToken: String
) {
    companion object {
        private const val TAG = "RelayWebSocket"
        private const val RECONNECT_DELAY_MS = 3000L
        private const val PING_INTERVAL_MS = 30000L
        private const val MAX_RECONNECT_ATTEMPTS = 5
    }

    // OkHttp client
    private val okHttpClient = OkHttpClient.Builder()
        .pingInterval(PING_INTERVAL_MS, TimeUnit.MILLISECONDS)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    // Moshi for JSON
    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    // WebSocket instance
    private var webSocket: WebSocket? = null

    // Connection state
    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    // Incoming messages channel
    private val _incomingMessages = MutableSharedFlow<WsMessageNotification>(
        replay = 0,
        extraBufferCapacity = 100
    )
    val incomingMessages: SharedFlow<WsMessageNotification> = _incomingMessages.asSharedFlow()

    // Session events channel
    private val _sessionEvents = MutableSharedFlow<WsSessionEvent>(
        replay = 0,
        extraBufferCapacity = 10
    )
    val sessionEvents: SharedFlow<WsSessionEvent> = _sessionEvents.asSharedFlow()

    // Error events
    private val _errors = MutableSharedFlow<WsErrorMessage>(
        replay = 0,
        extraBufferCapacity = 10
    )
    val errors: SharedFlow<WsErrorMessage> = _errors.asSharedFlow()

    // Reconnect tracking
    private var reconnectAttempts = 0
    private var reconnectJob: Job? = null

    // Coroutine scope
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // Subscribed sessions
    private val subscribedSessions = mutableSetOf<String>()

    /**
     * Connect to relay server
     */
    fun connect() {
        if (_connectionState.value is ConnectionState.Connected ||
            _connectionState.value is ConnectionState.Connecting) {
            Log.d(TAG, "Already connected or connecting")
            return
        }

        _connectionState.value = ConnectionState.Connecting

        val wsUrl = buildWsUrl()
        Log.d(TAG, "Connecting to: $wsUrl")

        val request = Request.Builder()
            .url(wsUrl)
            .build()

        webSocket = okHttpClient.newWebSocket(request, createWebSocketListener())
    }

    /**
     * Disconnect from relay server
     */
    fun disconnect() {
        Log.d(TAG, "Disconnecting...")
        reconnectJob?.cancel()
        webSocket?.close(1000, "Client disconnect")
        webSocket = null
        _connectionState.value = ConnectionState.Disconnected
        subscribedSessions.clear()
    }

    /**
     * Subscribe to a session for receiving messages
     */
    fun subscribeToSession(sessionId: String) {
        if (_connectionState.value !is ConnectionState.Connected) {
            Log.w(TAG, "Cannot subscribe: not connected")
            return
        }

        val message = WsSubscribeMessage(sessionId = sessionId)
        sendJson(message)
        subscribedSessions.add(sessionId)
        Log.d(TAG, "Subscribed to session: $sessionId")
    }

    /**
     * Unsubscribe from a session
     */
    fun unsubscribeFromSession(sessionId: String) {
        if (_connectionState.value !is ConnectionState.Connected) {
            return
        }

        val message = mapOf(
            "type" to WsMessageType.UNSUBSCRIBE,
            "sessionId" to sessionId
        )
        sendJson(message)
        subscribedSessions.remove(sessionId)
        Log.d(TAG, "Unsubscribed from session: $sessionId")
    }

    /**
     * Acknowledge message receipt
     */
    fun acknowledgeMessage(messageId: String) {
        if (_connectionState.value !is ConnectionState.Connected) {
            return
        }

        val message = WsAckMessage(messageId = messageId)
        sendJson(message)
    }

    /**
     * Send ping to keep connection alive
     */
    private fun sendPing() {
        val message = mapOf("type" to WsMessageType.PING)
        sendJson(message)
    }

    /**
     * Build WebSocket URL with query parameters
     */
    private fun buildWsUrl(): String {
        val wsScheme = if (baseUrl.startsWith("https")) "wss" else "ws"
        val host = baseUrl.removePrefix("https://").removePrefix("http://")
        return "$wsScheme://$host/relay/ws?deviceId=$deviceId&token=$authToken"
    }

    /**
     * Create WebSocket listener
     */
    private fun createWebSocketListener(): WebSocketListener {
        return object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                Log.d(TAG, "WebSocket connected")
                reconnectAttempts = 0

                // Send authentication
                sendAuth()
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                Log.v(TAG, "Received: $text")
                handleMessage(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closing: $code - $reason")
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                Log.d(TAG, "WebSocket closed: $code - $reason")
                _connectionState.value = ConnectionState.Disconnected

                // Auto-reconnect if not intentional close
                if (code != 1000) {
                    scheduleReconnect()
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Log.e(TAG, "WebSocket failure: ${t.message}", t)
                _connectionState.value = ConnectionState.Error(t.message ?: "Connection failed")
                scheduleReconnect()
            }
        }
    }

    /**
     * Send authentication message after connection
     */
    private fun sendAuth() {
        val authMessage = WsAuthMessage(
            deviceId = deviceId,
            token = authToken  // Match Backend: uses "token" field
        )
        sendJson(authMessage)
    }

    /**
     * Handle incoming WebSocket message
     */
    private fun handleMessage(text: String) {
        try {
            // Parse base message to get type
            val baseAdapter = moshi.adapter(WsMessage::class.java)
            val baseMessage = baseAdapter.fromJson(text) ?: return

            when (baseMessage.type) {
                WsMessageType.AUTH_RESULT -> {  // Backend uses auth_result
                    val adapter = moshi.adapter(WsAuthResponse::class.java)
                    val response = adapter.fromJson(text)
                    handleAuthResponse(response)
                }

                WsMessageType.MESSAGE -> {
                    val adapter = moshi.adapter(WsMessageNotification::class.java)
                    val message = adapter.fromJson(text)
                    message?.let {
                        scope.launch {
                            _incomingMessages.emit(it)
                        }
                    }
                }

                WsMessageType.SESSION_EVENT -> {
                    val adapter = moshi.adapter(WsSessionEvent::class.java)
                    val event = adapter.fromJson(text)
                    event?.let {
                        scope.launch {
                            _sessionEvents.emit(it)
                        }
                    }
                }

                WsMessageType.ERROR -> {
                    val adapter = moshi.adapter(WsErrorMessage::class.java)
                    val error = adapter.fromJson(text)
                    error?.let {
                        scope.launch {
                            _errors.emit(it)
                        }
                    }
                }

                WsMessageType.PONG -> {
                    Log.v(TAG, "Pong received")
                }

                else -> {
                    Log.w(TAG, "Unknown message type: ${baseMessage.type}")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error handling message: ${e.message}", e)
        }
    }

    /**
     * Handle authentication response
     */
    private fun handleAuthResponse(response: WsAuthResponse?) {
        if (response == null) {
            _connectionState.value = ConnectionState.Error("Invalid auth response")
            return
        }

        if (response.success) {
            Log.d(TAG, "Authentication successful")
            _connectionState.value = ConnectionState.Connected

            // Re-subscribe to sessions
            subscribedSessions.forEach { sessionId ->
                subscribeToSession(sessionId)
            }
        } else {
            Log.e(TAG, "Authentication failed: ${response.error}")
            _connectionState.value = ConnectionState.Error(response.error ?: "Auth failed")
            disconnect()
        }
    }

    /**
     * Send JSON message over WebSocket
     */
    private fun <T> sendJson(message: T) {
        try {
            @Suppress("UNCHECKED_CAST")
            val adapter = moshi.adapter(message!!::class.java as Class<T>)
            val json = adapter.toJson(message)
            webSocket?.send(json)
            Log.v(TAG, "Sent: $json")
        } catch (e: Exception) {
            Log.e(TAG, "Error sending message: ${e.message}", e)
        }
    }

    /**
     * Schedule reconnection attempt
     */
    private fun scheduleReconnect() {
        if (reconnectAttempts >= MAX_RECONNECT_ATTEMPTS) {
            Log.e(TAG, "Max reconnect attempts reached")
            _connectionState.value = ConnectionState.Error("Max reconnect attempts reached")
            return
        }

        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            val delay = RECONNECT_DELAY_MS * (reconnectAttempts + 1)
            Log.d(TAG, "Scheduling reconnect in ${delay}ms (attempt ${reconnectAttempts + 1})")

            delay(delay)
            reconnectAttempts++
            connect()
        }
    }

    /**
     * Clean up resources
     */
    fun cleanup() {
        disconnect()
        scope.cancel()
    }
}

/**
 * WebSocket connection state
 */
sealed class ConnectionState {
    data object Disconnected : ConnectionState()
    data object Connecting : ConnectionState()
    data object Connected : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}
