package com.threshwallet.app.data.remote.dto.tss

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// ============================================================================
// REQUEST DTOs
// ============================================================================

/**
 * Request to start a signing session
 * POST /signing/start
 */
@JsonClass(generateAdapter = true)
data class StartSigningRequest(
    @Json(name = "keygenSessionId") val keygenSessionId: String,
    @Json(name = "message") val message: String,           // Hash to sign (hex)
    @Json(name = "signerIds") val signerIds: List<String>  // 2 of 3 signers
)

// ============================================================================
// RESPONSE DTOs
// ============================================================================

/**
 * Response from starting a signing session
 */
@JsonClass(generateAdapter = true)
data class StartSigningResponse(
    @Json(name = "signingId") val signingId: String,
    @Json(name = "keygenSessionId") val keygenSessionId: String,
    @Json(name = "message") val message: String,
    @Json(name = "signerIds") val signerIds: List<String>,
    @Json(name = "status") val status: String
)

/**
 * Response for signing session status
 * GET /signing/{signingId}/status
 */
@JsonClass(generateAdapter = true)
data class SigningStatusResponse(
    @Json(name = "signingId") val signingId: String,
    @Json(name = "status") val status: String,
    @Json(name = "completedSigners") val completedSigners: Int? = null,
    @Json(name = "totalSigners") val totalSigners: Int? = null,
    @Json(name = "error") val error: String? = null
)

/**
 * Response containing the final signature
 * GET /signing/{signingId}/signature
 *
 * Compatible with Backend v4.0.0-Production
 */
@JsonClass(generateAdapter = true)
data class SignatureResponse(
    @Json(name = "signingId") val signingId: String,
    @Json(name = "r") val r: String,           // Hex string (32 bytes = 64 hex chars)
    @Json(name = "s") val s: String,           // Hex string (32 bytes = 64 hex chars)
    @Json(name = "v") val v: Int,              // Recovery ID (27 or 28)
    @Json(name = "signature") val signature: String? = null,  // Backend v4.0: combined r+s+v (130 hex chars)
    @Json(name = "messageHash") val messageHash: String? = null,  // Optional: original message hash
    @Json(name = "status") val status: String,
    @Json(name = "error") val error: String? = null
) {
    /**
     * Check if signature is valid (has all components)
     */
    fun isValid(): Boolean = r.isNotEmpty() && s.isNotEmpty() && v in listOf(27, 28)

    /**
     * Get full signature as hex string (r + s + v_hex)
     * Uses backend's combined signature if available, otherwise constructs from components
     */
    fun toHex(): String {
        // If backend provides combined signature, use it (strip 0x prefix if present)
        signature?.let { sig ->
            val cleanSig = sig.removePrefix("0x").removePrefix("0X")
            if (cleanSig.length == 130) return cleanSig
        }
        // Otherwise construct from components
        val vHex = String.format("%02x", v)
        return r + s + vHex
    }

    /**
     * Get signature in Ethereum format with 0x prefix
     */
    fun toEthereumFormat(): String = "0x${toHex()}"
}

// ============================================================================
// MESSAGE DTOs (for multi-round signing if needed)
// ============================================================================

/**
 * Signing message for protocol communication
 */
@JsonClass(generateAdapter = true)
data class SigningMessageDto(
    @Json(name = "round") val round: Int,
    @Json(name = "from") val from: String,
    @Json(name = "to") val to: List<String>,
    @Json(name = "isBroadcast") val isBroadcast: Boolean,
    @Json(name = "payload") val payload: String,  // Base64 encoded
    @Json(name = "signingId") val signingId: String,
    @Json(name = "timestamp") val timestamp: Long = System.currentTimeMillis()
)

/**
 * Response containing signing messages
 */
@JsonClass(generateAdapter = true)
data class SigningMessagesResponse(
    @Json(name = "signingId") val signingId: String,
    @Json(name = "partyId") val partyId: String,
    @Json(name = "messages") val messages: List<SigningMessageDto>,
    @Json(name = "roundNum") val roundNum: Int,
    @Json(name = "status") val status: String
)

/**
 * Request to send a signing message
 */
@JsonClass(generateAdapter = true)
data class SendSigningMessageRequest(
    @Json(name = "partyId") val partyId: String,
    @Json(name = "message") val message: SigningMessageDto
)

// ============================================================================
// VERIFICATION DTOs
// ============================================================================

/**
 * Request to verify a signature
 * POST /signing/verify
 */
@JsonClass(generateAdapter = true)
data class VerifySignatureRequest(
    @Json(name = "keygenSessionId") val keygenSessionId: String,
    @Json(name = "message") val message: String,           // 32-byte hash (hex)
    @Json(name = "signature") val signature: String        // Full signature (hex)
)

/**
 * Response from signature verification
 */
@JsonClass(generateAdapter = true)
data class VerifySignatureResponse(
    @Json(name = "valid") val valid: Boolean,
    @Json(name = "message") val message: String? = null
)
