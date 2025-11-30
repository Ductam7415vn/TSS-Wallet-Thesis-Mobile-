package com.threshwallet.app.tss.crypto

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * E2E Encryption Interface for TSS Messages
 *
 * Production will use: X25519 (key exchange) + ChaCha20-Poly1305 (encryption)
 * Current implementation uses: AES-256-GCM (compatible with Android without native libs)
 *
 * This interface allows swapping implementations when Gomobile bindings are ready.
 */
interface E2ECrypto {

    /**
     * Generate a new key pair for E2E encryption
     * @return Pair of (publicKey, privateKey) as ByteArrays
     */
    fun generateKeyPair(): E2EKeyPair

    /**
     * Compute shared secret from our private key and peer's public key
     * @param privateKey Our private key
     * @param peerPublicKey Peer's public key
     * @return Shared secret bytes
     */
    fun computeSharedSecret(privateKey: ByteArray, peerPublicKey: ByteArray): ByteArray

    /**
     * Encrypt plaintext using shared secret
     * @param sharedSecret The shared secret from ECDH
     * @param plaintext Data to encrypt
     * @return Encrypted ciphertext (includes nonce)
     */
    fun encrypt(sharedSecret: ByteArray, plaintext: ByteArray): ByteArray

    /**
     * Decrypt ciphertext using shared secret
     * @param sharedSecret The shared secret from ECDH
     * @param ciphertext Data to decrypt (includes nonce)
     * @return Decrypted plaintext
     */
    fun decrypt(sharedSecret: ByteArray, ciphertext: ByteArray): ByteArray

    /**
     * Encrypt and encode to Base64 string (for JSON transport)
     */
    fun encryptToBase64(sharedSecret: ByteArray, plaintext: ByteArray): String {
        val ciphertext = encrypt(sharedSecret, plaintext)
        return Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    /**
     * Decode from Base64 and decrypt
     */
    fun decryptFromBase64(sharedSecret: ByteArray, base64Ciphertext: String): ByteArray {
        val ciphertext = Base64.decode(base64Ciphertext, Base64.NO_WRAP)
        return decrypt(sharedSecret, ciphertext)
    }
}

/**
 * E2E Key Pair
 *
 * @param publicKey The public key bytes
 * @param privateKey The private key bytes (empty if stored in keystore)
 * @param alias Optional keystore alias (for hardware-backed keys)
 * @param isHardwareBacked Whether the key is hardware-backed
 */
data class E2EKeyPair(
    val publicKey: ByteArray,
    val privateKey: ByteArray,
    val alias: String? = null,
    val isHardwareBacked: Boolean = false
) {
    /**
     * Get public key as Base64 string
     */
    fun publicKeyBase64(): String = Base64.encodeToString(publicKey, Base64.NO_WRAP)

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as E2EKeyPair
        return publicKey.contentEquals(other.publicKey) &&
                privateKey.contentEquals(other.privateKey) &&
                alias == other.alias &&
                isHardwareBacked == other.isHardwareBacked
    }

    override fun hashCode(): Int {
        var result = publicKey.contentHashCode()
        result = 31 * result + privateKey.contentHashCode()
        result = 31 * result + (alias?.hashCode() ?: 0)
        result = 31 * result + isHardwareBacked.hashCode()
        return result
    }
}

/**
 * AES-256-GCM Implementation (MVP - Pure Android)
 *
 * This is a temporary implementation using standard Android crypto.
 * Will be replaced with X25519 + ChaCha20-Poly1305 when Gomobile is integrated.
 *
 * Key exchange is simulated using random keys (not real ECDH).
 * For MVP, both devices need to know each other's "public key" which is actually
 * a shared secret seed.
 */
class AesGcmE2ECrypto : E2ECrypto {

    companion object {
        private const val KEY_SIZE = 32  // 256 bits
        private const val NONCE_SIZE = 12  // 96 bits for GCM
        private const val TAG_SIZE = 128  // bits

        private val secureRandom = SecureRandom()
    }

    /**
     * Generate a "key pair" (in reality, just random bytes for MVP)
     * In production, this will be X25519 key generation
     */
    override fun generateKeyPair(): E2EKeyPair {
        val privateKey = ByteArray(KEY_SIZE)
        secureRandom.nextBytes(privateKey)

        // For MVP simulation, public key = hash of private key
        // In production: public key = X25519_basepoint * private_key
        val publicKey = sha256(privateKey)

        return E2EKeyPair(publicKey, privateKey)
    }

    /**
     * Compute shared secret (MVP: XOR of keys, Production: X25519 ECDH)
     *
     * WARNING: This is NOT cryptographically secure ECDH!
     * It's a placeholder that works for testing the message flow.
     * Production MUST use real X25519 via Gomobile.
     */
    override fun computeSharedSecret(privateKey: ByteArray, peerPublicKey: ByteArray): ByteArray {
        // MVP: Simple key derivation (NOT SECURE - for testing only)
        // Production: X25519(privateKey, peerPublicKey)
        val combined = privateKey + peerPublicKey
        return sha256(combined)
    }

    /**
     * Encrypt using AES-256-GCM
     *
     * Format: [nonce (12 bytes)][ciphertext + tag]
     */
    override fun encrypt(sharedSecret: ByteArray, plaintext: ByteArray): ByteArray {
        require(sharedSecret.size == KEY_SIZE) {
            "Shared secret must be $KEY_SIZE bytes"
        }

        // Generate random nonce
        val nonce = ByteArray(NONCE_SIZE)
        secureRandom.nextBytes(nonce)

        // Create cipher
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(sharedSecret, "AES")
        val gcmSpec = GCMParameterSpec(TAG_SIZE, nonce)

        cipher.init(Cipher.ENCRYPT_MODE, keySpec, gcmSpec)
        val ciphertext = cipher.doFinal(plaintext)

        // Prepend nonce to ciphertext
        return nonce + ciphertext
    }

    /**
     * Decrypt using AES-256-GCM
     *
     * Input format: [nonce (12 bytes)][ciphertext + tag]
     */
    override fun decrypt(sharedSecret: ByteArray, ciphertext: ByteArray): ByteArray {
        require(sharedSecret.size == KEY_SIZE) {
            "Shared secret must be $KEY_SIZE bytes"
        }
        require(ciphertext.size > NONCE_SIZE) {
            "Ciphertext too short"
        }

        // Extract nonce and actual ciphertext
        val nonce = ciphertext.sliceArray(0 until NONCE_SIZE)
        val encryptedData = ciphertext.sliceArray(NONCE_SIZE until ciphertext.size)

        // Create cipher
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val keySpec = SecretKeySpec(sharedSecret, "AES")
        val gcmSpec = GCMParameterSpec(TAG_SIZE, nonce)

        cipher.init(Cipher.DECRYPT_MODE, keySpec, gcmSpec)
        return cipher.doFinal(encryptedData)
    }

    /**
     * SHA-256 hash
     */
    private fun sha256(data: ByteArray): ByteArray {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        return digest.digest(data)
    }
}

/**
 * Factory to get E2ECrypto implementation
 *
 * When Gomobile is integrated, this will return the native implementation
 */
object E2ECryptoFactory {

    private var implementation: E2ECrypto? = null

    /**
     * Get the current E2ECrypto implementation
     */
    fun getInstance(): E2ECrypto {
        return implementation ?: AesGcmE2ECrypto().also {
            implementation = it
        }
    }

    /**
     * Set a custom implementation (for testing or Gomobile integration)
     */
    fun setImplementation(impl: E2ECrypto) {
        implementation = impl
    }

    /**
     * Reset to default implementation
     */
    fun reset() {
        implementation = null
    }
}
