package com.threshwallet.app.data.local.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.threshwallet.app.config.AuthConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages authentication tokens (JWT and API keys) with secure storage
 * Uses EncryptedSharedPreferences for secure token storage
 */
@Singleton
class AuthTokenManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val _isAuthenticated = MutableStateFlow(false)
    val isAuthenticated: StateFlow<Boolean> = _isAuthenticated.asStateFlow()

    private val _currentUser = MutableStateFlow<String?>(null)
    val currentUser: StateFlow<String?> = _currentUser.asStateFlow()

    private val encryptedPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            "auth_tokens_prefs",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    init {
        // Check if we have valid tokens on init
        _isAuthenticated.value = hasValidToken()
        _currentUser.value = getUsername()
    }

    /**
     * Save JWT token after successful login
     */
    fun saveJwtToken(token: String, expiryMs: Long? = null) {
        encryptedPrefs.edit().apply {
            putString(AuthConfig.KEY_JWT_TOKEN, token)
            expiryMs?.let { putLong(AuthConfig.KEY_TOKEN_EXPIRY, it) }
            apply()
        }
        _isAuthenticated.value = true
    }

    /**
     * Save refresh token for token renewal
     */
    fun saveRefreshToken(token: String) {
        encryptedPrefs.edit().putString(AuthConfig.KEY_REFRESH_TOKEN, token).apply()
    }

    /**
     * Save API key for device authentication
     */
    fun saveApiKey(apiKey: String) {
        encryptedPrefs.edit().putString(AuthConfig.KEY_API_KEY, apiKey).apply()
        _isAuthenticated.value = true
    }

    /**
     * Save user info after login
     */
    fun saveUserInfo(userId: String, username: String) {
        encryptedPrefs.edit().apply {
            putString(AuthConfig.KEY_USER_ID, userId)
            putString(AuthConfig.KEY_USERNAME, username)
            apply()
        }
        _currentUser.value = username
    }

    /**
     * Get JWT token for API requests
     */
    fun getJwtToken(): String? {
        return encryptedPrefs.getString(AuthConfig.KEY_JWT_TOKEN, null)
    }

    /**
     * Get refresh token for token renewal
     */
    fun getRefreshToken(): String? {
        return encryptedPrefs.getString(AuthConfig.KEY_REFRESH_TOKEN, null)
    }

    /**
     * Get API key for requests
     */
    fun getApiKey(): String? {
        return encryptedPrefs.getString(AuthConfig.KEY_API_KEY, null)
    }

    /**
     * Get user ID
     */
    fun getUserId(): String? {
        return encryptedPrefs.getString(AuthConfig.KEY_USER_ID, null)
    }

    /**
     * Get username
     */
    fun getUsername(): String? {
        return encryptedPrefs.getString(AuthConfig.KEY_USERNAME, null)
    }

    /**
     * Get token expiry timestamp
     */
    fun getTokenExpiry(): Long {
        return encryptedPrefs.getLong(AuthConfig.KEY_TOKEN_EXPIRY, 0L)
    }

    /**
     * Check if JWT token is still valid (not expired)
     */
    fun isTokenValid(): Boolean {
        val token = getJwtToken() ?: return false
        val expiry = getTokenExpiry()

        // If no expiry set, assume token is valid
        if (expiry == 0L) return token.isNotEmpty()

        // Check if token is expired (with buffer)
        val now = System.currentTimeMillis()
        return now < (expiry - AuthConfig.TOKEN_EXPIRY_BUFFER_MS)
    }

    /**
     * Check if we have any valid authentication method
     */
    fun hasValidToken(): Boolean {
        // Check JWT first
        if (isTokenValid()) return true

        // Fall back to API key
        return getApiKey()?.isNotEmpty() == true
    }

    /**
     * Get authorization header value
     * Returns JWT Bearer token if available, otherwise null
     */
    fun getAuthorizationHeader(): String? {
        val jwtToken = getJwtToken()
        return if (jwtToken?.isNotEmpty() == true) {
            "${AuthConfig.BEARER_PREFIX}$jwtToken"
        } else {
            null
        }
    }

    /**
     * Clear all tokens (logout)
     */
    fun clearTokens() {
        encryptedPrefs.edit().apply {
            remove(AuthConfig.KEY_JWT_TOKEN)
            remove(AuthConfig.KEY_REFRESH_TOKEN)
            remove(AuthConfig.KEY_API_KEY)
            remove(AuthConfig.KEY_TOKEN_EXPIRY)
            remove(AuthConfig.KEY_USER_ID)
            remove(AuthConfig.KEY_USERNAME)
            apply()
        }
        _isAuthenticated.value = false
        _currentUser.value = null
    }

    /**
     * Check if token needs refresh
     */
    fun needsRefresh(): Boolean {
        val expiry = getTokenExpiry()
        if (expiry == 0L) return false

        val now = System.currentTimeMillis()
        val bufferTime = AuthConfig.TOKEN_EXPIRY_BUFFER_MS

        // Token needs refresh if we're within the buffer period
        return now >= (expiry - bufferTime) && now < expiry
    }
}
