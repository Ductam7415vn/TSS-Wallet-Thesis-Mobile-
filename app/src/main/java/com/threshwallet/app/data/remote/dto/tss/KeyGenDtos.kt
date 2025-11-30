package com.threshwallet.app.data.remote.dto.tss

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Request to start KeyGen session
 */
@JsonClass(generateAdapter = true)
data class StartKeyGenRequest(
    @Json(name = "threshold") val threshold: Int,
    @Json(name = "parties") val parties: Int,
    @Json(name = "partyIds") val partyIds: List<String>
)

/**
 * Response from starting KeyGen session
 */
@JsonClass(generateAdapter = true)
data class StartKeyGenResponse(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "threshold") val threshold: Int,
    @Json(name = "parties") val parties: Int,
    @Json(name = "partyIds") val partyIds: List<String>,
    @Json(name = "status") val status: String
)

/**
 * Session status response
 */
@JsonClass(generateAdapter = true)
data class StatusResponse(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "status") val status: String,
    @Json(name = "threshold") val threshold: Int,
    @Json(name = "parties") val parties: Int,
    @Json(name = "partyIds") val partyIds: List<String>,
    @Json(name = "completedParties") val completedParties: Int
)

// ============================================================================
// SERIALIZED MESSAGE DTOs - Matches Go's SerializedMessage struct
// ============================================================================

/**
 * JSON-serializable message format for TSS protocol
 * Matches Go backend's SerializedMessage
 */
@JsonClass(generateAdapter = true)
data class SerializedMessageDto(
    @Json(name = "round") val round: Int,
    @Json(name = "from") val from: String,
    @Json(name = "to") val to: List<String>,
    @Json(name = "isBroadcast") val isBroadcast: Boolean,
    @Json(name = "payload") val payload: String,  // base64 encoded binary
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "timestamp") val timestamp: Long = System.currentTimeMillis()
)

/**
 * Response containing list of serialized messages for a party
 * Used when polling for pending messages
 */
@JsonClass(generateAdapter = true)
data class MessagesResponseV2(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "partyId") val partyId: String,
    @Json(name = "messages") val messages: List<SerializedMessageDto>,
    @Json(name = "roundNum") val roundNum: Int,
    @Json(name = "status") val status: String  // "pending", "waiting", "processing", "completed"
)

/**
 * Request to send a serialized message
 */
@JsonClass(generateAdapter = true)
data class SendMessageRequest(
    @Json(name = "partyId") val partyId: String,
    @Json(name = "message") val message: SerializedMessageDto
)

/**
 * Response after receiving a message
 */
@JsonClass(generateAdapter = true)
data class ReceiveMessageResponse(
    @Json(name = "status") val status: String,
    @Json(name = "partyId") val partyId: String
)

// ============================================================================
// LEGACY DTOs - Kept for backward compatibility
// ============================================================================

/**
 * Messages for a party (Legacy - simple base64 strings)
 * @deprecated Use MessagesResponseV2 for structured messages
 */
@JsonClass(generateAdapter = true)
data class MessagesResponse(
    @Json(name = "messages") val messages: List<String>,  // base64 encoded
    @Json(name = "status") val status: String,
    @Json(name = "roundNum") val roundNum: Int
)

/**
 * Request to send message from party (Legacy - simple base64 string)
 * @deprecated Use SendMessageRequest for structured messages
 */
@JsonClass(generateAdapter = true)
data class MessageRequest(
    @Json(name = "partyId") val partyId: String,
    @Json(name = "message") val message: String  // base64 encoded
)

/**
 * Generic message response
 */
@JsonClass(generateAdapter = true)
data class MessageResponse(
    @Json(name = "status") val status: String
)

/**
 * Share response after KeyGen completes
 * Matches backend response format
 */
@JsonClass(generateAdapter = true)
data class ShareResponse(
    @Json(name = "partyId") val partyId: String,
    @Json(name = "partyIndex") val partyIndex: Int? = null,
    @Json(name = "publicKey") val publicKey: String? = null,
    @Json(name = "ethAddress") val ethAddress: String? = null,
    @Json(name = "shareData") val shareData: String? = null,  // Backend uses "shareData"
    @Json(name = "share") val share: String? = null,          // Fallback for "share"
    @Json(name = "status") val status: String,
    @Json(name = "error") val error: String? = null
) {
    /**
     * Get the actual share data (backend may use different field names)
     */
    fun getShareDataOrNull(): String? = shareData ?: share
}

/**
 * Health check response
 */
@JsonClass(generateAdapter = true)
data class HealthResponse(
    @Json(name = "status") val status: String
)
