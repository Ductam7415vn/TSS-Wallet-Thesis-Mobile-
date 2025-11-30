package com.threshwallet.app.data.remote.api.tss

import com.threshwallet.app.data.remote.dto.tss.*
import retrofit2.Response
import retrofit2.http.*

/**
 * Retrofit interface for KeyGen API
 *
 * Provides both V1 (legacy) and V2 (structured messages) endpoints.
 * V2 endpoints use SerializedMessageDto for full message metadata.
 */
interface KeyGenApiService {

    // ========================================================================
    // COMMON ENDPOINTS
    // ========================================================================

    /**
     * Health check endpoint
     */
    @GET("/health")
    suspend fun healthCheck(): Response<HealthResponse>

    /**
     * Start KeyGen session
     */
    @POST("/keygen/start")
    suspend fun startKeyGen(
        @Body request: StartKeyGenRequest
    ): Response<StartKeyGenResponse>

    /**
     * Get session status
     */
    @GET("/keygen/{sessionId}/status")
    suspend fun getStatus(
        @Path("sessionId") sessionId: String
    ): Response<StatusResponse>

    /**
     * Get completed share
     */
    @GET("/keygen/{sessionId}/share/{partyId}")
    suspend fun getShare(
        @Path("sessionId") sessionId: String,
        @Path("partyId") partyId: String
    ): Response<ShareResponse>

    /**
     * Execute KeyGen (backend does actual computation)
     */
    @POST("/keygen/{sessionId}/execute")
    suspend fun executeKeyGen(
        @Path("sessionId") sessionId: String
    ): Response<StatusResponse>

    // ========================================================================
    // V2 ENDPOINTS - Structured Messages (SerializedMessageDto)
    // ========================================================================

    /**
     * Get messages for party (polling) - V2 with structured messages
     *
     * Returns MessagesResponseV2 containing List<SerializedMessageDto>
     * with full message metadata (round, from, to, isBroadcast, payload)
     */
    @GET("/keygen/{sessionId}/messages")
    suspend fun getMessagesV2(
        @Path("sessionId") sessionId: String,
        @Query("partyId") partyId: String
    ): Response<MessagesResponseV2>

    /**
     * Send message from party - V2 with structured message
     *
     * Accepts SendMessageRequest containing SerializedMessageDto
     */
    @POST("/keygen/{sessionId}/message")
    suspend fun sendMessageV2(
        @Path("sessionId") sessionId: String,
        @Body request: SendMessageRequest
    ): Response<ReceiveMessageResponse>

    // ========================================================================
    // V1 ENDPOINTS - Legacy (Simple base64 strings)
    // Kept for backward compatibility
    // ========================================================================

    /**
     * Get messages for party (polling) - V1 legacy
     * @deprecated Use getMessagesV2 for structured messages
     */
    @GET("/keygen/{sessionId}/messages")
    suspend fun getMessages(
        @Path("sessionId") sessionId: String,
        @Query("partyId") partyId: String
    ): Response<MessagesResponse>

    /**
     * Send message from party - V1 legacy
     * @deprecated Use sendMessageV2 for structured messages
     */
    @POST("/keygen/{sessionId}/message")
    suspend fun sendMessage(
        @Path("sessionId") sessionId: String,
        @Body request: MessageRequest
    ): Response<MessageResponse>
}
