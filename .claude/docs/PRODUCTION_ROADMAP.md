# Production Roadmap: MVP to True MPC

> **Document Version:** 2.0.0
> **Last Updated:** December 1, 2024
> **Status:** In Development
> **Branch:** `feature/phase3-true-mpc`

---

## Table of Contents

1. [Honest Status Assessment](#honest-status-assessment)
2. [What We Have vs What We Need](#what-we-have-vs-what-we-need)
3. [Architecture Comparison](#architecture-comparison)
4. [Phase 0: MVP Enhancement](#phase-0-mvp-enhancement)
5. [Phase 1: Gomobile TSS Library](#phase-1-gomobile-tss-library)
6. [Phase 2: Backend Relay Server](#phase-2-backend-relay-server)
7. [Phase 3: Android True MPC Integration](#phase-3-android-true-mpc-integration)
8. [Phase 4: Multi-Device UX](#phase-4-multi-device-ux)
9. [Phase 5: Security Hardening](#phase-5-security-hardening)
10. [Phase 6: Production Deployment](#phase-6-production-deployment)
11. [Appendix](#appendix)

---

## Honest Status Assessment

### Current Reality (December 1, 2024)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                        HONEST PROJECT STATUS                             │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  WHAT WE HAVE (MVP):                                                     │
│  ════════════════════                                                    │
│  ✅ Android UI/UX (Jetpack Compose)                          DONE       │
│  ✅ API Client (Retrofit + Moshi)                            DONE       │
│  ✅ Security (PIN + Biometric + Encrypted Storage)           DONE       │
│  ✅ KeyGen Flow (server-side)                                DONE       │
│  ✅ Signing Flow (server-side)                               DONE       │
│  ✅ Ethereum Integration (Sepolia testnet)                   DONE       │
│  ✅ Clean Architecture (3-layer)                             DONE       │
│                                                                          │
│  WHAT WE DON'T HAVE (Production):                                        │
│  ═══════════════════════════════                                         │
│  ❌ Gomobile TSS Library (.aar)                              NOT STARTED│
│  ❌ Backend Relay Server                                     NOT STARTED│
│  ❌ True Multi-Device MPC                                    NOT STARTED│
│  ❌ Device Pairing UX                                        NOT STARTED│
│  ❌ E2E Encryption (code exists, NOT TESTED)                 30%        │
│  ❌ Production Security Audit                                NOT STARTED│
│                                                                          │
│  ═══════════════════════════════════════════════════════════════════    │
│                                                                          │
│  📊 Overall Production Readiness: ~35%                                   │
│                                                                          │
│  ⚠️  CRITICAL UNDERSTANDING:                                            │
│  ───────────────────────────                                             │
│  Current MVP is NOT true MPC!                                            │
│  • Backend runs ALL TSS computation                                      │
│  • Backend sees ALL private key shares                                   │
│  • Devices are just UI clients, not MPC participants                     │
│  • This is a DEMO, not a secure wallet                                   │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### Production Readiness by Component

| Component | MVP Status | Production Need | Gap |
|-----------|------------|-----------------|-----|
| **Android UI** | 95% | 95% | None |
| **API Client** | 95% | 60% (relay) | Rewrite for relay |
| **Local Storage** | 90% | 90% | Minor |
| **TSS Computation** | 0% (server) | 100% (client) | **Full implementation** |
| **Relay Communication** | 30% | 100% | **Significant** |
| **Multi-Device** | 0% | 100% | **Full implementation** |
| **E2E Encryption** | 30% | 100% | Testing + Integration |
| **Security Audit** | 0% | 100% | **Full audit** |

---

## What We Have vs What We Need

### MVP Architecture (Current - INSECURE)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         MVP ARCHITECTURE                                 │
│                    (What we have - NOT production ready)                 │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│   ┌─────────────────┐                    ┌─────────────────────────┐    │
│   │  Android App    │                    │      Go Backend         │    │
│   │                 │                    │                         │    │
│   │  • UI only      │     HTTP/REST      │  • Runs ALL TSS logic   │    │
│   │  • No crypto    │◄──────────────────►│  • Generates ALL shares │    │
│   │  • Downloads    │                    │  • Signs for ALL parties│    │
│   │    share        │                    │  • Stores in memory     │    │
│   │                 │                    │                         │    │
│   └─────────────────┘                    └─────────────────────────┘    │
│                                                                          │
│   ⚠️ SECURITY PROBLEM:                                                  │
│   ───────────────────                                                    │
│   Backend operator can steal ALL funds because they see all shares!     │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### Production Architecture (Target - SECURE)

```
┌─────────────────────────────────────────────────────────────────────────┐
│                      PRODUCTION ARCHITECTURE                             │
│                      (What we need to build)                             │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│   ┌─────────────────┐                    ┌─────────────────────────┐    │
│   │  Android App 1  │                    │   Relay Server (Go)     │    │
│   │                 │                    │                         │    │
│   │  • TSS Engine   │                    │  • Message routing ONLY │    │
│   │    (Gomobile)   │    Encrypted       │  • NO crypto logic      │    │
│   │  • Local KeyGen │◄───Messages───────►│  • NO share access      │    │
│   │  • Local Sign   │    Only            │  • WebSocket + REST     │    │
│   │  • E2E Crypto   │                    │  • Redis/PostgreSQL     │    │
│   │                 │                    │                         │    │
│   └─────────────────┘                    └─────────────────────────┘    │
│           │                                          │                   │
│           │                                          │                   │
│           │              Encrypted                   │                   │
│           └──────────────Messages────────────────────┘                   │
│                              │                                           │
│                              ▼                                           │
│   ┌─────────────────┐                    ┌─────────────────────────┐    │
│   │  Android App 2  │                    │  Android App 3 (Backup) │    │
│   │  (Same as App1) │                    │  (Same as App1)         │    │
│   └─────────────────┘                    └─────────────────────────┘    │
│                                                                          │
│   ✅ SECURITY:                                                          │
│   ────────────                                                           │
│   • Server CANNOT see shares (E2E encrypted)                            │
│   • Each device computes its own share locally                          │
│   • Need 2-of-3 devices to sign (true threshold)                        │
│   • Compromise 1 device ≠ lose funds                                    │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Architecture Comparison

### Data Flow: KeyGen

```
┌─────────────────────────────────────────────────────────────────────────┐
│  MVP (Current)                     │  Production (Target)               │
├────────────────────────────────────┼────────────────────────────────────┤
│                                    │                                    │
│  Android          Backend          │  Device1    Relay    Device2       │
│     │                │             │     │         │         │          │
│     │  POST /start   │             │     │  Create │         │          │
│     │───────────────►│             │     │ Session │         │          │
│     │                │             │     │────────►│         │          │
│     │         ┌──────┴──────┐      │     │         │◄────────│          │
│     │         │ Run KeyGen  │      │     │         │  Join   │          │
│     │         │ for ALL 3   │      │     │         │         │          │
│     │         │ parties     │      │     │ Round 1 │         │          │
│     │         │ internally  │      │     │◄───────►│◄───────►│          │
│     │         └──────┬──────┘      │     │         │         │          │
│     │                │             │     │ Round 2 │         │          │
│     │  GET /share    │             │     │◄───────►│◄───────►│          │
│     │───────────────►│             │     │   ...   │   ...   │          │
│     │                │             │     │         │         │          │
│     │  {shareData}   │             │     │ Share1  │  Share2 │          │
│     │◄───────────────│             │     │ (local) │ (local) │          │
│     │                │             │     │         │         │          │
│     ▼                ▼             │     ▼         ▼         ▼          │
│                                    │                                    │
│  ⚠️ Server has ALL shares!        │  ✅ Each device has ONLY its share │
│                                    │                                    │
└────────────────────────────────────┴────────────────────────────────────┘
```

---

## Phase 0: MVP Enhancement

> **Goal:** Make MVP testable with multiple devices (still server-side TSS)
> **Duration:** 1 week
> **Prerequisites:** None

### Why This Phase?

Before building true MPC, we need to test the multi-device UX flow with the existing MVP backend.

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 0: MVP ENHANCEMENT                                                │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 0.1: Device Selection UI                                        │
│    ├── Create DeviceSelectionScreen.kt                                  │
│    ├── Store selected partyId in SharedPreferences                      │
│    ├── Show on first launch only                                        │
│    ├── Allow changing in Settings                                       │
│    └── Test: 2 emulators with different party IDs                       │
│                                                                          │
│  □ Task 0.2: Session Sharing                                            │
│    ├── Generate QR code for sessionId after KeyGen start                │
│    ├── Add QR scanner to join existing session                          │
│    ├── Manual sessionId input as fallback                               │
│    └── Test: Device1 creates, Device2 joins via QR                      │
│                                                                          │
│  □ Task 0.3: Multi-Device KeyGen Flow                                   │
│    ├── Device1: POST /keygen/start → get sessionId                      │
│    ├── Device1: Share sessionId via QR                                  │
│    ├── Device2: Scan QR, join session                                   │
│    ├── Both: Poll /keygen/{id}/status until complete                    │
│    ├── Both: GET /keygen/{id}/share/{partyId}                           │
│    └── Verify: Both have same publicKey, different shareData            │
│                                                                          │
│  □ Task 0.4: Multi-Device Signing Flow                                  │
│    ├── Device1: Create signing request                                  │
│    ├── Device1: Share signingId via QR/push                             │
│    ├── Device2: Approve signing (or auto for MVP)                       │
│    ├── Both: Poll for signature                                         │
│    └── Verify: Valid ECDSA signature                                    │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ Device selection on first launch                                     │
│  ✓ QR code session sharing                                              │
│  ✓ Multi-device KeyGen (server-side)                                    │
│  ✓ Multi-device Signing (server-side)                                   │
│  ✓ Documentation: How to test with 2 emulators                          │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### Files to Create/Modify

| File | Action | Description |
|------|--------|-------------|
| `DeviceSelectionScreen.kt` | Create | Party ID selection UI |
| `DeviceSelectionViewModel.kt` | Create | Handle device selection |
| `QrCodeScreen.kt` | Create | Display/scan QR codes |
| `SessionSharingUseCase.kt` | Create | Generate/parse session QR |
| `AppConfig.kt` | Modify | Make partyId configurable |
| `ThreshWalletNavHost.kt` | Modify | Add device selection route |
| `SetupScreen.kt` | Modify | Add "Join Session" option |

---

## Phase 1: Gomobile TSS Library

> **Goal:** Build tss-lib as Android .aar library
> **Duration:** 2-3 weeks
> **Prerequisites:** Go 1.21+, Android NDK, Gomobile

### Why This Is Hard

```
┌─────────────────────────────────────────────────────────────────────────┐
│  GOMOBILE CHALLENGES                                                     │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  1. Type Restrictions                                                    │
│     ─────────────────                                                    │
│     Gomobile only supports basic types:                                  │
│     ✅ int, int64, float64, string, bool, []byte                        │
│     ❌ maps, channels, interfaces, generics                             │
│     ❌ function pointers, complex structs                               │
│                                                                          │
│     → Need wrapper layer to convert tss-lib types                        │
│                                                                          │
│  2. tss-lib Complexity                                                   │
│     ────────────────────                                                 │
│     • Uses Go channels for message passing                              │
│     • Complex internal state machine                                     │
│     • Large dependency tree (crypto libs)                               │
│                                                                          │
│     → Need to wrap in simpler API                                        │
│                                                                          │
│  3. Build Size                                                           │
│     ──────────                                                           │
│     • Full tss-lib ≈ 15-20MB per architecture                           │
│     • 4 architectures = 60-80MB total                                   │
│                                                                          │
│     → May need ABI splits or dynamic loading                             │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 1: GOMOBILE TSS LIBRARY                                           │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 1.1: Environment Setup                                          │
│    ├── Install Go 1.21+                                                 │
│    ├── Install Android NDK 25.x                                         │
│    ├── Install gomobile: go install golang.org/x/mobile/cmd/gomobile   │
│    ├── Run: gomobile init                                               │
│    ├── Verify: Build hello world .aar                                   │
│    └── Document setup in GOMOBILE_SETUP.md                              │
│                                                                          │
│  □ Task 1.2: Create Go Module Structure                                 │
│    │                                                                     │
│    │  tss-mobile/                                                        │
│    │  ├── go.mod                                                         │
│    │  ├── go.sum                                                         │
│    │  ├── Makefile                                                       │
│    │  ├── README.md                                                      │
│    │  │                                                                  │
│    │  ├── tsslib.go          # Main entry point                         │
│    │  ├── types.go           # Gomobile-compatible types                │
│    │  ├── keygen.go          # KeyGen wrapper                           │
│    │  ├── signing.go         # Signing wrapper                          │
│    │  ├── crypto.go          # E2E encryption                           │
│    │  ├── serialization.go   # JSON/Base64 helpers                      │
│    │  │                                                                  │
│    │  ├── internal/                                                      │
│    │  │   ├── tss/           # tss-lib wrapper                          │
│    │  │   │   ├── keygen.go                                             │
│    │  │   │   ├── signing.go                                            │
│    │  │   │   └── party.go                                              │
│    │  │   └── message/       # Message handling                         │
│    │  │       ├── queue.go                                              │
│    │  │       └── serialize.go                                          │
│    │  │                                                                  │
│    │  └── test/                                                          │
│    │      ├── keygen_test.go                                            │
│    │      ├── signing_test.go                                           │
│    │      └── integration_test.go                                       │
│    │                                                                     │
│    └── Initialize with: go mod init github.com/threshwallet/tss-mobile  │
│                                                                          │
│  □ Task 1.3: Implement Gomobile-Compatible Types                        │
│    │                                                                     │
│    │  // types.go - MUST be simple types only!                          │
│    │                                                                     │
│    │  type KeyGenConfig struct {                                        │
│    │      PartyID      string  // This device's ID                      │
│    │      PartyIDs     string  // Comma-separated: "d1,d2,d3"           │
│    │      Threshold    int64   // Required signers (2)                  │
│    │      TotalParties int64   // Total parties (3)                     │
│    │  }                                                                  │
│    │                                                                     │
│    │  type KeyGenResult struct {                                        │
│    │      ShareData   []byte  // Serialized share (JSON)                │
│    │      PublicKey   []byte  // 65 bytes uncompressed                  │
│    │      EthAddress  string  // 0x... format                           │
│    │  }                                                                  │
│    │                                                                     │
│    │  type SigningConfig struct {                                       │
│    │      PartyID     string                                            │
│    │      PartyIDs    string  // Participating parties only             │
│    │      ShareData   []byte  // From KeyGen                            │
│    │      MessageHash []byte  // 32 bytes                               │
│    │  }                                                                  │
│    │                                                                     │
│    │  type SignatureResult struct {                                     │
│    │      R       []byte  // 32 bytes                                   │
│    │      S       []byte  // 32 bytes                                   │
│    │      V       int64   // 27 or 28                                   │
│    │      FullSig []byte  // 65 bytes                                   │
│    │  }                                                                  │
│    │                                                                     │
│    │  type OutgoingMessage struct {                                     │
│    │      To        string  // Recipient party ID                       │
│    │      Round     int64   // Protocol round                           │
│    │      Payload   []byte  // Serialized message                       │
│    │      Broadcast bool    // Send to all?                             │
│    │  }                                                                  │
│    │                                                                     │
│    └── All types must be exportable (capital letter)                     │
│                                                                          │
│  □ Task 1.4: Implement KeyGen Wrapper                                   │
│    │                                                                     │
│    │  // keygen.go                                                       │
│    │                                                                     │
│    │  // Session handle (opaque to Android)                             │
│    │  type KeyGenSession struct {                                       │
│    │      id     string                                                 │
│    │      party  *internal.LocalParty                                   │
│    │      outCh  chan *tss.Message                                      │
│    │      endCh  chan *keygen.LocalPartySaveData                        │
│    │  }                                                                  │
│    │                                                                     │
│    │  // Start new KeyGen session                                       │
│    │  func StartKeyGen(config *KeyGenConfig) (*KeyGenSession, error)    │
│    │                                                                     │
│    │  // Process incoming message, return outgoing messages             │
│    │  func (s *KeyGenSession) ProcessMessage(msg []byte) ([]byte, error)│
│    │                                                                     │
│    │  // Get pending outgoing messages (JSON array)                     │
│    │  func (s *KeyGenSession) GetOutgoingMessages() ([]byte, error)     │
│    │                                                                     │
│    │  // Check if complete                                              │
│    │  func (s *KeyGenSession) IsComplete() bool                         │
│    │                                                                     │
│    │  // Get result (only valid if IsComplete)                          │
│    │  func (s *KeyGenSession) GetResult() (*KeyGenResult, error)        │
│    │                                                                     │
│    └── Handle tss-lib channels internally                                │
│                                                                          │
│  □ Task 1.5: Implement Signing Wrapper                                  │
│    ├── Similar structure to KeyGen                                      │
│    ├── func StartSigning(config *SigningConfig) (*SigningSession, error)│
│    ├── func (s *SigningSession) ProcessMessage(msg []byte) ([]byte, err)│
│    ├── func (s *SigningSession) IsComplete() bool                       │
│    └── func (s *SigningSession) GetSignature() (*SignatureResult, error)│
│                                                                          │
│  □ Task 1.6: Implement E2E Crypto                                       │
│    ├── func GenerateKeyPair() (pub []byte, priv []byte, err error)      │
│    ├── func ComputeSharedSecret(priv, peerPub []byte) ([]byte, error)   │
│    ├── func Encrypt(secret, plaintext []byte) ([]byte, error)           │
│    └── func Decrypt(secret, ciphertext []byte) ([]byte, error)          │
│                                                                          │
│  □ Task 1.7: Write Go Tests                                             │
│    ├── Unit tests for each function                                     │
│    ├── Integration test: Full KeyGen with 3 parties                     │
│    ├── Integration test: Full Signing with 2 parties                    │
│    └── Benchmark tests for performance                                  │
│                                                                          │
│  □ Task 1.8: Build .aar                                                 │
│    │                                                                     │
│    │  # Makefile                                                         │
│    │  build-android:                                                     │
│    │      gomobile bind -target=android \                                │
│    │          -androidapi 24 \                                           │
│    │          -o tsslib.aar \                                            │
│    │          ./                                                         │
│    │                                                                     │
│    │  build-android-debug:                                               │
│    │      gomobile bind -target=android \                                │
│    │          -androidapi 24 \                                           │
│    │          -gcflags="all=-N -l" \                                     │
│    │          -o tsslib-debug.aar \                                      │
│    │          ./                                                         │
│    │                                                                     │
│    ├── Test on arm64-v8a (most devices)                                 │
│    ├── Test on x86_64 (emulators)                                       │
│    └── Verify size is acceptable (<50MB)                                │
│                                                                          │
│  □ Task 1.9: Create Android Integration Test                            │
│    ├── Add tsslib.aar to Android project                                │
│    ├── Write TssLibTest.kt instrumented test                            │
│    ├── Test KeyGen with single device                                   │
│    ├── Test Signing with single device                                  │
│    └── Verify on emulator + real device                                 │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ tss-mobile Go module with full API                                   │
│  ✓ tsslib.aar that builds successfully                                  │
│  ✓ Go unit tests passing                                                │
│  ✓ Android instrumented tests passing                                   │
│  ✓ Documentation: API reference                                         │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

### Gomobile API Constraints

```go
// ✅ ALLOWED in Gomobile exports:
func DoSomething(a int64, b string, c []byte) (string, error)
func (s *Session) Process(data []byte) ([]byte, error)
type Config struct {
    Name  string
    Value int64
    Data  []byte
}

// ❌ NOT ALLOWED in Gomobile exports:
func DoSomething(m map[string]string) error           // No maps
func Process(ch chan []byte) error                     // No channels
func Handle(fn func()) error                           // No functions
func Generic[T any](v T) T                            // No generics
type Result struct {
    Items []Item                                       // No slices of structs
}
```

---

## Phase 2: Backend Relay Server

> **Goal:** Transform backend from compute engine to message relay
> **Duration:** 2-3 weeks
> **Prerequisites:** Phase 1 complete (for testing)

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 2: BACKEND RELAY SERVER                                           │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 2.1: Database Setup                                             │
│    ├── Choose: PostgreSQL (sessions) + Redis (pub/sub)                  │
│    ├── Docker Compose for local development                             │
│    ├── Schema design:                                                   │
│    │   │                                                                 │
│    │   │  -- devices table                                               │
│    │   │  CREATE TABLE devices (                                         │
│    │   │      id            VARCHAR(64) PRIMARY KEY,                     │
│    │   │      public_key    VARCHAR(128) NOT NULL,                       │
│    │   │      push_token    VARCHAR(256),                                │
│    │   │      created_at    TIMESTAMP DEFAULT NOW(),                     │
│    │   │      last_seen_at  TIMESTAMP DEFAULT NOW()                      │
│    │   │  );                                                             │
│    │   │                                                                 │
│    │   │  -- sessions table                                              │
│    │   │  CREATE TABLE sessions (                                        │
│    │   │      id            VARCHAR(64) PRIMARY KEY,                     │
│    │   │      type          VARCHAR(16) NOT NULL, -- keygen/signing      │
│    │   │      parties       TEXT[] NOT NULL,                             │
│    │   │      threshold     INT NOT NULL,                                │
│    │   │      status        VARCHAR(16) DEFAULT 'created',               │
│    │   │      created_at    TIMESTAMP DEFAULT NOW(),                     │
│    │   │      expires_at    TIMESTAMP                                    │
│    │   │  );                                                             │
│    │   │                                                                 │
│    │   │  -- messages table                                              │
│    │   │  CREATE TABLE messages (                                        │
│    │   │      id            SERIAL PRIMARY KEY,                          │
│    │   │      session_id    VARCHAR(64) REFERENCES sessions(id),         │
│    │   │      from_device   VARCHAR(64) NOT NULL,                        │
│    │   │      to_device     VARCHAR(64) NOT NULL,                        │
│    │   │      round         INT NOT NULL,                                │
│    │   │      payload       TEXT NOT NULL, -- E2E encrypted, base64     │
│    │   │      delivered     BOOLEAN DEFAULT FALSE,                       │
│    │   │      created_at    TIMESTAMP DEFAULT NOW()                      │
│    │   │  );                                                             │
│    │   │                                                                 │
│    │   └── Indexes for performance                                       │
│    │                                                                     │
│    └── Migration scripts                                                 │
│                                                                          │
│  □ Task 2.2: WebSocket Server                                           │
│    ├── Use gorilla/websocket                                            │
│    ├── Connection lifecycle:                                            │
│    │   ├── On connect: Authenticate with JWT                            │
│    │   ├── Subscribe to device's message queue                          │
│    │   ├── Ping/pong every 30 seconds                                   │
│    │   └── On disconnect: Mark device offline                           │
│    ├── Message types:                                                   │
│    │   ├── auth: Authenticate connection                                │
│    │   ├── auth_result: Auth success/failure                            │
│    │   ├── subscribe: Subscribe to session                              │
│    │   ├── message: Incoming TSS message                                │
│    │   ├── ack: Message acknowledged                                    │
│    │   ├── session_event: Party joined/left/completed                   │
│    │   └── ping/pong: Keep alive                                        │
│    └── Redis pub/sub for message routing                                │
│                                                                          │
│  □ Task 2.3: REST API Endpoints                                         │
│    │                                                                     │
│    │  POST /relay/register                                               │
│    │  ─────────────────────                                              │
│    │  Request:                                                           │
│    │  {                                                                  │
│    │    "deviceId": "device_abc123",                                     │
│    │    "publicKey": "base64-X25519-public-key",                         │
│    │    "pushToken": "fcm-token-optional"                                │
│    │  }                                                                  │
│    │  Response:                                                          │
│    │  {                                                                  │
│    │    "success": true,                                                 │
│    │    "deviceId": "device_abc123",                                     │
│    │    "token": "jwt-token-for-ws"                                      │
│    │  }                                                                  │
│    │                                                                     │
│    │  POST /relay/session                                                │
│    │  ─────────────────────                                              │
│    │  Request:                                                           │
│    │  {                                                                  │
│    │    "sessionId": "keygen_uuid",                                      │
│    │    "parties": ["device1", "device2", "device3"],                    │
│    │    "type": "keygen",                                                │
│    │    "threshold": 2                                                   │
│    │  }                                                                  │
│    │  Response:                                                          │
│    │  {                                                                  │
│    │    "sessionId": "keygen_uuid",                                      │
│    │    "status": "created"                                              │
│    │  }                                                                  │
│    │                                                                     │
│    │  POST /relay/message                                                │
│    │  ─────────────────────                                              │
│    │  Request:                                                           │
│    │  {                                                                  │
│    │    "sessionId": "keygen_uuid",                                      │
│    │    "from": "device1",                                               │
│    │    "to": "device2",                                                 │
│    │    "round": 1,                                                      │
│    │    "payload": "base64-encrypted-data",                              │
│    │    "isBroadcast": false                                             │
│    │  }                                                                  │
│    │  Response:                                                          │
│    │  {                                                                  │
│    │    "messageId": "msg_uuid",                                         │
│    │    "status": "delivered" | "queued"                                 │
│    │  }                                                                  │
│    │                                                                     │
│    │  GET /relay/messages?deviceId=xxx&sessionId=xxx                     │
│    │  ─────────────────────────────────────────────                      │
│    │  Response:                                                          │
│    │  {                                                                  │
│    │    "messages": [                                                    │
│    │      {                                                              │
│    │        "id": "msg_123",                                             │
│    │        "from": "device2",                                           │
│    │        "round": 1,                                                  │
│    │        "payload": "base64-encrypted"                                │
│    │      }                                                              │
│    │    ]                                                                │
│    │  }                                                                  │
│    │                                                                     │
│    │  POST /relay/ack                                                    │
│    │  ────────────────                                                   │
│    │  Request:                                                           │
│    │  {                                                                  │
│    │    "messageId": "msg_123",                                          │
│    │    "deviceId": "device1"                                            │
│    │  }                                                                  │
│    │                                                                     │
│    │  GET /relay/device/{deviceId}/publickey                             │
│    │  ───────────────────────────────────────                            │
│    │  Response:                                                          │
│    │  {                                                                  │
│    │    "deviceId": "device2",                                           │
│    │    "publicKey": "base64-X25519-key"                                 │
│    │  }                                                                  │
│    │                                                                     │
│    └── All endpoints require JWT authentication                          │
│                                                                          │
│  □ Task 2.4: Feature Flags                                              │
│    ├── Add config: MVP_MODE=true/false                                  │
│    ├── MVP_MODE=true: Keep old /keygen/* and /signing/* endpoints       │
│    ├── MVP_MODE=false: Only relay endpoints                             │
│    └── Gradual migration path                                           │
│                                                                          │
│  □ Task 2.5: Testing                                                    │
│    ├── Unit tests for each endpoint                                     │
│    ├── WebSocket integration tests                                      │
│    ├── Load test: 100 concurrent sessions                               │
│    └── E2E test: Full KeyGen with relay only                            │
│                                                                          │
│  □ Task 2.6: Deployment                                                 │
│    ├── Docker image                                                     │
│    ├── Docker Compose (backend + PostgreSQL + Redis)                    │
│    ├── Health check endpoint                                            │
│    └── Documentation: Deployment guide                                  │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ Relay server with WebSocket support                                  │
│  ✓ PostgreSQL + Redis persistence                                       │
│  ✓ All REST endpoints implemented                                       │
│  ✓ Backward compatible (MVP mode)                                       │
│  ✓ Docker deployment ready                                              │
│  ✓ API documentation                                                    │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Phase 3: Android True MPC Integration

> **Goal:** Integrate Gomobile TSS with Android, connect to Relay
> **Duration:** 3-4 weeks
> **Prerequisites:** Phase 1 + Phase 2 complete

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 3: ANDROID TRUE MPC INTEGRATION                                   │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 3.1: Integrate tsslib.aar                                       │
│    ├── Copy tsslib.aar to app/libs/                                     │
│    ├── Add to build.gradle.kts:                                         │
│    │   implementation(files("libs/tsslib.aar"))                         │
│    ├── Verify import: import tsslib.Tsslib                              │
│    └── Test basic function call                                         │
│                                                                          │
│  □ Task 3.2: Implement GomobileTssEngine                                │
│    │                                                                     │
│    │  Currently: GomobileTssEngine.kt is a PLACEHOLDER                  │
│    │  Need to implement with actual Gomobile calls                       │
│    │                                                                     │
│    │  class GomobileTssEngine : TssEngine {                             │
│    │                                                                     │
│    │      override fun getMode() = TssEngineMode.CLIENT_SIDE            │
│    │                                                                     │
│    │      override suspend fun executeKeyGen(                            │
│    │          config: KeyGenConfig,                                      │
│    │          onProgress: (Int) -> Unit                                  │
│    │      ): Result<KeyGenResult> {                                      │
│    │          // 1. Convert config to Gomobile types                    │
│    │          val goConfig = tsslib.KeyGenConfig().apply {              │
│    │              partyID = config.partyId                               │
│    │              partyIDs = config.partyIds.joinToString(",")          │
│    │              threshold = config.threshold.toLong()                  │
│    │              totalParties = config.partyIds.size.toLong()          │
│    │          }                                                          │
│    │                                                                     │
│    │          // 2. Start KeyGen session                                │
│    │          val session = Tsslib.startKeyGen(goConfig)                │
│    │                                                                     │
│    │          // 3. Store session for message processing                │
│    │          activeSessions[config.sessionId] = session                │
│    │                                                                     │
│    │          return Result.success(...)                                 │
│    │      }                                                              │
│    │                                                                     │
│    │      override suspend fun processKeyGenMessage(                     │
│    │          sessionId: String,                                         │
│    │          message: TssMessage                                        │
│    │      ): Result<List<TssMessage>> {                                  │
│    │          val session = activeSessions[sessionId]                   │
│    │          val outBytes = session.processMessage(message.toBytes())  │
│    │          return parseOutgoingMessages(outBytes)                     │
│    │      }                                                              │
│    │                                                                     │
│    │      // ... similar for signing                                     │
│    │  }                                                                  │
│    │                                                                     │
│    └── Wire up all TssEngine interface methods                           │
│                                                                          │
│  □ Task 3.3: Update RelayRepository                                     │
│    ├── Connect to real relay server                                     │
│    ├── Implement WebSocket client (OkHttp)                              │
│    ├── Handle connection lifecycle                                      │
│    ├── Implement message routing                                        │
│    └── Add retry logic for failures                                     │
│                                                                          │
│  □ Task 3.4: E2E Encryption Integration                                 │
│    │                                                                     │
│    │  Currently: E2ECrypto.kt has code but NOT TESTED                   │
│    │                                                                     │
│    │  Need to:                                                           │
│    │  ├── Generate X25519 key pair on first launch                      │
│    │  ├── Store private key in Android Keystore                         │
│    │  ├── Register public key with relay server                         │
│    │  ├── Fetch peer public keys before sessions                        │
│    │  ├── Encrypt all outgoing messages                                 │
│    │  ├── Decrypt all incoming messages                                 │
│    │  └── Handle key rotation                                           │
│    │                                                                     │
│    └── Test with production relay                                        │
│                                                                          │
│  □ Task 3.5: Update TssCoordinator                                      │
│    │                                                                     │
│    │  Currently: TssCoordinator.kt exists but uses SERVER_SIDE mode     │
│    │                                                                     │
│    │  Need to:                                                           │
│    │  ├── Switch to CLIENT_SIDE mode when Gomobile ready               │
│    │  ├── Implement message loop:                                       │
│    │  │   while (!session.isComplete()) {                                │
│    │  │       // Get outgoing messages from TSS engine                  │
│    │  │       val outMsgs = engine.getOutgoingMessages(sessionId)       │
│    │  │       // Send via relay                                         │
│    │  │       outMsgs.forEach { relay.send(e2e.encrypt(it)) }           │
│    │  │       // Wait for incoming messages                             │
│    │  │       val inMsgs = relay.receive(sessionId)                     │
│    │  │       // Process each message                                   │
│    │  │       inMsgs.forEach { engine.processMessage(e2e.decrypt(it)) } │
│    │  │   }                                                              │
│    │  └── Handle timeouts and errors                                    │
│    │                                                                     │
│    └── Test full KeyGen and Signing flows                                │
│                                                                          │
│  □ Task 3.6: Update UnifiedKeyGenUseCase                                │
│    ├── Add mode selection (SERVER_SIDE vs CLIENT_SIDE)                  │
│    ├── Use TssCoordinator for CLIENT_SIDE                               │
│    ├── Keep KeyGenUseCase for SERVER_SIDE (backward compat)             │
│    └── Add config to switch modes                                       │
│                                                                          │
│  □ Task 3.7: Update UnifiedSigningUseCase                               │
│    ├── Similar to KeyGen                                                │
│    ├── Handle partial signature assembly                                │
│    └── Verify final signature                                           │
│                                                                          │
│  □ Task 3.8: Testing                                                    │
│    ├── Unit tests with mocked relay                                     │
│    ├── Integration test: 2 emulators + relay server                     │
│    ├── Real device test: 2 phones                                       │
│    └── Edge cases: network failures, timeouts                           │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ GomobileTssEngine fully implemented                                  │
│  ✓ Relay communication working                                          │
│  ✓ E2E encryption tested                                                │
│  ✓ Full KeyGen working with 2+ devices                                  │
│  ✓ Full Signing working with 2+ devices                                 │
│  ✓ Server NEVER sees private data                                       │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Phase 4: Multi-Device UX

> **Goal:** Production-quality multi-device experience
> **Duration:** 2 weeks
> **Prerequisites:** Phase 3 complete

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 4: MULTI-DEVICE UX                                                │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 4.1: Device Management                                          │
│    ├── DevicesScreen.kt - List all paired devices                       │
│    ├── AddDeviceScreen.kt - Pair new device                             │
│    ├── DeviceDetailsScreen.kt - View/remove device                      │
│    └── Store device info in local DB                                    │
│                                                                          │
│  □ Task 4.2: Device Pairing Flow                                        │
│    │                                                                     │
│    │  Device 1 (Initiator)          Device 2 (Joiner)                   │
│    │  ─────────────────────          ───────────────────                │
│    │                                                                     │
│    │  1. Tap "Add Device"                                               │
│    │  2. Show QR code:                                                  │
│    │     {                                                               │
│    │       "action": "pair",                                             │
│    │       "deviceId": "device1",                         3. Scan QR    │
│    │       "publicKey": "xxx",                            4. Verify     │
│    │       "relayUrl": "wss://..."                           info       │
│    │     }                                                               │
│    │                                                5. Tap "Confirm"    │
│    │  6. Receive confirmation                                           │
│    │     via relay                                                       │
│    │  7. Save device2 info                        7. Save device1 info  │
│    │  8. Show success                             8. Show success       │
│    │                                                                     │
│    └── Handle: timeout, rejection, network errors                        │
│                                                                          │
│  □ Task 4.3: Wallet Creation (Multi-Device)                             │
│    │                                                                     │
│    │  Device 1                        Device 2                          │
│    │  ────────                        ────────                          │
│    │                                                                     │
│    │  1. Tap "Create Wallet"                                            │
│    │  2. Select participants:                                           │
│    │     [x] This device                                                │
│    │     [x] Device 2                                                   │
│    │     [ ] Device 3 (not paired)                                      │
│    │  3. Tap "Start"                                                    │
│    │  4. Send invitation                         5. Receive invite      │
│    │     via relay                               6. Show approval UI    │
│    │                                             7. Tap "Join"          │
│    │  8. Begin MPC KeyGen                        8. Begin MPC KeyGen    │
│    │  9. Show progress                           9. Show progress       │
│    │  10. Complete!                              10. Complete!          │
│    │      Share saved locally                        Share saved locally│
│    │                                                                     │
│    └── UI: Progress indicator, cancel button, error handling            │
│                                                                          │
│  □ Task 4.4: Transaction Signing (Multi-Device)                         │
│    │                                                                     │
│    │  Device 1 (Initiator)            Device 2 (Approver)               │
│    │  ─────────────────────            ──────────────────               │
│    │                                                                     │
│    │  1. Create transaction                                             │
│    │     To: 0xABC...                                                   │
│    │     Amount: 0.1 ETH                                                │
│    │  2. Tap "Sign"                                                     │
│    │  3. Send request                            4. Receive request     │
│    │     via relay                               5. Show approval UI:   │
│    │                                                "Device 1 wants     │
│    │                                                 to send 0.1 ETH    │
│    │                                                 to 0xABC..."       │
│    │                                             6. Tap "Approve"       │
│    │  7. Begin MPC Signing                       7. Begin MPC Signing   │
│    │  8. Combine signature                       8. Done (can close)    │
│    │  9. Broadcast transaction                                          │
│    │  10. Show success                                                  │
│    │                                                                     │
│    └── Push notification for approval request                            │
│                                                                          │
│  □ Task 4.5: Push Notifications                                         │
│    ├── Firebase Cloud Messaging setup                                   │
│    ├── Register FCM token with relay                                    │
│    ├── Send push for signing requests                                   │
│    ├── Handle notification tap → open approval screen                   │
│    └── Handle background/killed app state                               │
│                                                                          │
│  □ Task 4.6: Offline Handling                                           │
│    ├── Queue outgoing messages when offline                             │
│    ├── Retry on reconnect                                               │
│    ├── Show offline indicator in UI                                     │
│    └── Timeout handling for unresponsive devices                        │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ Device pairing via QR code                                          │
│  ✓ Multi-device wallet creation                                         │
│  ✓ Multi-device transaction signing                                     │
│  ✓ Push notifications for approvals                                     │
│  ✓ Offline handling                                                     │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Phase 5: Security Hardening

> **Goal:** Production-grade security
> **Duration:** 2 weeks
> **Prerequisites:** Phase 4 complete

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 5: SECURITY HARDENING                                             │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 5.1: HTTPS/TLS                                                  │
│    ├── Obtain SSL certificate (Let's Encrypt)                           │
│    ├── Configure HTTPS on relay server                                  │
│    ├── Implement certificate pinning on Android                         │
│    ├── Force HTTPS, reject HTTP                                         │
│    └── Test with Charles Proxy (should fail)                            │
│                                                                          │
│  □ Task 5.2: JWT Authentication                                         │
│    ├── Device registration returns JWT                                  │
│    ├── JWT contains: deviceId, publicKey, expiry                        │
│    ├── Refresh token rotation                                           │
│    ├── Token storage in EncryptedSharedPreferences                      │
│    └── Auto-refresh before expiry                                       │
│                                                                          │
│  □ Task 5.3: Device Attestation                                         │
│    ├── Integrate Play Integrity API                                     │
│    ├── Verify device is genuine                                         │
│    ├── Reject rooted/tampered devices (optional)                        │
│    └── Send attestation with registration                               │
│                                                                          │
│  □ Task 5.4: Key Storage Upgrade                                        │
│    ├── Move E2E keys to Hardware Keystore                               │
│    ├── Move TSS shares to Hardware Keystore                             │
│    ├── Require biometric for key access                                 │
│    ├── Handle devices without hardware security                         │
│    └── Key backup/recovery strategy                                     │
│                                                                          │
│  □ Task 5.5: App Security                                               │
│    ├── Enable ProGuard/R8 obfuscation                                   │
│    ├── Detect debugger attachment                                       │
│    ├── Detect emulator (optional)                                       │
│    ├── Screenshot prevention (already done)                             │
│    └── Secure WebView (if any)                                          │
│                                                                          │
│  □ Task 5.6: Rate Limiting & DDoS Protection                            │
│    ├── Rate limit on relay endpoints                                    │
│    ├── Per-device limits                                                │
│    ├── Cloudflare or similar for DDoS                                   │
│    └── Monitoring and alerts                                            │
│                                                                          │
│  □ Task 5.7: Security Audit                                             │
│    ├── Internal code review                                             │
│    ├── Dependency vulnerability scan (Snyk)                             │
│    ├── API security testing (OWASP)                                     │
│    ├── External pentest (optional for v1)                               │
│    └── Document security measures                                       │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ HTTPS with certificate pinning                                       │
│  ✓ JWT authentication system                                            │
│  ✓ Hardware-backed key storage                                          │
│  ✓ App security measures                                                │
│  ✓ Security documentation                                               │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Phase 6: Production Deployment

> **Goal:** Deploy to production
> **Duration:** 1-2 weeks
> **Prerequisites:** Phase 5 complete

### Tasks

```
┌─────────────────────────────────────────────────────────────────────────┐
│  PHASE 6: PRODUCTION DEPLOYMENT                                          │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  □ Task 6.1: Infrastructure                                             │
│    ├── Set up production server (AWS/GCP/DigitalOcean)                  │
│    ├── PostgreSQL managed database                                      │
│    ├── Redis managed instance                                           │
│    ├── Load balancer for WebSocket                                      │
│    └── Auto-scaling configuration                                       │
│                                                                          │
│  □ Task 6.2: Monitoring                                                 │
│    ├── Sentry for error tracking (Android + Backend)                    │
│    ├── Prometheus + Grafana for metrics                                 │
│    ├── Uptime monitoring (Pingdom/UptimeRobot)                          │
│    ├── Log aggregation (ELK or CloudWatch)                              │
│    └── Alert configuration (PagerDuty/Slack)                            │
│                                                                          │
│  □ Task 6.3: CI/CD                                                      │
│    ├── GitHub Actions for Android builds                                │
│    ├── GitHub Actions for backend builds                                │
│    ├── Automated testing pipeline                                       │
│    ├── Staging environment                                              │
│    └── Production deployment workflow                                   │
│                                                                          │
│  □ Task 6.4: App Store Preparation                                      │
│    ├── Generate signed release APK/AAB                                  │
│    ├── Prepare Play Store listing                                       │
│    ├── Screenshots and graphics                                         │
│    ├── Privacy policy                                                   │
│    └── Beta testing track                                               │
│                                                                          │
│  □ Task 6.5: Documentation                                              │
│    ├── User documentation                                               │
│    ├── API documentation                                                │
│    ├── Deployment runbook                                               │
│    ├── Incident response plan                                           │
│    └── Recovery procedures                                              │
│                                                                          │
│  □ Task 6.6: Launch                                                     │
│    ├── Deploy backend to production                                     │
│    ├── Submit to Play Store beta                                        │
│    ├── Internal testing                                                 │
│    ├── Gradual rollout                                                  │
│    └── Monitor and fix issues                                           │
│                                                                          │
│  Deliverables:                                                           │
│  ─────────────                                                           │
│  ✓ Production infrastructure running                                    │
│  ✓ Monitoring and alerting configured                                   │
│  ✓ CI/CD pipeline working                                               │
│  ✓ App published to Play Store (beta)                                   │
│  ✓ All documentation complete                                           │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Timeline Summary

```
┌─────────────────────────────────────────────────────────────────────────┐
│                         REALISTIC TIMELINE                               │
├─────────────────────────────────────────────────────────────────────────┤
│                                                                          │
│  Phase 0: MVP Enhancement                    1 week                      │
│  ════════════════════════                                                │
│  • Device selection UI                                                   │
│  • QR session sharing                                                    │
│  • Test multi-device with MVP                                            │
│                                                                          │
│  Phase 1: Gomobile TSS Library              2-3 weeks                    │
│  ══════════════════════════════                                          │
│  • Go module setup                                                       │
│  • tss-lib wrapper                                                       │
│  • Build .aar                                                            │
│  • Integration tests                                                     │
│                                                                          │
│  Phase 2: Backend Relay Server              2-3 weeks                    │
│  ══════════════════════════════                                          │
│  • Database setup                                                        │
│  • WebSocket server                                                      │
│  • REST endpoints                                                        │
│  • Testing                                                               │
│                                                                          │
│  Phase 3: Android True MPC                  3-4 weeks                    │
│  ══════════════════════════                                              │
│  • GomobileTssEngine                                                     │
│  • Relay integration                                                     │
│  • E2E encryption                                                        │
│  • Full flow testing                                                     │
│                                                                          │
│  Phase 4: Multi-Device UX                   2 weeks                      │
│  ══════════════════════════                                              │
│  • Device pairing                                                        │
│  • Multi-device KeyGen/Signing                                           │
│  • Push notifications                                                    │
│                                                                          │
│  Phase 5: Security Hardening                2 weeks                      │
│  ════════════════════════════                                            │
│  • HTTPS/TLS                                                             │
│  • Authentication                                                        │
│  • Key storage                                                           │
│  • Security audit                                                        │
│                                                                          │
│  Phase 6: Production Deployment             1-2 weeks                    │
│  ═══════════════════════════════                                         │
│  • Infrastructure                                                        │
│  • Monitoring                                                            │
│  • App store                                                             │
│                                                                          │
│  ═══════════════════════════════════════════════════════════════════    │
│                                                                          │
│  TOTAL ESTIMATE: 13-17 weeks (3-4 months)                               │
│                                                                          │
│  Note: This assumes focused development. Part-time or learning          │
│  curve may extend timeline to 5-6 months.                                │
│                                                                          │
└─────────────────────────────────────────────────────────────────────────┘
```

---

## Current Progress Tracking

### Phase 0: MVP Enhancement

| Task | Status | Notes |
|------|--------|-------|
| Task 0.1: Device Selection UI | NOT STARTED | |
| Task 0.2: Session Sharing | NOT STARTED | |
| Task 0.3: Multi-Device KeyGen | NOT STARTED | |
| Task 0.4: Multi-Device Signing | NOT STARTED | |

### Phase 1: Gomobile TSS Library

| Task | Status | Notes |
|------|--------|-------|
| Task 1.1: Environment Setup | NOT STARTED | |
| Task 1.2: Go Module Structure | PARTIAL | tss-mobile/ exists with skeleton |
| Task 1.3: Gomobile-Compatible Types | NOT STARTED | |
| Task 1.4: KeyGen Wrapper | NOT STARTED | |
| Task 1.5: Signing Wrapper | NOT STARTED | |
| Task 1.6: E2E Crypto | NOT STARTED | |
| Task 1.7: Go Tests | NOT STARTED | |
| Task 1.8: Build .aar | NOT STARTED | |
| Task 1.9: Android Integration Test | NOT STARTED | |

### Phase 2: Backend Relay Server

| Task | Status | Notes |
|------|--------|-------|
| Task 2.1: Database Setup | NOT STARTED | |
| Task 2.2: WebSocket Server | NOT STARTED | |
| Task 2.3: REST API Endpoints | NOT STARTED | API spec in Android code |
| Task 2.4: Feature Flags | NOT STARTED | |
| Task 2.5: Testing | NOT STARTED | |
| Task 2.6: Deployment | NOT STARTED | |

### Phase 3: Android True MPC

| Task | Status | Notes |
|------|--------|-------|
| Task 3.1: Integrate tsslib.aar | NOT STARTED | Waiting for Phase 1 |
| Task 3.2: GomobileTssEngine | PLACEHOLDER | Code exists, needs implementation |
| Task 3.3: RelayRepository | PARTIAL | Code exists, needs testing |
| Task 3.4: E2E Encryption | PARTIAL | Code exists, NOT TESTED |
| Task 3.5: TssCoordinator | PARTIAL | Code exists, uses SERVER_SIDE |
| Task 3.6: UnifiedKeyGenUseCase | PARTIAL | Code exists |
| Task 3.7: UnifiedSigningUseCase | PARTIAL | Code exists |
| Task 3.8: Testing | NOT STARTED | |

### Phase 4-6

| Phase | Status |
|-------|--------|
| Phase 4: Multi-Device UX | NOT STARTED |
| Phase 5: Security Hardening | PARTIAL (PIN/Biometric done) |
| Phase 6: Production Deployment | NOT STARTED |

---

## Appendix

### A. File Locations

```
Android Project Structure:
──────────────────────────
app/src/main/java/com/threshwallet/app/
├── tss/
│   ├── coordinator/
│   │   └── TssCoordinator.kt          # MPC orchestration
│   ├── crypto/
│   │   ├── E2ECrypto.kt               # E2E encryption (needs testing)
│   │   └── E2EKeyStoreManager.kt      # Key storage
│   ├── engine/
│   │   ├── TssEngine.kt               # Interface
│   │   ├── ServerSideTssEngine.kt     # MVP implementation
│   │   ├── GomobileTssEngine.kt       # PLACEHOLDER for production
│   │   └── HybridTssEngine.kt         # Fallback mode
│   ├── models/
│   │   ├── TssModels.kt               # Config classes
│   │   └── RelayModels.kt             # Relay DTOs
│   └── relay/
│       ├── RelayApiService.kt         # REST client
│       ├── RelayWebSocketClient.kt    # WebSocket client
│       └── RelayRepository.kt         # Repository

Go Module (to be created):
──────────────────────────
tss-mobile/
├── go.mod
├── go.sum
├── Makefile
├── tsslib.go
├── keygen.go
├── signing.go
├── crypto.go
├── types.go
└── internal/
    └── tss/
```

### B. Key Dependencies

```
Android:
────────
• Jetpack Compose: UI
• Hilt: Dependency Injection
• Retrofit + OkHttp: HTTP/WebSocket
• Moshi: JSON
• web3j: Ethereum
• BouncyCastle: Crypto
• AndroidX Security: EncryptedSharedPreferences
• Biometric: Fingerprint/Face

Go:
────
• github.com/bnb-chain/tss-lib: TSS implementation
• golang.org/x/mobile/cmd/gomobile: Android binding
• golang.org/x/crypto: ChaCha20-Poly1305, X25519

Backend:
────────
• Gin: HTTP framework
• gorilla/websocket: WebSocket
• PostgreSQL: Database
• Redis: Pub/sub
• JWT: Authentication
```

### C. References

- [Gomobile Documentation](https://pkg.go.dev/golang.org/x/mobile/cmd/gomobile)
- [tss-lib GitHub](https://github.com/bnb-chain/tss-lib)
- [GG18/GG20 Paper](https://eprint.iacr.org/2019/114.pdf)
- [X25519 RFC](https://www.rfc-editor.org/rfc/rfc7748)
- [ChaCha20-Poly1305 RFC](https://www.rfc-editor.org/rfc/rfc8439)

---

## Document History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0.0 | 2024-11-30 | Claude | Initial document |
| 2.0.0 | 2024-12-01 | Claude | Complete rewrite with honest assessment, detailed tasks |

---

**End of Document**
