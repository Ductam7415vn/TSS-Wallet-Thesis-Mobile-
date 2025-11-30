package com.threshwallet.app.data.remote.api.tss

import com.threshwallet.app.data.remote.dto.tss.SendSigningMessageRequest
import com.threshwallet.app.data.remote.dto.tss.SignatureResponse
import com.threshwallet.app.data.remote.dto.tss.SigningMessagesResponse
import com.threshwallet.app.data.remote.dto.tss.SigningStatusResponse
import com.threshwallet.app.data.remote.dto.tss.StartSigningRequest
import com.threshwallet.app.data.remote.dto.tss.StartSigningResponse
import com.threshwallet.app.data.remote.dto.tss.VerifySignatureRequest
import com.threshwallet.app.data.remote.dto.tss.VerifySignatureResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit API service for TSS Signing endpoints
 *
 * Base URL: AppConfig.BACKEND_URL (e.g., http://192.168.100.173:8080)
 */
interface SigningApiService {

    // ========================================================================
    // SIGNING SESSION MANAGEMENT
    // ========================================================================

    /**
     * Start a new signing session
     *
     * POST /signing/start
     *
     * @param request Contains keygenSessionId, message hash, and signer IDs
     * @return SigningSession with signingId and initial status
     */
    @POST("signing/start")
    suspend fun startSigning(
        @Body request: StartSigningRequest
    ): Response<StartSigningResponse>

    /**
     * Get signing session status
     *
     * GET /signing/{signingId}/status
     *
     * @param signingId The signing session ID
     * @return Current status of the signing session
     */
    @GET("signing/{signingId}/status")
    suspend fun getSigningStatus(
        @Path("signingId") signingId: String
    ): Response<SigningStatusResponse>

    /**
     * Get the final signature after signing completes
     *
     * GET /signing/{signingId}/signature
     *
     * @param signingId The signing session ID
     * @return The ECDSA signature (r, s, v)
     */
    @GET("signing/{signingId}/signature")
    suspend fun getSignature(
        @Path("signingId") signingId: String
    ): Response<SignatureResponse>

    // ========================================================================
    // MESSAGE RELAY (if needed for multi-round protocol)
    // ========================================================================

    /**
     * Get pending messages for a party
     *
     * GET /signing/{signingId}/messages?partyId={partyId}
     */
    @GET("signing/{signingId}/messages")
    suspend fun getMessages(
        @Path("signingId") signingId: String,
        @Query("partyId") partyId: String
    ): Response<SigningMessagesResponse>

    /**
     * Send a message from a party
     *
     * POST /signing/{signingId}/message
     */
    @POST("signing/{signingId}/message")
    suspend fun sendMessage(
        @Path("signingId") signingId: String,
        @Body request: SendSigningMessageRequest
    ): Response<SigningStatusResponse>

    // ========================================================================
    // SIGNATURE VERIFICATION
    // ========================================================================

    /**
     * Verify a signature
     *
     * POST /signing/verify
     *
     * @param request Contains keygenSessionId, message hash, and signature
     * @return Verification result (valid: true/false)
     */
    @POST("signing/verify")
    suspend fun verifySignature(
        @Body request: VerifySignatureRequest
    ): Response<VerifySignatureResponse>
}
