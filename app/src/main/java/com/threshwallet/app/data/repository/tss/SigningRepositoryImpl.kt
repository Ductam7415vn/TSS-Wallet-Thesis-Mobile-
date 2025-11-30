package com.threshwallet.app.data.repository.tss

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.threshwallet.app.data.remote.api.tss.SigningApiService
import com.threshwallet.app.data.remote.dto.tss.StartSigningRequest
import com.threshwallet.app.data.remote.dto.tss.VerifySignatureRequest
import com.threshwallet.app.domain.model.tss.Signature
import com.threshwallet.app.domain.model.tss.SigningSession
import com.threshwallet.app.domain.model.tss.SigningStatus
import com.threshwallet.app.domain.repository.tss.SigningRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SigningRepositoryImpl @Inject constructor(
    private val signingApiService: SigningApiService,
    private val moshi: Moshi,
    @ApplicationContext private val context: Context
) : SigningRepository {

    companion object {
        private const val TAG = "SigningRepository"
        private const val PREF_NAME = "signing_encrypted_prefs"
        private const val KEY_SIGNATURES = "signatures"
    }

    private val encryptedPrefs by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            PREF_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    override suspend fun startSigning(
        keygenSessionId: String,
        message: String,
        signerIds: List<String>
    ): Result<SigningSession> {
        return try {
            Log.d(TAG, "Starting signing session for keygenSession: $keygenSessionId")
            Log.d(TAG, "Message to sign: $message")
            Log.d(TAG, "Signers: $signerIds")

            val request = StartSigningRequest(
                keygenSessionId = keygenSessionId,
                message = message,
                signerIds = signerIds
            )

            val response = signingApiService.startSigning(request)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val session = SigningSession(
                        signingId = body.signingId,
                        keygenSessionId = body.keygenSessionId,
                        message = body.message,
                        signerIds = body.signerIds,
                        status = parseStatus(body.status)
                    )
                    Log.d(TAG, "Signing session created: ${session.signingId}")
                    Result.success(session)
                } else {
                    Result.failure(Exception("Empty response body"))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Start signing failed: $errorBody")
                Result.failure(Exception("Start signing failed: ${response.code()} - $errorBody"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception starting signing: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getSigningStatus(signingId: String): Result<SigningStatus> {
        return try {
            val response = signingApiService.getSigningStatus(signingId)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val status = parseStatus(body.status)
                    Log.d(TAG, "Signing status: $status")
                    Result.success(status)
                } else {
                    Result.failure(Exception("Empty response body"))
                }
            } else {
                Result.failure(Exception("Get status failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception getting status: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun getSignature(signingId: String): Result<Signature> {
        return try {
            Log.d(TAG, "Getting signature for: $signingId")
            val response = signingApiService.getSignature(signingId)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null && body.isValid()) {
                    val signature = Signature(
                        signingId = body.signingId,
                        r = body.r,
                        s = body.s,
                        v = body.v,
                        messageHash = body.messageHash ?: ""
                    )
                    Log.d(TAG, "Signature retrieved: r=${signature.r.take(10)}...")
                    Result.success(signature)
                } else {
                    val errorMsg = body?.error ?: "Invalid signature data"
                    Log.e(TAG, "Invalid signature: $errorMsg")
                    Result.failure(Exception(errorMsg))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Result.failure(Exception("Get signature failed: ${response.code()} - $errorBody"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception getting signature: ${e.message}", e)
            Result.failure(e)
        }
    }

    override suspend fun waitForCompletion(
        signingId: String,
        timeoutMs: Long,
        pollIntervalMs: Long
    ): Result<SigningStatus> {
        val startTime = System.currentTimeMillis()

        while (System.currentTimeMillis() - startTime < timeoutMs) {
            val statusResult = getSigningStatus(signingId)

            statusResult.getOrNull()?.let { status ->
                when (status) {
                    SigningStatus.COMPLETED -> {
                        Log.d(TAG, "Signing completed!")
                        return Result.success(status)
                    }
                    SigningStatus.FAILED -> {
                        Log.e(TAG, "Signing failed")
                        return Result.failure(Exception("Signing failed"))
                    }
                    SigningStatus.TIMEOUT -> {
                        Log.e(TAG, "Signing timed out on server")
                        return Result.failure(Exception("Signing timed out on server"))
                    }
                    else -> {
                        // Still in progress, continue polling
                        Log.d(TAG, "Signing in progress... status: $status")
                    }
                }
            }

            delay(pollIntervalMs)
        }

        return Result.failure(Exception("Polling timeout after ${timeoutMs}ms"))
    }

    override suspend fun saveSignature(signature: Signature) {
        try {
            val existingSignatures = getLocalSignatures().getOrDefault(emptyList()).toMutableList()
            existingSignatures.add(signature)

            val adapter = moshi.adapter<List<Signature>>(
                Types.newParameterizedType(List::class.java, Signature::class.java)
            )
            val json = adapter.toJson(existingSignatures)

            encryptedPrefs.edit().putString(KEY_SIGNATURES, json).apply()
            Log.d(TAG, "Signature saved locally")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving signature: ${e.message}", e)
        }
    }

    override suspend fun getLocalSignatures(): Result<List<Signature>> {
        return try {
            val json = encryptedPrefs.getString(KEY_SIGNATURES, null)
            if (json != null) {
                val adapter = moshi.adapter<List<Signature>>(
                    Types.newParameterizedType(List::class.java, Signature::class.java)
                )
                val signatures = adapter.fromJson(json) ?: emptyList()
                Result.success(signatures)
            } else {
                Result.success(emptyList())
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading signatures: ${e.message}", e)
            Result.success(emptyList())
        }
    }

    override suspend fun verifySignature(
        keygenSessionId: String,
        messageHash: String,
        signature: String
    ): Result<Boolean> {
        return try {
            Log.d(TAG, "Verifying signature for session: $keygenSessionId")

            val request = VerifySignatureRequest(
                keygenSessionId = keygenSessionId,
                message = messageHash,
                signature = signature
            )

            val response = signingApiService.verifySignature(request)

            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    Log.d(TAG, "Signature verification result: ${body.valid}")
                    Result.success(body.valid)
                } else {
                    Result.failure(Exception("Empty response body"))
                }
            } else {
                val errorBody = response.errorBody()?.string()
                Log.e(TAG, "Verification failed: $errorBody")
                Result.failure(Exception("Verification failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Exception verifying signature: ${e.message}", e)
            Result.failure(e)
        }
    }

    private fun parseStatus(status: String): SigningStatus {
        return when (status.lowercase()) {
            "created", "initialized" -> SigningStatus.CREATED  // Backend v4.0 uses "initialized"
            "in_progress", "inprogress", "executing" -> SigningStatus.IN_PROGRESS
            "completed", "success", "ready" -> SigningStatus.COMPLETED
            "failed", "error" -> SigningStatus.FAILED
            "timeout" -> SigningStatus.TIMEOUT
            else -> {
                Log.w(TAG, "Unknown status: $status, defaulting to CREATED")
                SigningStatus.CREATED
            }
        }
    }
}
