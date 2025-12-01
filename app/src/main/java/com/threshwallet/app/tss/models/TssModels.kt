package com.threshwallet.app.tss.models

/**
 * TSS Engine Models for True MPC Architecture
 *
 * These models support both:
 * - Current MVP (server-side computation)
 * - Future Production (client-side MPC via Gomobile)
 */

// ============================================================
// SESSION MODELS
// ============================================================

/**
 * Configuration for KeyGen session
 */
data class KeyGenConfig(
    val sessionId: String,
    val partyId: String,
    val partyIds: List<String>,
    val threshold: Int,
    val totalParties: Int = partyIds.size
) {
    init {
        require(threshold in 1..totalParties) {
            "Threshold must be between 1 and $totalParties"
        }
        require(partyId in partyIds) {
            "PartyId must be in partyIds list"
        }
    }

    /**
     * Convert to comma-separated string (for Gomobile compatibility)
     */
    fun partyIdsString(): String = partyIds.joinToString(",")
}

/**
 * Configuration for Signing session
 */
data class SigningConfig(
    val sessionId: String,
    val partyId: String,
    val partyIds: List<String>,
    val threshold: Int,
    val shareData: ByteArray,
    val messageHash: ByteArray
) {
    init {
        require(messageHash.size == 32) {
            "Message hash must be 32 bytes"
        }
    }

    fun partyIdsString(): String = partyIds.joinToString(",")

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as SigningConfig
        return sessionId == other.sessionId &&
                partyId == other.partyId &&
                partyIds == other.partyIds &&
                threshold == other.threshold &&
                shareData.contentEquals(other.shareData) &&
                messageHash.contentEquals(other.messageHash)
    }

    override fun hashCode(): Int {
        var result = sessionId.hashCode()
        result = 31 * result + partyId.hashCode()
        result = 31 * result + partyIds.hashCode()
        result = 31 * result + threshold.hashCode()
        result = 31 * result + shareData.contentHashCode()
        result = 31 * result + messageHash.contentHashCode()
        return result
    }
}

// ============================================================
// RESULT MODELS
// ============================================================

/**
 * Result of KeyGen protocol
 */
data class KeyGenResult(
    val shareData: ByteArray,
    val publicKey: ByteArray,
    val ethAddress: String
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as KeyGenResult
        return shareData.contentEquals(other.shareData) &&
                publicKey.contentEquals(other.publicKey) &&
                ethAddress == other.ethAddress
    }

    override fun hashCode(): Int {
        var result = shareData.contentHashCode()
        result = 31 * result + publicKey.contentHashCode()
        result = 31 * result + ethAddress.hashCode()
        return result
    }
}

/**
 * Result of Signing protocol
 */
data class SignatureResult(
    val r: ByteArray,
    val s: ByteArray,
    val v: Int,
    val fullSignature: ByteArray = r + s + byteArrayOf(v.toByte())
) {
    /**
     * Convert to hex string (with 0x prefix)
     */
    fun toHex(): String = "0x" + fullSignature.joinToString("") {
        "%02x".format(it)
    }

    /**
     * Convert to Ethereum format (65 bytes: r[32] + s[32] + v[1])
     */
    fun toEthereumFormat(): String = toHex()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as SignatureResult
        return r.contentEquals(other.r) &&
                s.contentEquals(other.s) &&
                v == other.v
    }

    override fun hashCode(): Int {
        var result = r.contentHashCode()
        result = 31 * result + s.contentHashCode()
        result = 31 * result + v
        return result
    }
}

// ============================================================
// MESSAGE MODELS (for MPC protocol communication)
// ============================================================

/**
 * Outgoing message from TSS protocol round
 */
data class TssMessage(
    val sessionId: String,
    val round: Int,
    val from: String,
    val to: List<String>,
    val payload: ByteArray,
    val isBroadcast: Boolean,
    val timestamp: Long = System.currentTimeMillis()
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as TssMessage
        return sessionId == other.sessionId &&
                round == other.round &&
                from == other.from &&
                to == other.to &&
                payload.contentEquals(other.payload) &&
                isBroadcast == other.isBroadcast
    }

    override fun hashCode(): Int {
        var result = sessionId.hashCode()
        result = 31 * result + round
        result = 31 * result + from.hashCode()
        result = 31 * result + to.hashCode()
        result = 31 * result + payload.contentHashCode()
        result = 31 * result + isBroadcast.hashCode()
        return result
    }
}

// ============================================================
// SESSION STATE
// ============================================================

/**
 * State of a TSS session
 */
enum class TssSessionState {
    IDLE,
    WAITING_FOR_PARTIES,
    IN_PROGRESS,
    COMPLETED,
    FAILED
}

/**
 * Type of TSS session
 */
enum class TssSessionType {
    KEYGEN,
    SIGNING
}

/**
 * TSS Session information
 */
data class TssSession(
    val sessionId: String,
    val type: TssSessionType,
    val partyId: String,
    val partyIds: List<String>,
    val threshold: Int,
    val state: TssSessionState,
    val currentRound: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

// ============================================================
// EXCEPTIONS
// ============================================================

/**
 * Base exception for TSS operations
 */
open class TssException(
    message: String,
    cause: Throwable? = null
) : Exception(message, cause)

/**
 * Exception when TSS protocol fails
 */
class TssProtocolException(
    message: String,
    val round: Int? = null,
    cause: Throwable? = null
) : TssException(message, cause)

/**
 * Exception when message delivery fails
 */
class TssMessageException(
    message: String,
    val messageId: String? = null,
    cause: Throwable? = null
) : TssException(message, cause)

/**
 * Exception when session times out
 */
class TssTimeoutException(
    message: String,
    val sessionId: String? = null
) : TssException(message)
