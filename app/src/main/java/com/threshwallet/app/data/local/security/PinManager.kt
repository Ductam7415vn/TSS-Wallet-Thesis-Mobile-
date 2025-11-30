package com.threshwallet.app.data.local.security

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import android.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages secure PIN storage and validation using PBKDF2 hashing
 */
@Singleton
class PinManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "PinManager"
        private const val PREFS_NAME = "thresh_wallet_pin_prefs"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        private const val KEY_LOCKOUT_TIMESTAMP = "lockout_timestamp"

        // PBKDF2 parameters
        private const val PBKDF2_ITERATIONS = 10000
        private const val PBKDF2_KEY_LENGTH = 256
        private const val SALT_LENGTH = 32

        // Lockout duration in milliseconds (5 minutes)
        private const val LOCKOUT_DURATION_MS = 5 * 60 * 1000L
    }

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyGenParameterSpec(
                KeyGenParameterSpec.Builder(
                    MasterKey.DEFAULT_MASTER_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            .build()
    }

    private val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Check if PIN has been set up
     */
    fun isPinSet(): Boolean {
        return encryptedPrefs.contains(KEY_PIN_HASH) && encryptedPrefs.contains(KEY_PIN_SALT)
    }

    /**
     * Save a new PIN (hashed with PBKDF2)
     */
    fun savePin(pin: String): Result<Unit> {
        return try {
            // Generate random salt
            val salt = ByteArray(SALT_LENGTH)
            SecureRandom().nextBytes(salt)

            // Hash PIN with PBKDF2
            val hash = hashPin(pin, salt)

            // Store hash and salt
            encryptedPrefs.edit()
                .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
                .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .apply()

            Log.d(TAG, "PIN saved successfully")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to save PIN", e)
            Result.failure(e)
        }
    }

    /**
     * Verify entered PIN against stored hash
     */
    fun verifyPin(pin: String): Boolean {
        return try {
            val storedHash = encryptedPrefs.getString(KEY_PIN_HASH, null)
            val storedSalt = encryptedPrefs.getString(KEY_PIN_SALT, null)

            if (storedHash == null || storedSalt == null) {
                Log.w(TAG, "No PIN stored")
                return false
            }

            val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
            val hash = hashPin(pin, salt)
            val computedHashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)

            val isValid = storedHash == computedHashBase64

            if (isValid) {
                Log.d(TAG, "PIN verified successfully")
                resetFailedAttempts()
            } else {
                Log.w(TAG, "PIN verification failed")
                incrementFailedAttempts()
            }

            isValid
        } catch (e: Exception) {
            Log.e(TAG, "PIN verification error", e)
            false
        }
    }

    /**
     * Hash PIN using PBKDF2
     */
    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_LENGTH)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    /**
     * Get current failed attempts count
     */
    fun getFailedAttempts(): Int {
        // Check if lockout has expired
        val lockoutTimestamp = encryptedPrefs.getLong(KEY_LOCKOUT_TIMESTAMP, 0)
        if (lockoutTimestamp > 0 && System.currentTimeMillis() - lockoutTimestamp > LOCKOUT_DURATION_MS) {
            // Lockout expired, reset attempts
            resetFailedAttempts()
            return 0
        }
        return encryptedPrefs.getInt(KEY_FAILED_ATTEMPTS, 0)
    }

    /**
     * Increment failed attempts counter
     */
    fun incrementFailedAttempts() {
        val currentAttempts = getFailedAttempts() + 1
        val editor = encryptedPrefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, currentAttempts)

        // Set lockout timestamp if max attempts reached
        if (currentAttempts >= 5) {
            editor.putLong(KEY_LOCKOUT_TIMESTAMP, System.currentTimeMillis())
        }

        editor.apply()
        Log.w(TAG, "Failed attempts: $currentAttempts")
    }

    /**
     * Reset failed attempts counter
     */
    fun resetFailedAttempts() {
        encryptedPrefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_TIMESTAMP, 0)
            .apply()
        Log.d(TAG, "Failed attempts reset")
    }

    /**
     * Check if biometric is enabled
     */
    fun isBiometricEnabled(): Boolean {
        return encryptedPrefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    /**
     * Enable or disable biometric
     */
    fun setBiometricEnabled(enabled: Boolean) {
        encryptedPrefs.edit()
            .putBoolean(KEY_BIOMETRIC_ENABLED, enabled)
            .apply()
        Log.d(TAG, "Biometric enabled: $enabled")
    }

    /**
     * Get remaining lockout time in milliseconds
     */
    fun getRemainingLockoutTime(): Long {
        val lockoutTimestamp = encryptedPrefs.getLong(KEY_LOCKOUT_TIMESTAMP, 0)
        if (lockoutTimestamp == 0L) return 0

        val elapsed = System.currentTimeMillis() - lockoutTimestamp
        val remaining = LOCKOUT_DURATION_MS - elapsed

        return if (remaining > 0) remaining else 0
    }

    /**
     * Clear all PIN data
     */
    fun clearAll(): Result<Unit> {
        return try {
            encryptedPrefs.edit().clear().apply()
            Log.d(TAG, "All PIN data cleared")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to clear PIN data", e)
            Result.failure(e)
        }
    }
}
