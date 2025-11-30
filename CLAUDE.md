# CLAUDE.md - ThreshWallet Project Guide

> **IMPORTANT**: This document is the single source of truth for this project. Always read and follow these guidelines before making any changes.

---

## Current Status

| Milestone | Status | Description |
|-----------|--------|-------------|
| **Week 1** | ✅ DONE | KeyGen Protocol + Android MVP |
| **Security** | ✅ DONE | PIN + Biometric Authentication |
| **Week 2-3** | ✅ DONE | Signing Protocol (Android) |
| **Backend v4.0** | ✅ COMPATIBLE | Production Ready Backend |
| **Week 4** | ⏳ | Bitcoin Integration |
| **Week 5** | ⏳ | End-to-End Testing |
| **Week 6-8** | ⏳ | Production Features |

### Backend Compatibility

| Backend Version | Android Version | Status |
|-----------------|-----------------|--------|
| v4.0.0-Production | v2.2.0 | ✅ Fully Compatible |
| v2.0.0-MVP | v2.1.0 | ✅ Compatible |

### What's Implemented (Week 1)

```
✅ Android MVP:
├── UI: Jetpack Compose (migrated from XML)
├── HTTP Client: Retrofit + Moshi
├── API Integration: All KeyGen endpoints
├── Local Storage: Encrypted key shares
├── Serialization Layer: V2 structured messages
└── Clean Architecture: 3-layer separation

✅ Security Features:
├── PIN Authentication (6-digit, PBKDF2 hash)
├── Biometric (Fingerprint/Face ID)
├── Brute Force Protection (5 attempts, 5 min lockout)
├── Screenshot Prevention (FLAG_SECURE)
└── Encrypted Storage (AES-256-GCM)

✅ Backend Integration (KeyGen):
├── POST /keygen/start (synchronous KeyGen)
├── GET /keygen/{sessionId}/status
└── GET /keygen/{sessionId}/share/{partyId}
```

### What's Implemented (Week 2-3)

```
✅ Signing Protocol (Android Ready):
├── Domain Models: SigningSession, Signature
├── DTOs: StartSigningRequest/Response, SignatureResponse
├── API: SigningApiService with all endpoints
├── Repository: SigningRepository + Implementation
├── UseCase: SigningUseCase (full flow)
├── UI: SigningScreen + SigningViewModel
└── Navigation: Wallet → Signing flow

✅ Signing API Endpoints:
├── POST /signing/start
├── GET /signing/{signingId}/status
├── GET /signing/{signingId}/signature
├── GET /signing/{signingId}/messages (optional)
└── POST /signing/{signingId}/message (optional)
```

### What's Next (Week 4)

```
⏳ Bitcoin/Ethereum Integration:
├── Transaction building
├── Message hashing (keccak256)
├── Testnet broadcasting
└── Balance tracking
```

---

## Project Overview

**ThreshWallet** is a Bitcoin Testnet Wallet with Threshold Signature Scheme (TSS) support. It uses multi-party computation (MPC) for enhanced security - requiring 2-of-3 parties to sign transactions.

| Property | Value |
|----------|-------|
| Package | `com.threshwallet.app` |
| Min SDK | 24 (Android 7.0) |
| Target SDK | 36 |
| Language | Kotlin 2.0.21 |
| Build System | Gradle Kotlin DSL |

---

## Project Roadmap

### Phase 1: MVP (Week 1) ✅ COMPLETED

| Component | Android | Backend |
|-----------|---------|---------|
| KeyGen Protocol | ✅ | ✅ |
| HTTP Client | ✅ Retrofit | ✅ Gin |
| Local Storage | ✅ Encrypted | Memory |
| Serialization | ✅ V2 Messages | ✅ |

### Phase 2: Signing (Week 2-3) ✅ COMPLETE

| Component | Android | Backend |
|-----------|---------|---------|
| Signing Protocol | ✅ Ready | ✅ v4.0.0 |
| 2-device signing | ✅ Ready | ✅ v4.0.0 |
| Signature output | ✅ Ready | ✅ v4.0.0 |
| Verification | ✅ Ready | ✅ v4.0.0 |

### Phase 3: Bitcoin (Week 4)

| Component | Android | Backend |
|-----------|---------|---------|
| Transaction creation | ⏳ | ⏳ |
| Broadcast to testnet | ⏳ | ⏳ |
| Balance tracking | ⏳ | ⏳ |

### Phase 4: Production (Week 6-8)

| Feature | Status |
|---------|--------|
| Database persistence | ⏳ |
| Multi-device async | ⏳ |
| Biometric auth | ⏳ |
| User authentication | ⏳ |

---

## Architecture

### Clean Architecture (3 Layers)

```
┌─────────────────────────────────────────────────────────┐
│                   PRESENTATION LAYER                     │
│  (UI: Fragments, ViewModels, Adapters, UIState)         │
│  Depends on: Domain Layer                                │
└─────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────┐
│                     DOMAIN LAYER                         │
│  (Business Logic: UseCases, Models, Repository Interfaces)│
│  Depends on: Nothing (Pure Kotlin)                       │
└─────────────────────────────────────────────────────────┘
                           │
                           ▼
┌─────────────────────────────────────────────────────────┐
│                      DATA LAYER                          │
│  (Data Access: Repositories, APIs, Database, Mappers)   │
│  Implements: Domain Repository Interfaces                │
└─────────────────────────────────────────────────────────┘
```

### Directory Structure

```
app/src/main/java/com/threshwallet/app/
├── config/                     # App configuration
│   └── AppConfig.kt           # Backend URL, TSS params, timeouts
│
├── di/                         # Dependency Injection (Hilt)
│   ├── AppModule.kt
│   ├── DatabaseModule.kt
│   ├── NetworkModule.kt
│   └── RepositoryModule.kt
│
├── data/                       # DATA LAYER
│   ├── local/
│   │   ├── database/          # Room Database
│   │   ├── dao/               # Data Access Objects
│   │   ├── entity/            # Database entities
│   │   └── keystore/          # Encrypted key storage
│   │       └── KeyStoreManager.kt
│   │
│   ├── remote/
│   │   ├── api/               # Retrofit API interfaces
│   │   │   └── tss/
│   │   │       └── KeyGenApiService.kt
│   │   └── dto/               # Data Transfer Objects
│   │       └── tss/
│   │           └── KeyGenDtos.kt
│   │
│   ├── repository/            # Repository implementations
│   │   └── tss/
│   │       └── KeyGenRepositoryImpl.kt
│   │
│   └── mapper/                # Entity/DTO/Domain mappers
│       ├── UserMappers.kt
│       └── TssMappers.kt      # NEW: SerializedMessage mappers
│
├── domain/                     # DOMAIN LAYER
│   ├── model/                 # Business models
│   │   └── tss/
│   │       ├── KeyShare.kt
│   │       ├── KeyGenSession.kt
│   │       └── SerializedMessage.kt  # NEW
│   │
│   ├── repository/            # Repository interfaces
│   │   └── tss/
│   │       └── KeyGenRepository.kt
│   │
│   └── usecase/               # Business logic
│       └── tss/
│           └── KeyGenUseCase.kt
│
├── presentation/               # PRESENTATION LAYER
│   ├── common/
│   │   └── base/
│   │       ├── BaseViewModel.kt
│   │       └── UIState.kt
│   │
│   └── features/
│       └── setup/             # TSS Setup feature
│           ├── ui/
│           │   └── SetupFragment.kt
│           └── viewmodel/
│               └── SetupViewModel.kt
│
├── util/                       # NEW: Utilities
│   └── MessageSerializer.kt   # Base64 + JSON serialization
│
├── MainActivity.kt
└── MyApp.kt                    # Hilt Application class
```

---

## Key Technologies

| Category | Technology | Version |
|----------|------------|---------|
| DI | Hilt | 2.54 |
| Network | Retrofit + OkHttp | 2.11 / 4.12 |
| JSON | Moshi (with codegen) | 1.15.1 |
| Database | Room | 2.6.1 |
| Async | Coroutines + Flow | 1.9.0 |
| UI | ViewBinding + Material3 | - |
| Navigation | Navigation Component | 2.8.5 |
| Security | EncryptedSharedPreferences | 1.1.0 |

---

## API Endpoints

### KeyGen API (`KeyGenApiService.kt`)

#### Common Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/health` | Health check |
| POST | `/keygen/start` | Start KeyGen session |
| POST | `/keygen/{sessionId}/execute` | Execute KeyGen on backend |
| GET | `/keygen/{sessionId}/status` | Get session status |
| GET | `/keygen/{sessionId}/share/{partyId}` | Get completed share |

#### V2 Endpoints (Structured Messages)

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/keygen/{sessionId}/messages?partyId=` | Poll messages (V2) |
| POST | `/keygen/{sessionId}/message` | Send message (V2) |

### Message Format (V2)

```kotlin
// SerializedMessageDto - matches Go backend
data class SerializedMessageDto(
    val round: Int,           // Protocol round number
    val from: String,         // Sender party ID
    val to: List<String>,     // Recipients
    val isBroadcast: Boolean, // Broadcast to all?
    val payload: String,      // Base64 encoded binary
    val sessionId: String,
    val timestamp: Long
)
```

---

## Serialization Layer

### Overview

Android ↔ Backend communication uses structured JSON messages with Base64-encoded binary payloads.

### Key Files

| File | Purpose |
|------|---------|
| `domain/model/tss/SerializedMessage.kt` | Domain model |
| `data/remote/dto/tss/KeyGenDtos.kt` | DTOs (SerializedMessageDto, MessagesResponseV2) |
| `data/mapper/TssMappers.kt` | DTO ↔ Domain mappers |
| `util/MessageSerializer.kt` | JSON + Base64 utilities |

### Data Flow

```
Android                              Go Backend
========                             ==========

SerializedMessage (Domain)
       │
       ▼ .toDto()
SerializedMessageDto (DTO)
       │
       ▼ Moshi JSON
HTTP Request ──────────────────────► SerializedMessage (Go struct)

HTTP Response ◄────────────────────  SerializedMessage (Go struct)
       │
       ▼ Moshi JSON
SerializedMessageDto (DTO)
       │
       ▼ .toDomain()
SerializedMessage (Domain)
```

---

## State Management

### UIState Pattern

```kotlin
sealed class UIState<out T> {
    object Idle : UIState<Nothing>()
    object Loading : UIState<Nothing>()
    data class Success<T>(val data: T) : UIState<T>()
    data class Error(val message: String) : UIState<Nothing>()
}
```

### SetupState (for TSS setup flow)

```kotlin
sealed class SetupState {
    object Idle : SetupState()
    data class HasExistingKey(val keyShare: KeyShare) : SetupState()
    data class KeyGenInProgress(val progress: Int) : SetupState()
    data class KeyGenSuccess(val keyShare: KeyShare) : SetupState()
    data class KeyGenFailed(val error: String) : SetupState()
}
```

---

## Coding Conventions

### 1. Layer Rules

- **Presentation** → Can only depend on **Domain**
- **Domain** → NO external dependencies (pure Kotlin)
- **Data** → Implements **Domain** interfaces

### 2. Naming Conventions

| Type | Convention | Example |
|------|------------|---------|
| Interface | No prefix | `UserRepository` |
| Implementation | Suffix `Impl` | `UserRepositoryImpl` |
| DTO | Suffix `Dto` or descriptive | `SerializedMessageDto` |
| Entity | Suffix `Entity` | `UserEntity` |
| UseCase | Suffix `UseCase` | `KeyGenUseCase` |
| ViewModel | Suffix `ViewModel` | `SetupViewModel` |
| Fragment | Suffix `Fragment` | `SetupFragment` |

### 3. API Versioning

- **V1**: Legacy endpoints (simple base64 strings)
- **V2**: Structured messages (SerializedMessageDto)

```kotlin
// V1 (deprecated)
suspend fun getMessages(...): Response<MessagesResponse>

// V2 (preferred)
suspend fun getMessagesV2(...): Response<MessagesResponseV2>
```

### 4. Dependency Injection

Always use **constructor injection** with Hilt:

```kotlin
@HiltViewModel
class SetupViewModel @Inject constructor(
    private val keyGenUseCase: KeyGenUseCase
) : ViewModel()
```

### 5. Error Handling

Use `Result<T>` for operations that can fail:

```kotlin
suspend fun executeKeyGen(...): Result<KeyShare>
```

---

## Build Commands

```bash
# Clean build
./gradlew clean build

# Assemble debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Check lint
./gradlew lint
```

---

## Important Files to Check Before Changes

| File | Purpose |
|------|---------|
| `AppConfig.kt` | Backend URL, TSS parameters |
| `NetworkModule.kt` | Retrofit/OkHttp setup |
| `KeyGenApiService.kt` | API endpoints (V1 + V2) |
| `KeyGenDtos.kt` | Request/Response DTOs |
| `KeyGenRepository.kt` | Repository interface |
| `KeyGenRepositoryImpl.kt` | Repository implementation |
| `KeyGenUseCase.kt` | KeyGen business logic |
| `KeyStoreManager.kt` | Encrypted key storage |
| `TssMappers.kt` | DTO ↔ Domain mappers |
| `MessageSerializer.kt` | Serialization utilities |

---

## Adding Signing Protocol (Week 2-3 Guide)

### Step 1: Domain Layer

```kotlin
// domain/model/tss/SigningSession.kt
data class SigningSession(...)

// domain/model/tss/Signature.kt
data class Signature(...)

// domain/repository/tss/SigningRepository.kt
interface SigningRepository {
    suspend fun startSigning(...): Result<SigningSession>
    suspend fun executeSigning(sessionId: String): Result<Signature>
}

// domain/usecase/tss/SigningUseCase.kt
class SigningUseCase @Inject constructor(...)
```

### Step 2: Data Layer

```kotlin
// data/remote/dto/tss/SigningDtos.kt
data class StartSigningRequest(...)
data class SignatureResponse(...)

// data/remote/api/tss/SigningApiService.kt
interface SigningApiService {
    @POST("/signing/start")
    suspend fun startSigning(...)

    @POST("/signing/{sessionId}/execute")
    suspend fun executeSigning(...)
}

// data/repository/tss/SigningRepositoryImpl.kt
class SigningRepositoryImpl @Inject constructor(...)
```

### Step 3: DI Bindings

```kotlin
// di/NetworkModule.kt
@Provides
fun provideSigningApiService(retrofit: Retrofit): SigningApiService

// di/RepositoryModule.kt
@Binds
fun bindSigningRepository(impl: SigningRepositoryImpl): SigningRepository
```

### Step 4: Presentation Layer

```kotlin
// presentation/features/signing/viewmodel/SigningViewModel.kt
@HiltViewModel
class SigningViewModel @Inject constructor(...)

// presentation/features/signing/ui/SigningFragment.kt
@AndroidEntryPoint
class SigningFragment : Fragment()
```

---

## Testing

### Run All Tests
```bash
./gradlew testDebugUnitTest
```

### Test Files Location
- Unit tests: `app/src/test/`
- Serialization tests: `app/src/test/.../serialization/SerializationTest.kt`
- Instrumented tests: `app/src/androidTest/`

---

## Troubleshooting

| Error | Cause | Solution |
|-------|-------|----------|
| `Connection refused` | Backend not running | Start backend server |
| `Timeout` | Wrong backend URL | Check `AppConfig.BACKEND_URL` |
| `Hilt injection failed` | Missing annotation | Add `@Inject`, `@HiltViewModel`, etc. |
| `JSON parse error` | DTO mismatch | Check field names match backend |
| `Base64 decode error` | Invalid payload | Check MessageSerializer |

---

## Backend Integration

### Running Backend (Go)

```bash
cd ~/tss-wallet/backend
./tss-backend
# Server runs on :8080
```

### Android Emulator Connection

```kotlin
// For emulator → host machine
const val BACKEND_URL = "http://10.0.2.2:8080"
```

### Real Device Connection

```kotlin
// Use actual machine IP
const val BACKEND_URL = "http://192.168.1.100:8080"
```

---

## Documentation Files

| File | Purpose |
|------|---------|
| `CLAUDE.md` | Main project guide (this file) |
| `.claude/docs/ARCHITECTURE.md` | Detailed architecture |
| `.claude/docs/TSS_IMPLEMENTATION.md` | TSS protocol details |
| `.claude/docs/SECURITY_IMPLEMENTATION.md` | **PIN + Biometric security guide** |
| `.claude/docs/CODING_RULES.md` | Coding standards |
| `.claude/docs/API_REFERENCE.md` | Full API documentation |
| `.claude/docs/FILE_MAP.md` | Quick file reference |
| `.claude/docs/ROADMAP.md` | Detailed project roadmap |
| `.claude/docs/PRODUCTION_ROADMAP.md` | **MVP to Production migration guide** |

---

## Version History

| Version | Date | Changes |
|---------|------|---------|
| 1.0.0 | 2024-11 | Initial MVP with KeyGen flow |
| 1.1.0 | 2024-11 | Added Serialization Layer (V2 messages) |
| 1.2.0 | 2024-11 | Added PIN + Biometric Security |
| 2.0.0 | 2024-11-30 | Signing Protocol (Week 2-3) - Android complete |
| 2.1.0 | 2024-11-30 | Added Keccak256 hashing, Verify UI, timeout fixes |
| 2.2.0 | 2024-11-30 | **Backend v4.0.0 compatibility**: Multi-network support, status mapping fixes, SignatureResponse updates |

---

## Backend v4.0.0 Compatibility Notes

### Status Mapping (SigningRepositoryImpl.kt)
```kotlin
// Backend v4.0 uses "initialized" instead of "created"
"created", "initialized" -> SigningStatus.CREATED
"completed", "success", "ready" -> SigningStatus.COMPLETED
```

### Supported Networks (AppConfig.kt)
```kotlin
// Backend v4.0 supports:
- Sepolia (Chain ID: 11155111) - Primary testnet
- Goerli (Chain ID: 5) - Deprecated testnet
- Mainnet (Chain ID: 1) - Production
```

### SignatureResponse Updates
- Added `signature` field (combined r+s+v from backend)
- `messageHash` is optional (may not always be returned)
- `toHex()` uses backend's combined signature if available

---

**Last Updated**: November 30, 2024
**Compatible Backend Version**: v4.0.0-Production
