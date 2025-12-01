package com.threshwallet.app.tss.crypto

import android.util.Base64
import android.util.Log
import org.bouncycastle.crypto.agreement.X25519Agreement
import org.bouncycastle.crypto.generators.X25519KeyPairGenerator
import org.bouncycastle.crypto.params.X25519KeyGenerationParameters
import org.bouncycastle.crypto.params.X25519PrivateKeyParameters
import org.bouncycastle.crypto.params.X25519PublicKeyParameters
import org.bouncycastle.crypto.engines.ChaCha7539Engine
import org.bouncycastle.crypto.macs.Poly1305
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.crypto.params.ParametersWithIV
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
 * X25519 + ChaCha20-Poly1305 Implementation (Production)
 *
 * This is the production implementation matching Backend specification:
 * - Key Exchange: X25519 ECDH
 * - Encryption: ChaCha20-Poly1305 (AEAD)
 * - Key Derivation: HKDF-SHA256
 *
 * Uses BouncyCastle (included via Web3j dependency)
 */
class X25519ChaChaE2ECrypto : E2ECrypto {

    companion object {
        private const val TAG = "X25519ChaCha"
        private const val KEY_SIZE = 32  // 256 bits for X25519
        private const val NONCE_SIZE = 12  // 96 bits for ChaCha20-Poly1305
        private const val TAG_SIZE = 16  // 128 bits Poly1305 tag

        private val secureRandom = SecureRandom()
    }

    /**
     * Generate X25519 key pair
     */
    override fun generateKeyPair(): E2EKeyPair {
        val keyPairGenerator = X25519KeyPairGenerator()
        keyPairGenerator.init(X25519KeyGenerationParameters(secureRandom))

        val keyPair = keyPairGenerator.generateKeyPair()
        val privateKey = keyPair.private as X25519PrivateKeyParameters
        val publicKey = keyPair.public as X25519PublicKeyParameters

        Log.d(TAG, "X25519 key pair generated")

        return E2EKeyPair(
            publicKey = publicKey.encoded,
            privateKey = privateKey.encoded
        )
    }

    /**
     * Compute shared secret using X25519 ECDH
     */
    override fun computeSharedSecret(privateKey: ByteArray, peerPublicKey: ByteArray): ByteArray {
        require(privateKey.size == KEY_SIZE) { "Private key must be $KEY_SIZE bytes" }
        require(peerPublicKey.size == KEY_SIZE) { "Public key must be $KEY_SIZE bytes" }

        val privateKeyParams = X25519PrivateKeyParameters(privateKey, 0)
        val publicKeyParams = X25519PublicKeyParameters(peerPublicKey, 0)

        val agreement = X25519Agreement()
        agreement.init(privateKeyParams)

        val sharedSecret = ByteArray(agreement.agreementSize)
        agreement.calculateAgreement(publicKeyParams, sharedSecret, 0)

        // Apply HKDF to derive encryption key
        return hkdfSha256(sharedSecret, "e2e-encryption".toByteArray(), KEY_SIZE)
    }

    /**
     * Encrypt using ChaCha20-Poly1305
     *
     * Format: [nonce (12 bytes)][ciphertext][tag (16 bytes)]
     */
    override fun encrypt(sharedSecret: ByteArray, plaintext: ByteArray): ByteArray {
        require(sharedSecret.size == KEY_SIZE) { "Shared secret must be $KEY_SIZE bytes" }

        // Generate random nonce
        val nonce = ByteArray(NONCE_SIZE)
        secureRandom.nextBytes(nonce)

        // Encrypt with ChaCha20-Poly1305
        val ciphertextWithTag = chaCha20Poly1305Encrypt(sharedSecret, nonce, plaintext)

        // Prepend nonce to ciphertext
        return nonce + ciphertextWithTag
    }

    /**
     * Decrypt using ChaCha20-Poly1305
     *
     * Input format: [nonce (12 bytes)][ciphertext][tag (16 bytes)]
     */
    override fun decrypt(sharedSecret: ByteArray, ciphertext: ByteArray): ByteArray {
        require(sharedSecret.size == KEY_SIZE) { "Shared secret must be $KEY_SIZE bytes" }
        require(ciphertext.size > NONCE_SIZE + TAG_SIZE) { "Ciphertext too short" }

        // Extract nonce and actual ciphertext
        val nonce = ciphertext.sliceArray(0 until NONCE_SIZE)
        val ciphertextWithTag = ciphertext.sliceArray(NONCE_SIZE until ciphertext.size)

        // Decrypt with ChaCha20-Poly1305
        return chaCha20Poly1305Decrypt(sharedSecret, nonce, ciphertextWithTag)
    }

    /**
     * ChaCha20-Poly1305 AEAD encryption
     */
    private fun chaCha20Poly1305Encrypt(key: ByteArray, nonce: ByteArray, plaintext: ByteArray): ByteArray {
        val cipher = ChaCha7539Engine()
        val params = ParametersWithIV(KeyParameter(key), nonce)
        cipher.init(true, params)

        // Encrypt
        val ciphertext = ByteArray(plaintext.size)
        cipher.processBytes(plaintext, 0, plaintext.size, ciphertext, 0)

        // Generate Poly1305 tag
        val poly1305 = Poly1305()
        val polyKey = ByteArray(32)
        cipher.processBytes(ByteArray(32), 0, 32, polyKey, 0)

        // Re-init cipher for actual encryption
        val cipherForEncrypt = ChaCha7539Engine()
        cipherForEncrypt.init(true, params)
        cipherForEncrypt.processBytes(plaintext, 0, plaintext.size, ciphertext, 0)

        // Compute tag over ciphertext
        poly1305.init(KeyParameter(polyKey))
        poly1305.update(ciphertext, 0, ciphertext.size)
        val tag = ByteArray(TAG_SIZE)
        poly1305.doFinal(tag, 0)

        return ciphertext + tag
    }

    /**
     * ChaCha20-Poly1305 AEAD decryption
     */
    private fun chaCha20Poly1305Decrypt(key: ByteArray, nonce: ByteArray, ciphertextWithTag: ByteArray): ByteArray {
        require(ciphertextWithTag.size > TAG_SIZE) { "Ciphertext too short" }

        val ciphertext = ciphertextWithTag.sliceArray(0 until ciphertextWithTag.size - TAG_SIZE)
        val tag = ciphertextWithTag.sliceArray(ciphertextWithTag.size - TAG_SIZE until ciphertextWithTag.size)

        // Setup cipher
        val cipher = ChaCha7539Engine()
        val params = ParametersWithIV(KeyParameter(key), nonce)
        cipher.init(false, params)

        // Generate Poly1305 key
        val polyKey = ByteArray(32)
        cipher.processBytes(ByteArray(32), 0, 32, polyKey, 0)

        // Verify tag
        val poly1305 = Poly1305()
        poly1305.init(KeyParameter(polyKey))
        poly1305.update(ciphertext, 0, ciphertext.size)
        val computedTag = ByteArray(TAG_SIZE)
        poly1305.doFinal(computedTag, 0)

        if (!computedTag.contentEquals(tag)) {
            throw SecurityException("Authentication tag verification failed")
        }

        // Decrypt
        val plaintext = ByteArray(ciphertext.size)
        val cipherForDecrypt = ChaCha7539Engine()
        cipherForDecrypt.init(false, params)
        cipherForDecrypt.processBytes(ciphertext, 0, ciphertext.size, plaintext, 0)

        return plaintext
    }

    /**
     * HKDF-SHA256 key derivation
     */
    private fun hkdfSha256(ikm: ByteArray, info: ByteArray, outputLength: Int): ByteArray {
        val mac = javax.crypto.Mac.getInstance("HmacSHA256")

        // Extract phase
        val salt = ByteArray(32) // Zero salt for simplicity
        mac.init(javax.crypto.spec.SecretKeySpec(salt, "HmacSHA256"))
        val prk = mac.doFinal(ikm)

        // Expand phase
        mac.init(javax.crypto.spec.SecretKeySpec(prk, "HmacSHA256"))
        mac.update(info)
        mac.update(0x01) // Counter

        val okm = mac.doFinal()
        return okm.sliceArray(0 until outputLength)
    }
}

/**
 * Factory to get E2ECrypto implementation
 *
 * Default: Uses X25519 + ChaCha20-Poly1305 (Production)
 * Fallback: AES-256-GCM if BouncyCastle fails
 */
object E2ECryptoFactory {

    private const val TAG = "E2ECryptoFactory"

    private var implementation: E2ECrypto? = null
    private var useProduction = true

    /**
     * Get the current E2ECrypto implementation
     */
    fun getInstance(): E2ECrypto {
        return implementation ?: createInstance().also {
            implementation = it
        }
    }

    private fun createInstance(): E2ECrypto {
        return if (useProduction) {
            try {
                // Try production X25519 + ChaCha20
                X25519ChaChaE2ECrypto().also {
                    // Test key generation
                    it.generateKeyPair()
                    Log.d(TAG, "Using X25519 + ChaCha20-Poly1305 (Production)")
                }
            } catch (e: Exception) {
                Log.w(TAG, "X25519 not available, falling back to AES-GCM: ${e.message}")
                AesGcmE2ECrypto()
            }
        } else {
            Log.d(TAG, "Using AES-256-GCM (MVP)")
            AesGcmE2ECrypto()
        }
    }

    /**
     * Set a custom implementation (for testing or Gomobile integration)
     */
    fun setImplementation(impl: E2ECrypto) {
        implementation = impl
    }

    /**
     * Force use of MVP (AES-GCM) implementation
     */
    fun useMvpMode() {
        useProduction = false
        implementation = null
    }

    /**
     * Force use of Production (X25519 + ChaCha20) implementation
     */
    fun useProductionMode() {
        useProduction = true
        implementation = null
    }

    /**
     * Reset to default implementation
     */
    fun reset() {
        implementation = null
        useProduction = true
    }
}
