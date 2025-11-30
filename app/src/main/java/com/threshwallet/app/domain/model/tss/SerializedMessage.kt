package com.threshwallet.app.domain.model.tss

/**
 * JSON-serializable message format for TSS protocol
 * Matches Go's SerializedMessage struct
 *
 * This represents a single message in the TSS protocol,
 * containing metadata about the round, sender, recipients,
 * and the actual binary payload encoded as base64.
 */
data class SerializedMessage(
    /** Current protocol round number */
    val round: Int,

    /** Party ID of the sender */
    val from: String,

    /** List of recipient party IDs */
    val to: List<String>,

    /** Whether this is a broadcast message to all parties */
    val isBroadcast: Boolean,

    /** Base64-encoded binary payload */
    val payload: String,

    /** Session ID this message belongs to */
    val sessionId: String,

    /** Unix timestamp in milliseconds */
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Wrapper for a single message with context
 */
data class MessageEnvelope(
    val sessionId: String,
    val partyId: String,
    val message: SerializedMessage
)

/**
 * Response containing list of messages for a party
 * Used when polling for pending messages
 */
data class MessageEnvelopeList(
    val sessionId: String,
    val partyId: String,
    val messages: List<SerializedMessage>,
    val roundNum: Int,
    val status: String  // "pending", "waiting", "processing", "completed"
)
