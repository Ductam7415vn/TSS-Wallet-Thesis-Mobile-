package com.threshwallet.app.config

/**
 * Authentication configuration for TSS Backend API
 * Supports both JWT tokens and API keys as per backend Phase 2
 */
object AuthConfig {
    // Header names (matching Go backend)
    const val HEADER_AUTHORIZATION = "Authorization"
    const val HEADER_API_KEY = "X-API-Key"
    const val BEARER_PREFIX = "Bearer "

    // Token storage keys
    const val KEY_JWT_TOKEN = "jwt_token"
    const val KEY_API_KEY = "api_key"
    const val KEY_REFRESH_TOKEN = "refresh_token"
    const val KEY_TOKEN_EXPIRY = "token_expiry"
    const val KEY_USER_ID = "user_id"
    const val KEY_USERNAME = "username"

    // Token expiry buffer (refresh 5 minutes before expiry)
    const val TOKEN_EXPIRY_BUFFER_MS = 5 * 60 * 1000L

    // API endpoints
    const val ENDPOINT_LOGIN = "/api/v1/auth/login"
    const val ENDPOINT_REGISTER = "/api/v1/auth/register"
    const val ENDPOINT_REFRESH = "/api/v1/auth/refresh"
    const val ENDPOINT_API_KEYS = "/api/v1/auth/api-keys"
}
