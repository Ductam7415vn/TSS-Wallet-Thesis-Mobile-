package com.threshwallet.app.domain.model.tss

/**
 * Domain model for a signing session
 */
data class SigningSession(
    val signingId: String,
    val keygenSessionId: String,
    val message: String,           // Hash to sign (hex string)
    val signerIds: List<String>,   // Participating signers (2 of 3)
    val status: SigningStatus,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Possible states for a signing session
 */
enum class SigningStatus {
    CREATED,      // Session created, waiting to start
    IN_PROGRESS,  // Signing in progress
    COMPLETED,    // Signing completed successfully
    FAILED,       // Signing failed
    TIMEOUT       // Session timed out
}
