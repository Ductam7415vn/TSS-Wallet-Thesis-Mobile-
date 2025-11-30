package com.threshwallet.app.data.repository.tss

import android.util.Log
import com.threshwallet.app.data.local.keystore.KeyStoreManager
import com.threshwallet.app.data.remote.api.tss.KeyGenApiService
import com.threshwallet.app.data.remote.dto.tss.*
import com.threshwallet.app.domain.model.tss.KeyShare
import com.threshwallet.app.domain.model.tss.SerializedMessage
import com.threshwallet.app.domain.repository.tss.KeyGenRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementation of KeyGenRepository
 *
 * Provides both V1 (legacy) and V2 (structured messages) implementations.
 */
@Singleton
class KeyGenRepositoryImpl @Inject constructor(
    private val apiService: KeyGenApiService,
    private val keyStoreManager: KeyStoreManager
) : KeyGenRepository {

    companion object {
        private const val TAG = "KeyGenRepository"
    }

    // ========================================================================
    // COMMON OPERATIONS
    // ========================================================================

    override suspend fun healthCheck(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.healthCheck()
            if (response.isSuccessful) {
                Log.d(TAG, "Health check successful")
                Result.success("OK")
            } else {
                Log.e(TAG, "Health check failed: ${response.code()}")
                Result.failure(Exception("Backend unreachable: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Health check exception: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun startKeyGen(
        threshold: Int,
        parties: Int,
        partyIds: List<String>
    ): Result<StartKeyGenResponse> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting KeyGen: threshold=$threshold, parties=$parties")
            val request = StartKeyGenRequest(threshold, parties, partyIds)
            val response = apiService.startKeyGen(request)

            if (response.isSuccessful && response.body() != null) {
                Log.d(TAG, "KeyGen started: sessionId=${response.body()?.sessionId}")
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Log.e(TAG, "Failed to start KeyGen: ${response.code()} $error")
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "startKeyGen exception: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun getStatus(sessionId: String): Result<StatusResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getStatus(sessionId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getStatus exception: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun getShare(
        sessionId: String,
        partyId: String
    ): Result<ShareResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getShare(sessionId, partyId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getShare exception: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun executeKeyGen(sessionId: String): Result<StatusResponse> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Executing KeyGen for session: $sessionId")
            val response = apiService.executeKeyGen(sessionId)
            if (response.isSuccessful && response.body() != null) {
                Log.d(TAG, "KeyGen executed: status=${response.body()?.status}")
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Log.e(TAG, "Failed to execute KeyGen: ${response.code()} $error")
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "executeKeyGen exception: ${e.message}")
            Result.failure(e)
        }
    }

    // ========================================================================
    // V2 OPERATIONS - Structured Messages
    // ========================================================================

    override suspend fun getMessagesV2(
        sessionId: String,
        partyId: String
    ): Result<MessagesResponseV2> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Getting messages V2 for party: $partyId")
            val response = apiService.getMessagesV2(sessionId, partyId)
            if (response.isSuccessful && response.body() != null) {
                val body = response.body()!!
                Log.d(TAG, "Got ${body.messages.size} messages (round ${body.roundNum})")
                Result.success(body)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getMessagesV2 exception: ${e.message}")
            Result.failure(e)
        }
    }

    override suspend fun sendMessageV2(
        sessionId: String,
        partyId: String,
        message: SerializedMessage
    ): Result<ReceiveMessageResponse> = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Sending message V2 from party: $partyId (round ${message.round})")

            // Convert domain model to DTO
            val messageDto = SerializedMessageDto(
                round = message.round,
                from = message.from,
                to = message.to,
                isBroadcast = message.isBroadcast,
                payload = message.payload,
                sessionId = message.sessionId,
                timestamp = message.timestamp
            )

            val request = SendMessageRequest(partyId, messageDto)
            val response = apiService.sendMessageV2(sessionId, request)

            if (response.isSuccessful && response.body() != null) {
                Log.d(TAG, "Message sent successfully to ${response.body()?.partyId}")
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Log.e(TAG, "Failed to send message: ${response.code()} $error")
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "sendMessageV2 exception: ${e.message}")
            Result.failure(e)
        }
    }

    // ========================================================================
    // V1 OPERATIONS - Legacy
    // ========================================================================

    @Deprecated("Use getMessagesV2 for structured messages")
    override suspend fun getMessages(
        sessionId: String,
        partyId: String
    ): Result<MessagesResponse> = withContext(Dispatchers.IO) {
        try {
            val response = apiService.getMessages(sessionId, partyId)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "getMessages exception: ${e.message}")
            Result.failure(e)
        }
    }

    @Deprecated("Use sendMessageV2 for structured messages")
    override suspend fun sendMessage(
        sessionId: String,
        partyId: String,
        message: String
    ): Result<MessageResponse> = withContext(Dispatchers.IO) {
        try {
            val request = MessageRequest(partyId, message)
            val response = apiService.sendMessage(sessionId, request)
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                val error = response.errorBody()?.string() ?: "Unknown error"
                Result.failure(Exception("${response.code()}: $error"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "sendMessage exception: ${e.message}")
            Result.failure(e)
        }
    }

    // ========================================================================
    // LOCAL STORAGE OPERATIONS
    // ========================================================================

    override suspend fun saveKeyShare(keyShare: KeyShare): Result<Unit> = withContext(Dispatchers.IO) {
        keyStoreManager.saveKeyShare(keyShare)
    }

    override suspend fun getLocalKeyShare(partyId: String): Result<KeyShare?> = withContext(Dispatchers.IO) {
        keyStoreManager.getKeyShare(partyId)
    }

    override suspend fun hasLocalKeyShare(partyId: String): Boolean = withContext(Dispatchers.IO) {
        keyStoreManager.hasKeyShare(partyId)
    }

    override suspend fun getAllLocalKeyShares(): Result<List<KeyShare>> = withContext(Dispatchers.IO) {
        keyStoreManager.getAllKeyShares()
    }

    override suspend fun deleteLocalKeyShare(partyId: String): Result<Unit> = withContext(Dispatchers.IO) {
        keyStoreManager.deleteKeyShare(partyId)
    }

    override suspend fun clearAllLocalKeyShares(): Result<Unit> = withContext(Dispatchers.IO) {
        keyStoreManager.clearAllKeyShares()
    }
}
