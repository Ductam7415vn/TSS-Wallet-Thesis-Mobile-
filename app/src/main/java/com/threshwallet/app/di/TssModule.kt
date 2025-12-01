package com.threshwallet.app.di

import android.content.Context
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.threshwallet.app.config.AppConfig
import com.threshwallet.app.data.remote.api.tss.KeyGenApiService
import com.threshwallet.app.data.remote.api.tss.SigningApiService
import com.threshwallet.app.tss.crypto.E2ECrypto
import com.threshwallet.app.tss.crypto.E2ECryptoFactory
import com.threshwallet.app.tss.engine.ServerSideTssEngine
import com.threshwallet.app.tss.engine.TssEngine
import com.threshwallet.app.tss.engine.TssEngineFactory
import com.threshwallet.app.tss.engine.TssEngineMode
import com.threshwallet.app.tss.relay.RelayApiService
import com.threshwallet.app.tss.relay.RelayRepository
import com.threshwallet.app.tss.relay.RelayRepositoryImpl
import com.threshwallet.app.tss.coordinator.TssCoordinator
import com.threshwallet.app.tss.coordinator.TssCoordinatorFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.UUID
import javax.inject.Named
import javax.inject.Singleton

/**
 * Hilt Module for TSS (Threshold Signature Scheme) components
 *
 * Provides:
 * - E2E Encryption
 * - Relay API Service
 * - Relay Repository
 * - TSS Engine (Server-side for MVP, Client-side when Gomobile ready)
 */
@Module
@InstallIn(SingletonComponent::class)
object TssModule {

    // ============================================================
    // CONFIGURATION
    // ============================================================

    /**
     * Device ID - unique identifier for this device
     * In production, this should be stored persistently
     */
    @Provides
    @Singleton
    @Named("deviceId")
    fun provideDeviceId(@ApplicationContext context: Context): String {
        // Try to get existing device ID from preferences
        val prefs = context.getSharedPreferences("tss_config", Context.MODE_PRIVATE)
        var deviceId = prefs.getString("device_id", null)

        if (deviceId == null) {
            // Generate new device ID
            deviceId = "device_${UUID.randomUUID().toString().take(8)}"
            prefs.edit().putString("device_id", deviceId).apply()
        }

        return deviceId
    }

    /**
     * Auth token for relay server
     * In production, this should come from proper authentication
     */
    @Provides
    @Singleton
    @Named("relayAuthToken")
    fun provideRelayAuthToken(): String {
        // For MVP, use a static token or generate one
        // Production should use JWT from authentication service
        return "mvp-auth-token-${System.currentTimeMillis()}"
    }

    // ============================================================
    // E2E ENCRYPTION
    // ============================================================

    /**
     * E2E Crypto instance
     * Uses AES-GCM for MVP, will use X25519+ChaCha20 when Gomobile ready
     */
    @Provides
    @Singleton
    fun provideE2ECrypto(): E2ECrypto {
        return E2ECryptoFactory.getInstance()
    }

    // ============================================================
    // RELAY API
    // ============================================================

    /**
     * Moshi instance for JSON parsing in relay
     */
    @Provides
    @Singleton
    @Named("relayMoshi")
    fun provideRelayMoshi(): Moshi {
        return Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    /**
     * Relay API Service
     * For communication with the relay server (when in production mode)
     */
    @Provides
    @Singleton
    fun provideRelayApiService(
        okHttpClient: OkHttpClient,
        @Named("relayMoshi") moshi: Moshi
    ): RelayApiService {
        // Use same base URL as main API for MVP
        // In production, relay might be a separate server
        val relayBaseUrl = AppConfig.BACKEND_URL

        return Retrofit.Builder()
            .baseUrl(relayBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RelayApiService::class.java)
    }

    /**
     * Relay Repository
     */
    @Provides
    @Singleton
    fun provideRelayRepository(
        relayApiService: RelayApiService,
        @Named("deviceId") deviceId: String,
        @Named("relayAuthToken") authToken: String
    ): RelayRepository {
        return RelayRepositoryImpl(
            relayApiService = relayApiService,
            deviceId = deviceId,
            authToken = authToken,
            baseUrl = AppConfig.BACKEND_URL
        )
    }

    // ============================================================
    // TSS ENGINE
    // ============================================================

    /**
     * TSS Engine Mode
     * Controls whether computation happens server-side or client-side
     */
    @Provides
    @Singleton
    @Named("tssEngineMode")
    fun provideTssEngineMode(): TssEngineMode {
        // For MVP, always use server-side
        // When Gomobile is integrated, this can be changed to CLIENT_SIDE
        return if (TssEngineFactory.isGomobileAvailable()) {
            TssEngineMode.CLIENT_SIDE
        } else {
            TssEngineMode.SERVER_SIDE
        }
    }

    /**
     * Server-Side TSS Engine (MVP)
     * Initialized with existing API services
     */
    @Provides
    @Singleton
    fun provideServerSideTssEngine(
        keyGenApiService: KeyGenApiService,
        signingApiService: SigningApiService
    ): ServerSideTssEngine {
        val engine = ServerSideTssEngine()
        engine.initialize(keyGenApiService, signingApiService)
        return engine
    }

    /**
     * TSS Engine
     * Returns appropriate engine based on mode
     */
    @Provides
    @Singleton
    fun provideTssEngine(
        @Named("tssEngineMode") mode: TssEngineMode,
        serverSideTssEngine: ServerSideTssEngine
    ): TssEngine {
        // Configure factory
        TssEngineFactory.setMode(mode)

        // For MVP, always return server-side engine
        // When Gomobile is ready, factory will return client-side engine
        return when (mode) {
            TssEngineMode.SERVER_SIDE -> serverSideTssEngine
            else -> TssEngineFactory.getInstance(mode)
        }
    }

    // ============================================================
    // TSS COORDINATOR
    // ============================================================

    /**
     * TSS Coordinator
     * Orchestrates MPC sessions using TssEngine and RelayRepository
     */
    @Provides
    @Singleton
    fun provideTssCoordinator(
        tssEngine: TssEngine,
        relayRepository: RelayRepository,
        @Named("deviceId") deviceId: String
    ): TssCoordinator {
        return TssCoordinatorFactory.create(
            tssEngine = tssEngine,
            relayRepository = relayRepository,
            deviceId = deviceId
        )
    }
}
