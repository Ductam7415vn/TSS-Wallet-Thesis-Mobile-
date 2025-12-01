package com.threshwallet.app.tss.models

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Relay Server Models for True MPC Architecture
 *
 * These models match the Backend Relay API specification.
 * Used for communication between Android devices via the relay server.
 */

// ============================================================
// DEVICE REGISTRATION
// ============================================================

/**
 * Request to register device with relay server
 */
@JsonClass(generateAdapter = true)
data class RelayRegisterRequest(
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "publicKey") val publicKey: String,  // X25519 public key, base64
    @Json(name = "pushToken") val pushToken: String? = null  // FCM token
)

/**
 * Response from device registration
 */
@JsonClass(generateAdapter = true)
data class RelayRegisterResponse(
    @Json(name = "success") val success: Boolean,
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "expiresAt") val expiresAt: Long
)

/**
 * Response containing device's public key
 */
@JsonClass(generateAdapter = true)
data class RelayPublicKeyResponse(
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "publicKey") val publicKey: String  // X25519 public key, base64
)

/**
 * Request to acknowledge message receipt
 */
@JsonClass(generateAdapter = true)
data class RelayAckRequest(
    @Json(name = "messageId") val messageId: String,
    @Json(name = "deviceId") val deviceId: String
)

/**
 * Response from message acknowledgement
 */
@JsonClass(generateAdapter = true)
data class RelayAckResponse(
    @Json(name = "success") val success: Boolean
)

// ============================================================
// SESSION MANAGEMENT
// ============================================================

/**
 * Request to create a new MPC session
 */
@JsonClass(generateAdapter = true)
data class RelayCreateSessionRequest(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "parties") val parties: List<String>,  // Device IDs
    @Json(name = "type") val type: String,  // "keygen" or "signing"
    @Json(name = "threshold") val threshold: Int
)

/**
 * Response from session creation
 */
@JsonClass(generateAdapter = true)
data class RelayCreateSessionResponse(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "status") val status: String
)

/**
 * Session status response
 */
@JsonClass(generateAdapter = true)
data class RelaySessionStatusResponse(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "status") val status: String,
    @Json(name = "parties") val parties: List<String>,
    @Json(name = "connectedParties") val connectedParties: List<String>,
    @Json(name = "currentRound") val currentRound: Int
)

// ============================================================
// MESSAGE SENDING/RECEIVING
// ============================================================

/**
 * Request to send encrypted message to peer(s)
 */
@JsonClass(generateAdapter = true)
data class RelaySendMessageRequest(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "from") val from: String,
    @Json(name = "to") val to: List<String>,  // Recipient device IDs
    @Json(name = "payload") val payload: String,  // E2E encrypted, base64
    @Json(name = "round") val round: Int,
    @Json(name = "isBroadcast") val isBroadcast: Boolean = false
)

/**
 * Response from message send
 */
@JsonClass(generateAdapter = true)
data class RelaySendMessageResponse(
    @Json(name = "messageId") val messageId: String,
    @Json(name = "status") val status: String
)

/**
 * A single relay message
 */
@JsonClass(generateAdapter = true)
data class RelayMessage(
    @Json(name = "messageId") val messageId: String,
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "from") val from: String,
    @Json(name = "payload") val payload: String,  // E2E encrypted, base64
    @Json(name = "round") val round: Int,
    @Json(name = "timestamp") val timestamp: Long
)

/**
 * Response containing multiple messages (for polling)
 */
@JsonClass(generateAdapter = true)
data class RelayMessagesResponse(
    @Json(name = "messages") val messages: List<RelayMessage>
)

// ============================================================
// WEBSOCKET MESSAGES
// ============================================================

/**
 * WebSocket message types (matching Backend specification)
 */
object WsMessageType {
    const val AUTH = "auth"
    const val AUTH_RESULT = "auth_result"  // Backend uses auth_result, not auth_response
    const val SUBSCRIBE = "subscribe"
    const val UNSUBSCRIBE = "unsubscribe"
    const val MESSAGE = "message"
    const val ACK = "ack"
    const val SESSION_EVENT = "session_event"
    const val PING = "ping"
    const val PONG = "pong"
    const val ERROR = "error"
}

/**
 * Base WebSocket message
 */
@JsonClass(generateAdapter = true)
data class WsMessage(
    @Json(name = "type") val type: String,
    @Json(name = "payload") val payload: String? = null
)

/**
 * WebSocket authentication message (matches Backend spec)
 */
@JsonClass(generateAdapter = true)
data class WsAuthMessage(
    @Json(name = "type") val type: String = WsMessageType.AUTH,
    @Json(name = "deviceId") val deviceId: String,
    @Json(name = "token") val token: String  // Backend uses "token", not "authToken"
)

/**
 * WebSocket auth response (matches Backend spec)
 */
@JsonClass(generateAdapter = true)
data class WsAuthResponse(
    @Json(name = "type") val type: String = WsMessageType.AUTH_RESULT,  // Backend uses auth_result
    @Json(name = "success") val success: Boolean,
    @Json(name = "error") val error: String? = null
)

/**
 * WebSocket subscribe to session
 */
@JsonClass(generateAdapter = true)
data class WsSubscribeMessage(
    @Json(name = "type") val type: String = WsMessageType.SUBSCRIBE,
    @Json(name = "sessionId") val sessionId: String
)

/**
 * WebSocket new message notification
 */
@JsonClass(generateAdapter = true)
data class WsMessageNotification(
    @Json(name = "type") val type: String = WsMessageType.MESSAGE,
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "from") val from: String,
    @Json(name = "payload") val payload: String,
    @Json(name = "round") val round: Int,
    @Json(name = "timestamp") val timestamp: Long
)

/**
 * WebSocket acknowledge message receipt
 */
@JsonClass(generateAdapter = true)
data class WsAckMessage(
    @Json(name = "type") val type: String = WsMessageType.ACK,
    @Json(name = "messageId") val messageId: String
)

/**
 * WebSocket session event
 */
@JsonClass(generateAdapter = true)
data class WsSessionEvent(
    @Json(name = "type") val type: String = WsMessageType.SESSION_EVENT,
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "event") val event: String,  // "party_joined", "party_left", "completed", "failed"
    @Json(name = "partyId") val partyId: String? = null
)

/**
 * WebSocket error message
 */
@JsonClass(generateAdapter = true)
data class WsErrorMessage(
    @Json(name = "type") val type: String = WsMessageType.ERROR,
    @Json(name = "code") val code: String,
    @Json(name = "message") val message: String
)

// ============================================================
// ERROR CODES
// ============================================================

/**
 * Relay API error codes (matching backend)
 */
object RelayErrorCode {
    const val DEVICE_NOT_FOUND = "DEVICE_NOT_FOUND"
    const val SESSION_NOT_FOUND = "SESSION_NOT_FOUND"
    const val SESSION_EXPIRED = "SESSION_EXPIRED"
    const val INVALID_PAYLOAD = "INVALID_PAYLOAD"
    const val DELIVERY_FAILED = "DELIVERY_FAILED"
    const val RATE_LIMITED = "RATE_LIMITED"
    const val UNAUTHORIZED = "UNAUTHORIZED"
    const val INTERNAL_ERROR = "INTERNAL_ERROR"
}

/**
 * Relay API error response
 */
@JsonClass(generateAdapter = true)
data class RelayErrorResponse(
    @Json(name = "error") val error: String,
    @Json(name = "code") val code: String,
    @Json(name = "details") val details: String? = null
)
