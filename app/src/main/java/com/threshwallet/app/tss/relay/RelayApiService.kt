package com.threshwallet.app.tss.relay

import com.threshwallet.app.tss.models.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit API Service for Relay Server
 *
 * This service handles HTTP communication with the relay server
 * for device registration, session management, and message polling.
 *
 * WebSocket is preferred for real-time communication,
 * but HTTP polling is available as fallback.
 */
interface RelayApiService {

    // ============================================================
    // DEVICE REGISTRATION
    // ============================================================

    /**
     * Register this device with the relay server
     *
     * @param request Contains deviceId, publicKey (X25519), and optional pushToken
     * @return Registration response with expiry time
     */
    @POST("relay/register")
    suspend fun registerDevice(
        @Body request: RelayRegisterRequest
    ): Response<RelayRegisterResponse>

    /**
     * Update device push token
     */
    @PUT("relay/device/{deviceId}/token")
    suspend fun updatePushToken(
        @Path("deviceId") deviceId: String,
        @Body request: Map<String, String>  // {"pushToken": "..."}
    ): Response<Unit>

    /**
     * Get peer device's public key for E2E encryption
     */
    @GET("relay/device/{deviceId}/publicKey")
    suspend fun getDevicePublicKey(
        @Path("deviceId") deviceId: String
    ): Response<Map<String, String>>  // {"publicKey": "base64..."}

    // ============================================================
    // SESSION MANAGEMENT
    // ============================================================

    /**
     * Create a new MPC session
     *
     * @param request Session configuration (parties, threshold, type)
     * @return Created session info
     */
    @POST("relay/session")
    suspend fun createSession(
        @Body request: RelayCreateSessionRequest
    ): Response<RelayCreateSessionResponse>

    /**
     * Get session status
     */
    @GET("relay/session/{sessionId}")
    suspend fun getSessionStatus(
        @Path("sessionId") sessionId: String
    ): Response<RelaySessionStatusResponse>

    /**
     * Join an existing session
     */
    @POST("relay/session/{sessionId}/join")
    suspend fun joinSession(
        @Path("sessionId") sessionId: String,
        @Body request: Map<String, String>  // {"deviceId": "..."}
    ): Response<RelaySessionStatusResponse>

    /**
     * Leave/delete a session
     */
    @DELETE("relay/session/{sessionId}")
    suspend fun deleteSession(
        @Path("sessionId") sessionId: String
    ): Response<Unit>

    // ============================================================
    // MESSAGE HANDLING
    // ============================================================

    /**
     * Send encrypted message to peer(s)
     *
     * @param request Message with E2E encrypted payload
     * @return Message ID and delivery status
     */
    @POST("relay/send")
    suspend fun sendMessage(
        @Body request: RelaySendMessageRequest
    ): Response<RelaySendMessageResponse>

    /**
     * Poll for messages (HTTP fallback when WebSocket unavailable)
     *
     * @param deviceId This device's ID
     * @param sessionId Optional: filter by session
     * @param sinceTimestamp Optional: only get messages after this time
     * @return List of pending messages
     */
    @GET("relay/messages")
    suspend fun getMessages(
        @Query("deviceId") deviceId: String,
        @Query("sessionId") sessionId: String? = null,
        @Query("since") sinceTimestamp: Long? = null
    ): Response<RelayMessagesResponse>

    /**
     * Acknowledge message receipt (marks as delivered)
     */
    @POST("relay/messages/{messageId}/ack")
    suspend fun acknowledgeMessage(
        @Path("messageId") messageId: String
    ): Response<Unit>

    /**
     * Get specific message by ID
     */
    @GET("relay/messages/{messageId}")
    suspend fun getMessage(
        @Path("messageId") messageId: String
    ): Response<RelayMessage>

    // ============================================================
    // HEALTH & STATUS
    // ============================================================

    /**
     * Health check for relay server
     */
    @GET("relay/health")
    suspend fun healthCheck(): Response<Map<String, Any>>
}
