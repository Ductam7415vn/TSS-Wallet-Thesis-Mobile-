package com.threshwallet.app.domain.model.tss

import java.io.Serializable

/**
 * Key share for one party after KeyGen
 */
data class KeyShare(
    val partyId: String,
    val walletId: String,
    val sessionId: String = "",  // KeyGen session ID (needed for signing)
    val threshold: Int,
    val parties: Int,
    val shareData: String,  // Serialized share data from backend
    val publicAddress: String = "",
    val createdAt: Long = System.currentTimeMillis()
) : Serializable
