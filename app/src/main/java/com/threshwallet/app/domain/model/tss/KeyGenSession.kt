package com.threshwallet.app.domain.model.tss

/**
 * KeyGen session information
 */
data class KeyGenSession(
    val sessionId: String,
    val threshold: Int,
    val parties: Int,
    val partyIds: List<String>,
    val status: String,
    val completedParties: Int = 0
)
