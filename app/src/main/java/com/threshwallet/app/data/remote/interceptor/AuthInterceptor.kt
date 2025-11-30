package com.threshwallet.app.data.remote.interceptor

import com.threshwallet.app.config.AuthConfig
import com.threshwallet.app.data.local.security.AuthTokenManager
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject
import javax.inject.Singleton

/**
 * OkHttp Interceptor that adds authentication headers to requests
 * Supports both JWT Bearer tokens and API keys
 */
@Singleton
class AuthInterceptor @Inject constructor(
    private val authTokenManager: AuthTokenManager
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val originalRequest = chain.request()

        // Skip auth for login/register endpoints
        val path = originalRequest.url.encodedPath
        if (isPublicEndpoint(path)) {
            return chain.proceed(originalRequest)
        }

        // Build request with auth headers
        val requestBuilder = originalRequest.newBuilder()

        // Add JWT token if available
        authTokenManager.getAuthorizationHeader()?.let { authHeader ->
            requestBuilder.addHeader(AuthConfig.HEADER_AUTHORIZATION, authHeader)
        }

        // Add API key if available (as backup or additional auth)
        authTokenManager.getApiKey()?.let { apiKey ->
            requestBuilder.addHeader(AuthConfig.HEADER_API_KEY, apiKey)
        }

        return chain.proceed(requestBuilder.build())
    }

    /**
     * Check if endpoint is public (doesn't require auth)
     */
    private fun isPublicEndpoint(path: String): Boolean {
        val publicEndpoints = listOf(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/health",
            "/api/health"
        )
        return publicEndpoints.any { path.contains(it) }
    }
}
