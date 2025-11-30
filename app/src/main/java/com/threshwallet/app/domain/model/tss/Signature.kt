package com.threshwallet.app.domain.model.tss

/**
 * Domain model for an ECDSA signature
 * Compatible with Ethereum's signature format (r, s, v)
 */
data class Signature(
    val signingId: String,
    val r: String,          // Hex string (32 bytes)
    val s: String,          // Hex string (32 bytes)
    val v: Int,             // Recovery ID (27 or 28 for Ethereum)
    val messageHash: String // The hash that was signed
) {
    /**
     * Get the full signature as a hex string (r + s + v)
     * Used for Ethereum transaction signing
     */
    fun toHex(): String {
        val vHex = String.format("%02x", v)
        return r + s + vHex
    }

    /**
     * Get the signature in the format used by Ethereum (65 bytes)
     * r (32 bytes) + s (32 bytes) + v (1 byte)
     */
    fun toEthereumFormat(): String {
        return "0x${toHex()}"
    }

    companion object {
        const val ETHEREUM_V_OFFSET = 27  // Ethereum uses 27/28 instead of 0/1
    }
}
