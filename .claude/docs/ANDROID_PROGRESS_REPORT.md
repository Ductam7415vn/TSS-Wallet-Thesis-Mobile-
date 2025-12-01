# Android Client - Progress Report for Backend Team

> **Report Date:** December 1, 2024
> **Branch:** `feature/phase3-true-mpc`
> **Status:** Phase 3 Integration Ready - **API ALIGNED WITH BACKEND**

---

## Executive Summary

Android client đã hoàn thành **foundation layer** cho True MPC Architecture và đã **sync API với Backend Relay Server specification**. Tất cả endpoints, WebSocket messages, và E2E encryption đã được cập nhật để match với Backend.

### Completion Status

| Phase | Component | Status | Notes |
|-------|-----------|--------|-------|
| Phase 0 | Gomobile Setup | ✅ Complete | Go module skeleton ready |
| Phase 1 | Relay Communication | ✅ Complete | API + WebSocket client |
| Phase 2 | TSS Engine Abstraction | ✅ Complete | Supports MVP + Production |
| Phase 2 | E2E Encryption | ✅ **UPGRADED** | X25519 + ChaCha20-Poly1305 |
| Phase 2 | Android Keystore | ✅ Complete | Hardware-backed key storage |
| Phase 3 | API Alignment | ✅ **COMPLETE** | Matches Backend spec |
| Phase 3 | Gomobile Integration | ⏳ Pending | Waiting for .aar build |

---

## What's Been Updated (December 1, 2024)

### 1. API Endpoints - NOW MATCHING BACKEND

| Endpoint | Old Android | New Android (Matches Backend) |
|----------|-------------|-------------------------------|
| Send Message | `POST /relay/send` | `POST /relay/message` ✅ |
| Ack Message | `POST /relay/messages/{id}/ack` | `POST /relay/ack` with body ✅ |
| Get Public Key | `GET /relay/device/{id}/publicKey` | `GET /relay/device/{id}/publickey` ✅ |

### 2. WebSocket Messages - NOW MATCHING BACKEND

| Message | Old Android | New Android (Matches Backend) |
|---------|-------------|-------------------------------|
| Auth Response | `auth_response` | `auth_result` ✅ |
| Auth Token | `authToken` field | `token` field ✅ |

### 3. E2E Encryption - NOW PRODUCTION READY

| Component | Old (MVP) | New (Production) |
|-----------|-----------|------------------|
| Key Exchange | Simulated SHA256 | **X25519 ECDH** ✅ |
| Encryption | AES-256-GCM | **ChaCha20-Poly1305** ✅ |
| Key Derivation | Simple hash | **HKDF-SHA256** ✅ |

---

## Architecture

### TSS Engine Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    TssCoordinator                            │
│         (Orchestrates MPC sessions)                          │
│                                                              │
│   Modes:                                                     │
│   ├── SERVER_SIDE  → Uses existing backend (MVP)            │
│   ├── CLIENT_SIDE  → Uses Gomobile engine (Production)      │
│   └── HYBRID       → Client-first with server fallback      │
└─────────────────────────────────────────────────────────────┘
                           │
          ┌────────────────┼────────────────┐
          ▼                ▼                ▼
┌─────────────────┐ ┌─────────────────┐ ┌─────────────────┐
│ServerSideTssEngine│ │GomobileTssEngine│ │ HybridTssEngine │
│                 │ │   (Placeholder)  │ │                 │
│ Delegates to    │ │                  │ │ Tries client,   │
│ existing API    │ │ Ready for .aar   │ │ falls back to   │
│                 │ │ integration      │ │ server          │
└─────────────────┘ └─────────────────┘ └─────────────────┘
```

### E2E Crypto Architecture (NEW)

```
┌─────────────────────────────────────────────────────────────┐
│                    E2ECryptoFactory                          │
│         (Auto-selects best implementation)                   │
└─────────────────────────────────────────────────────────────┘
                           │
          ┌────────────────┴────────────────┐
          ▼                                 ▼
┌─────────────────────────┐    ┌─────────────────────────┐
│  X25519ChaChaE2ECrypto  │    │    AesGcmE2ECrypto      │
│    (Production) ✅       │    │      (Fallback)         │
│                         │    │                         │
│ • X25519 ECDH           │    │ • SHA256 key deriv      │
│ • ChaCha20-Poly1305     │    │ • AES-256-GCM           │
│ • HKDF-SHA256           │    │ • Simple nonce          │
└─────────────────────────┘    └─────────────────────────┘
```

---

## Files Created/Modified

```
app/src/main/java/com/threshwallet/app/
├── tss/
│   ├── coordinator/
│   │   └── TssCoordinator.kt          # MPC session orchestration
│   ├── crypto/
│   │   ├── E2ECrypto.kt               # ✅ X25519 + ChaCha20-Poly1305 added
│   │   └── E2EKeyStoreManager.kt      # Android Keystore integration
│   ├── engine/
│   │   ├── TssEngine.kt               # Unified TSS interface
│   │   ├── ServerSideTssEngine.kt     # MVP adapter
│   │   ├── GomobileTssEngine.kt       # Placeholder for Gomobile
│   │   └── HybridTssEngine.kt         # Transitional mode
│   ├── models/
│   │   ├── TssModels.kt               # KeyGenConfig, SigningConfig
│   │   └── RelayModels.kt             # ✅ Updated: RelayPublicKeyResponse, RelayAckRequest
│   └── relay/
│       ├── RelayApiService.kt         # ✅ Updated: Endpoints match Backend
│       ├── RelayWebSocketClient.kt    # ✅ Updated: auth_result, token field
│       └── RelayRepository.kt         # ✅ Updated: New ack format
├── domain/usecase/tss/
│   ├── UnifiedKeyGenUseCase.kt        # Supports MVP + Production modes
│   └── UnifiedSigningUseCase.kt       # Supports MVP + Production modes
└── di/
    └── TssModule.kt                   # Hilt DI for all TSS components

tss-mobile/                            # Go module for Gomobile
├── go.mod
├── Makefile
├── README.md
└── tsslib/
    └── tsslib.go                      # API skeleton
```

---

## API Contract (ALIGNED WITH BACKEND)

### Relay API Endpoints

```
┌─────────────────────────────────────────────────────────────┐
│                    RELAY API ENDPOINTS                       │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  POST /relay/register                                        │
│  ────────────────────                                        │
│  Request:                                                    │
│  {                                                           │
│    "deviceId": "device_abc123",                              │
│    "publicKey": "base64-X25519-public-key",                  │
│    "pushToken": "fcm-token-optional"                         │
│  }                                                           │
│  Response:                                                   │
│  {                                                           │
│    "success": true,                                          │
│    "deviceId": "device_abc123",                              │
│    "expiresAt": 1701388800                                   │
│  }                                                           │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  POST /relay/session                                         │
│  ────────────────────                                        │
│  Request:                                                    │
│  {                                                           │
│    "sessionId": "keygen_uuid",                               │
│    "parties": ["device1", "device2", "server"],              │
│    "type": "keygen" | "signing",                             │
│    "threshold": 2                                            │
│  }                                                           │
│  Response:                                                   │
│  {                                                           │
│    "sessionId": "keygen_uuid",                               │
│    "status": "created"                                       │
│  }                                                           │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  POST /relay/message  ✅ UPDATED                             │
│  ─────────────────────                                       │
│  Request:                                                    │
│  {                                                           │
│    "sessionId": "keygen_uuid",                               │
│    "from": "device1",                                        │
│    "to": ["device2"],                                        │
│    "payload": "base64-ChaCha20-encrypted-data",              │
│    "round": 1,                                               │
│    "isBroadcast": false                                      │
│  }                                                           │
│  Response:                                                   │
│  {                                                           │
│    "messageId": "msg_uuid",                                  │
│    "status": "delivered" | "queued"                          │
│  }                                                           │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  GET /relay/messages?deviceId=xxx&sessionId=xxx              │
│  ───────────────────────────────────────────────             │
│  Response:                                                   │
│  {                                                           │
│    "messages": [...]                                         │
│  }                                                           │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  POST /relay/ack  ✅ UPDATED                                 │
│  ────────────────                                            │
│  Request:                                                    │
│  {                                                           │
│    "messageId": "msg_uuid",                                  │
│    "deviceId": "device1"                                     │
│  }                                                           │
│  Response:                                                   │
│  {                                                           │
│    "success": true                                           │
│  }                                                           │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  GET /relay/device/{deviceId}/publickey  ✅ UPDATED          │
│  ───────────────────────────────────────────                 │
│  Response:                                                   │
│  {                                                           │
│    "deviceId": "device1",                                    │
│    "publicKey": "base64-X25519-public-key"                   │
│  }                                                           │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

### WebSocket Protocol (ALIGNED WITH BACKEND)

```
WebSocket URL: wss://{host}/relay/ws?deviceId={deviceId}&token={jwt}

┌─────────────────────────────────────────────────────────────┐
│                    WEBSOCKET MESSAGES                        │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Client → Server: Authentication  ✅ UPDATED                 │
│  {                                                           │
│    "type": "auth",                                           │
│    "deviceId": "device1",                                    │
│    "token": "jwt-token"     // Changed from authToken        │
│  }                                                           │
│                                                              │
│  Server → Client: Auth Response  ✅ UPDATED                  │
│  {                                                           │
│    "type": "auth_result",   // Changed from auth_response    │
│    "success": true                                           │
│  }                                                           │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Client → Server: Subscribe                                  │
│  { "type": "subscribe", "sessionId": "..." }                 │
│                                                              │
│  Client → Server: Unsubscribe                                │
│  { "type": "unsubscribe", "sessionId": "..." }               │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Server → Client: Message                                    │
│  { "type": "message", "sessionId": "...", ... }              │
│                                                              │
│  Server → Client: Session Event                              │
│  { "type": "session_event", "event": "party_joined", ... }   │
│                                                              │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Client → Server: Acknowledge                                │
│  { "type": "ack", "messageId": "..." }                       │
│                                                              │
│  Both: Ping/Pong                                             │
│  { "type": "ping" } / { "type": "pong" }                     │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

---

## E2E Encryption (PRODUCTION IMPLEMENTATION)

### Algorithm Details

```
┌─────────────────────────────────────────────────────────────┐
│                 E2E ENCRYPTION FLOW                          │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  1. Key Generation (X25519)                                  │
│     ─────────────────────────                                │
│     • 32-byte private key (random)                          │
│     • 32-byte public key (computed)                         │
│     • Uses BouncyCastle X25519KeyPairGenerator              │
│                                                              │
│  2. Key Exchange (X25519 ECDH)                               │
│     ───────────────────────────                              │
│     • Input: my_private_key, peer_public_key                │
│     • Output: 32-byte shared_secret                         │
│     • Uses X25519Agreement                                  │
│                                                              │
│  3. Key Derivation (HKDF-SHA256)                             │
│     ───────────────────────────────                          │
│     • Input: shared_secret, "e2e-encryption"                │
│     • Output: 32-byte encryption_key                        │
│                                                              │
│  4. Encryption (ChaCha20-Poly1305)                           │
│     ─────────────────────────────────                        │
│     • 12-byte random nonce                                  │
│     • ChaCha20 stream cipher                                │
│     • Poly1305 MAC (16-byte tag)                            │
│                                                              │
│  Message Format:                                             │
│  [nonce: 12 bytes][ciphertext][tag: 16 bytes]               │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

### Code Usage

```kotlin
// E2ECryptoFactory auto-selects best implementation
val crypto = E2ECryptoFactory.getInstance()

// Generate key pair (X25519)
val keyPair = crypto.generateKeyPair()
// keyPair.publicKey = 32 bytes (register with relay)

// Compute shared secret (X25519 ECDH + HKDF)
val sharedSecret = crypto.computeSharedSecret(
    myPrivateKey,
    peerPublicKey
)

// Encrypt message (ChaCha20-Poly1305)
val ciphertext = crypto.encrypt(sharedSecret, plaintext)

// Decrypt message
val plaintext = crypto.decrypt(sharedSecret, ciphertext)
```

---

## Current Mode: SERVER_SIDE (MVP Compatible)

Android hiện đang chạy ở **SERVER_SIDE mode**, có nghĩa là:

- ✅ Tương thích hoàn toàn với backend hiện tại
- ✅ Không cần thay đổi gì ở backend để chạy
- ✅ Tất cả existing features vẫn hoạt động
- ✅ E2E crypto ready for production

Khi Backend Relay Server ready:
1. Backend implement Relay endpoints (ĐÃ ALIGNED)
2. Android chuyển sang `CLIENT_SIDE` hoặc `HYBRID` mode
3. TSS computation chuyển sang on-device

---

## Summary for Backend Team

### ✅ Android is Ready For:

1. **Relay Communication** - API client + WebSocket client (ALIGNED)
2. **E2E Encryption** - X25519 + ChaCha20-Poly1305 (PRODUCTION READY)
3. **Mode Switching** - Can switch between SERVER_SIDE/CLIENT_SIDE/HYBRID
4. **Backward Compatible** - Current MVP still works with existing backend

### ✅ API Alignment Complete:

| Component | Status |
|-----------|--------|
| Endpoints paths | ✅ Aligned |
| Request/Response bodies | ✅ Aligned |
| WebSocket message types | ✅ Aligned |
| E2E encryption algorithm | ✅ Aligned |

### ⏳ Waiting For:

1. **Backend Relay Server** - Deploy endpoints
2. **Gomobile .aar** - Build tss-lib as Android library

### 🎯 Next Integration Steps:

1. Backend deploys Relay endpoints
2. Android tests with `HYBRID` mode
3. Build Gomobile .aar with tss-lib
4. Android switches to `CLIENT_SIDE` mode
5. Full E2E testing

---

**Questions? Contact Android team.**

**Last Updated:** December 1, 2024 (API Alignment Complete)
