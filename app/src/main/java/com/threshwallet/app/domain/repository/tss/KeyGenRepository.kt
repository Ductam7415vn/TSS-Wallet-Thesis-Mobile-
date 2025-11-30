package com.threshwallet.app.domain.repository.tss

import com.threshwallet.app.data.remote.dto.tss.*
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.model.tss.SerializedMessage

/**
 * Repository interface for KeyGen operations
 *
 * Provides both V1 (legacy) and V2 (structured messages) methods.
 * V2 methods use SerializedMessage for full message metadata.
 */
interface KeyGenRepository {

    // ========================================================================
    // COMMON OPERATIONS
    // ========================================================================

    /**
     * Check if backend is healthy
     */
    suspend fun healthCheck(): Result<String>

    /**
     * Start KeyGen session
     */
    suspend fun startKeyGen(
        threshold: Int,
        parties: Int,
        partyIds: List<String>
    ): Result<StartKeyGenResponse>

    /**
     * Get session status
     */
    suspend fun getStatus(sessionId: String): Result<StatusResponse>

    /**
     * Get completed share
     */
    suspend fun getShare(
        sessionId: String,
        partyId: String
    ): Result<ShareResponse>

    /**
     * Execute KeyGen on backend
     */
    suspend fun executeKeyGen(sessionId: String): Result<StatusResponse>

    // ========================================================================
    // V2 OPERATIONS - Structured Messages
    // ========================================================================

    /**
     * Get messages for party - V2 with structured messages
     *
     * Returns MessagesResponseV2 containing List<SerializedMessageDto>
     * with full message metadata
     */
    suspend fun getMessagesV2(
        sessionId: String,
        partyId: String
    ): Result<MessagesResponseV2>

    /**
     * Send structured message from party - V2
     *
     * @param sessionId Session identifier
     * @param partyId Sender party ID
     * @param message Structured message with metadata
     */
    suspend fun sendMessageV2(
        sessionId: String,
        partyId: String,
        message: SerializedMessage
    ): Result<ReceiveMessageResponse>

    // ========================================================================
    // V1 OPERATIONS - Legacy (Simple base64 strings)
    // ========================================================================

    /**
     * Get messages for party - V1 legacy
     * @deprecated Use getMessagesV2 for structured messages
     */
    suspend fun getMessages(
        sessionId: String,
        partyId: String
    ): Result<MessagesResponse>

    /**
     * Send message from party - V1 legacy
     * @deprecated Use sendMessageV2 for structured messages
     */
    suspend fun sendMessage(
        sessionId: String,
        partyId: String,
        message: String
    ): Result<MessageResponse>

    // ========================================================================
    // LOCAL STORAGE OPERATIONS
    // ========================================================================

    /**
     * Save key share locally
     */
    suspend fun saveKeyShare(keyShare: KeyShare): Result<Unit>

    /**
     * Get key share from local storage
     */
    suspend fun getLocalKeyShare(partyId: String): Result<KeyShare?>

    /**
     * Check if local key share exists
     */
    suspend fun hasLocalKeyShare(partyId: String): Boolean

    /**
     * Get all local key shares
     */
    suspend fun getAllLocalKeyShares(): Result<List<KeyShare>>

    /**
     * Delete local key share
     */
    suspend fun deleteLocalKeyShare(partyId: String): Result<Unit>

    /**
     * Clear all local key shares
     */
    suspend fun clearAllLocalKeyShares(): Result<Unit>
}
