package com.threshwallet.app.util

import android.util.Base64
import android.util.Log
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.threshwallet.app.domain.model.tss.SerializedMessage
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles serialization/deserialization of TSS messages
 *
 * This utility provides:
 * - JSON serialization for SerializedMessage
 * - Base64 encoding/decoding for binary payloads
 * - Helper methods for message creation and inspection
 */
@Singleton
class MessageSerializer @Inject constructor() {

    companion object {
        private const val TAG = "MessageSerializer"
    }

    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    /**
     * Convert SerializedMessage to JSON string (for sending to backend)
     *
     * @param message The message to serialize
     * @return JSON string representation, or empty string on failure
     */
    fun messageToJson(message: SerializedMessage): String {
        return try {
            gson.toJson(message)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to serialize message: ${e.message}")
            ""
        }
    }

    /**
     * Convert JSON string to SerializedMessage (receiving from backend)
     *
     * @param json The JSON string to parse
     * @return SerializedMessage or null on failure
     */
    fun jsonToMessage(json: String): SerializedMessage? {
        return try {
            gson.fromJson(json, SerializedMessage::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to deserialize message: ${e.message}")
            null
        }
    }

    /**
     * Encode byte array to base64 string
     *
     * @param data Raw binary data
     * @return Base64 encoded string
     */
    fun encodeToBase64(data: ByteArray): String {
        return Base64.encodeToString(data, Base64.NO_WRAP)
    }

    /**
     * Decode base64 string to byte array
     *
     * @param encoded Base64 encoded string
     * @return Decoded byte array or null on failure
     */
    fun decodeFromBase64(encoded: String): ByteArray? {
        return try {
            Base64.decode(encoded, Base64.NO_WRAP)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode base64: ${e.message}")
            null
        }
    }

    /**
     * Create SerializedMessage from raw data
     *
     * @param round Current protocol round
     * @param from Sender party ID
     * @param to List of recipient party IDs
     * @param payload Raw binary payload
     * @param sessionId Session identifier
     * @param isBroadcast Whether message is broadcast to all parties
     * @return New SerializedMessage instance
     */
    fun createMessage(
        round: Int,
        from: String,
        to: List<String>,
        payload: ByteArray,
        sessionId: String,
        isBroadcast: Boolean = true
    ): SerializedMessage {
        return SerializedMessage(
            round = round,
            from = from,
            to = to,
            isBroadcast = isBroadcast,
            payload = encodeToBase64(payload),
            sessionId = sessionId,
            timestamp = System.currentTimeMillis()
        )
    }

    /**
     * Extract binary payload from SerializedMessage
     *
     * @param message The message containing the payload
     * @return Decoded payload bytes or null on failure
     */
    fun getPayload(message: SerializedMessage): ByteArray? {
        return decodeFromBase64(message.payload)
    }

    /**
     * Check if a message is valid
     *
     * @param message The message to validate
     * @return true if message has required fields
     */
    fun isValidMessage(message: SerializedMessage): Boolean {
        return message.from.isNotBlank() &&
                message.payload.isNotBlank() &&
                message.sessionId.isNotBlank() &&
                message.round >= 0
    }

    /**
     * Pretty print message for debugging
     *
     * @param message The message to format
     * @return Human-readable string representation
     */
    fun prettyPrint(message: SerializedMessage): String {
        val payloadPreview = if (message.payload.length > 20) {
            "${message.payload.take(20)}..."
        } else {
            message.payload
        }

        return """
            |SerializedMessage {
            |  round: ${message.round}
            |  from: ${message.from}
            |  to: ${message.to.joinToString(", ")}
            |  isBroadcast: ${message.isBroadcast}
            |  payload: $payloadPreview (${message.payload.length} chars)
            |  sessionId: ${message.sessionId}
            |  timestamp: ${message.timestamp}
            |}
        """.trimMargin()
    }

    /**
     * Log message details for debugging
     *
     * @param tag Log tag
     * @param message The message to log
     */
    fun logMessage(tag: String, message: SerializedMessage) {
        Log.d(tag, prettyPrint(message))
    }
}
