package com.threshwallet.app.data.local.keystore

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.google.gson.Gson
import com.threshwallet.app.domain.model.tss.KeyShare
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages encrypted storage of key shares
 * Uses Android Security library for encryption
 */
@Singleton
class KeyStoreManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        private const val TAG = "KeyStoreManager"
        private const val PREFS_NAME = "tss_keystore"
        private const val KEY_SHARE_PREFIX = "share_"
    }

    private val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    private val encryptedPrefs = EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    private val gson = Gson()

    /**
     * Save key share (encrypted)
     */
    fun saveKeyShare(keyShare: KeyShare): Result<Unit> = try {
        val json = gson.toJson(keyShare)
        val key = "$KEY_SHARE_PREFIX${keyShare.partyId}"

        encryptedPrefs.edit().apply {
            putString(key, json)
        }.apply()

        Log.d(TAG, "Saved key share: ${keyShare.partyId}")
        Result.success(Unit)
    } catch (e: Exception) {
        Log.e(TAG, "Failed to save key share: ${e.message}")
        Result.failure(e)
    }

    /**
     * Get key share (decrypted)
     */
    fun getKeyShare(partyId: String): Result<KeyShare?> {
        return try {
            val key = "$KEY_SHARE_PREFIX$partyId"
            val json = encryptedPrefs.getString(key, null)

            if (json == null) {
                return Result.success(null)
            }

            val keyShare = gson.fromJson(json, KeyShare::class.java)
            Log.d(TAG, "Retrieved key share: $partyId")
            Result.success(keyShare)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get key share: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Check if key exists
     */
    fun hasKeyShare(partyId: String): Boolean {
        val key = "$KEY_SHARE_PREFIX$partyId"
        return encryptedPrefs.contains(key)
    }

    /**
     * Get all parties' key shares
     */
    fun getAllKeyShares(): Result<List<KeyShare>> = try {
        val allPrefs = encryptedPrefs.all
        val shares = mutableListOf<KeyShare>()

        for ((key, value) in allPrefs) {
            if (key.startsWith(KEY_SHARE_PREFIX) && value is String) {
                val share = gson.fromJson(value, KeyShare::class.java)
                shares.add(share)
            }
        }

        Result.success(shares)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Delete key share
     */
    fun deleteKeyShare(partyId: String): Result<Unit> = try {
        val key = "$KEY_SHARE_PREFIX$partyId"
        encryptedPrefs.edit().apply {
            remove(key)
        }.apply()

        Log.d(TAG, "Deleted key share: $partyId")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }

    /**
     * Clear all key shares
     */
    fun clearAllKeyShares(): Result<Unit> = try {
        encryptedPrefs.edit().clear().apply()
        Log.d(TAG, "Cleared all key shares")
        Result.success(Unit)
    } catch (e: Exception) {
        Result.failure(e)
    }
}
