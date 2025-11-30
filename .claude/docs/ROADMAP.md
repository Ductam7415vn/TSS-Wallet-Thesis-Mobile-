# ThreshWallet Project Roadmap

## Overview

ThreshWallet là ứng dụng Bitcoin Testnet Wallet sử dụng Threshold Signature Scheme (TSS) với kiến trúc 2-of-3 multi-party computation.

---

## Phase 1: Foundation (Week 1) ✅ COMPLETED

### Backend (Go)
- [x] TSS library integration (tss-lib)
- [x] REST API endpoints cho KeyGen
- [x] Session management
- [x] Message routing giữa các parties
- [x] In-memory storage cho development

### Android Client
- [x] Project setup với Clean Architecture
- [x] Hilt Dependency Injection
- [x] Retrofit + Moshi networking
- [x] UI với Fragments + ViewBinding
- [x] StateFlow state management
- [x] EncryptedSharedPreferences cho secure storage

### Deliverables
- [x] Health check connectivity
- [x] Start KeyGen session
- [x] Execute KeyGen (backend simulation)
- [x] Get session status
- [x] Get/Save key shares locally
- [x] Basic error handling

---

## Phase 2: Serialization Layer (Week 1.5) ✅ COMPLETED

### Structured Message Format
- [x] SerializedMessage domain model
- [x] SerializedMessageDto for API
- [x] V2 API endpoints với structured messages
- [x] DTO ↔ Domain mappers
- [x] MessageSerializer utility
- [x] Unit tests cho serialization

### API Versioning
- [x] V1 endpoints (legacy, deprecated)
- [x] V2 endpoints (structured messages)
- [x] Backward compatibility maintained

---

## Phase 3: Signing Protocol (Week 2-3) 🔜 NEXT

### Backend Tasks
- [ ] Signing session management
- [ ] Multi-round message routing (4+ rounds)
- [ ] Partial signature aggregation
- [ ] Error handling cho signing failures

### Android Tasks

#### Domain Layer
```
domain/
├── model/tss/
│   ├── SigningSession.kt      # Signing session state
│   ├── SigningRequest.kt      # Transaction to sign
│   └── SigningResult.kt       # Signature output
├── repository/tss/
│   └── SigningRepository.kt   # Signing interface
└── usecase/tss/
    ├── StartSigningUseCase.kt
    ├── ProcessSigningRoundUseCase.kt
    └── GetSignatureUseCase.kt
```

#### Data Layer
```
data/
├── remote/
│   ├── api/tss/
│   │   └── SigningApiService.kt
│   └── dto/tss/
│       └── SigningDtos.kt
└── repository/tss/
    └── SigningRepositoryImpl.kt
```

#### Presentation Layer
```
presentation/
└── signing/
    ├── SigningFragment.kt
    ├── SigningViewModel.kt
    └── SigningState.kt
```

### API Endpoints
```kotlin
interface SigningApiService {
    @POST("/signing/start")
    suspend fun startSigning(@Body request: StartSigningRequest): Response<StartSigningResponse>

    @GET("/signing/{sessionId}/messages")
    suspend fun getSigningMessages(
        @Path("sessionId") sessionId: String,
        @Query("partyId") partyId: String
    ): Response<MessagesResponseV2>

    @POST("/signing/{sessionId}/message")
    suspend fun sendSigningMessage(
        @Path("sessionId") sessionId: String,
        @Body request: SendMessageRequest
    ): Response<ReceiveMessageResponse>

    @GET("/signing/{sessionId}/signature")
    suspend fun getSignature(@Path("sessionId") sessionId: String): Response<SignatureResponse>
}
```

### Deliverables
- [ ] Start signing session với transaction data
- [ ] Multi-round message exchange (4+ rounds)
- [ ] Signature generation và verification
- [ ] Error handling và retry logic
- [ ] UI progress indicator

---

## Phase 4: Bitcoin Integration (Week 4-5)

### Backend Tasks
- [ ] Bitcoin Testnet RPC integration
- [ ] UTXO management
- [ ] Transaction building
- [ ] Fee estimation
- [ ] Transaction broadcasting

### Android Tasks

#### Domain Layer
```
domain/
├── model/bitcoin/
│   ├── Wallet.kt
│   ├── Transaction.kt
│   ├── UTXO.kt
│   └── Address.kt
├── repository/bitcoin/
│   └── BitcoinRepository.kt
└── usecase/bitcoin/
    ├── GetBalanceUseCase.kt
    ├── CreateTransactionUseCase.kt
    ├── SendTransactionUseCase.kt
    └── GetTransactionHistoryUseCase.kt
```

#### Data Layer
```
data/
├── remote/
│   ├── api/bitcoin/
│   │   └── BitcoinApiService.kt
│   └── dto/bitcoin/
│       └── BitcoinDtos.kt
└── repository/bitcoin/
    └── BitcoinRepositoryImpl.kt
```

### Deliverables
- [ ] Generate Testnet address từ TSS public key
- [ ] Display balance
- [ ] Build unsigned transaction
- [ ] Sign với TSS
- [ ] Broadcast to Testnet
- [ ] Transaction history

---

## Phase 5: Device Management (Week 6)

### Features
- [ ] Device registration và pairing
- [ ] QR code scanning cho device linking
- [ ] Device list management
- [ ] Remove device flow
- [ ] Push notifications cho signing requests

### Components
```
domain/
├── model/device/
│   ├── Device.kt
│   └── DevicePairing.kt
├── repository/device/
│   └── DeviceRepository.kt
└── usecase/device/
    ├── RegisterDeviceUseCase.kt
    ├── PairDeviceUseCase.kt
    └── RemoveDeviceUseCase.kt
```

---

## Phase 6: Security Hardening (Week 7)

### Android Security
- [ ] Biometric authentication
- [ ] PIN/Password protection
- [ ] App lock timeout
- [ ] Screenshot prevention
- [ ] Root detection
- [ ] SSL pinning
- [ ] ProGuard/R8 obfuscation

### Key Management
- [ ] Secure key backup
- [ ] Key recovery flow
- [ ] Key rotation support

---

## Phase 7: Production Ready (Week 8)

### Testing
- [ ] Unit tests (80%+ coverage)
- [ ] Integration tests
- [ ] UI tests với Espresso
- [ ] Security audit

### Infrastructure
- [ ] Production API endpoints
- [ ] Error tracking (Sentry/Firebase Crashlytics)
- [ ] Analytics
- [ ] CI/CD pipeline

### Documentation
- [ ] User documentation
- [ ] API documentation
- [ ] Architecture decision records

---

## Technical Stack

### Backend (Go)
- Go 1.21+
- tss-lib for TSS operations
- Gin/Chi for HTTP server
- PostgreSQL/Redis for production

### Android
- Kotlin 1.9+
- Android SDK 24-34
- Jetpack components
- Hilt DI
- Retrofit + Moshi
- Coroutines + Flow
- ViewBinding

---

## Current Status Summary

| Phase | Status | Completion |
|-------|--------|------------|
| Foundation | ✅ Complete | 100% |
| Serialization | ✅ Complete | 100% |
| Signing | 🔜 Next | 0% |
| Bitcoin | ⏳ Planned | 0% |
| Device Management | ⏳ Planned | 0% |
| Security | ⏳ Planned | 0% |
| Production | ⏳ Planned | 0% |

---

## Quick Start for Contributors

### Prerequisites
```bash
# Backend
go version  # 1.21+
# Android
Android Studio Hedgehog+
JDK 17
```

### Running the Project
```bash
# Backend
cd backend && go run main.go

# Android
./gradlew assembleDebug
```

### Testing
```bash
# Android unit tests
./gradlew testDebugUnitTest

# Android connected tests
./gradlew connectedDebugAndroidTest
```

---

## Notes

1. **V1 vs V2 APIs**: V1 endpoints sử dụng simple base64 strings, V2 sử dụng structured SerializedMessageDto. Ưu tiên V2 cho code mới.

2. **Error Handling**: Luôn sử dụng Result<T> pattern và xử lý errors gracefully.

3. **State Management**: Sử dụng StateFlow với UIState<T> sealed class cho UI states.

4. **Security**: Key shares được encrypt với AES-256-GCM trong EncryptedSharedPreferences.
