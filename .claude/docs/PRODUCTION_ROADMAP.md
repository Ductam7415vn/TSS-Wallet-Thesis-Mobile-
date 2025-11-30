# Production Roadmap: MVP to Production Migration

> **Document Version:** 1.0.0
> **Last Updated:** November 30, 2024
> **Status:** Planning Phase

---

## Table of Contents

1. [Executive Summary](#executive-summary)
2. [Current Architecture (MVP)](#current-architecture-mvp)
3. [Target Architecture (Production)](#target-architecture-production)
4. [Gap Analysis](#gap-analysis)
5. [Migration Strategy](#migration-strategy)
6. [Technical Implementation](#technical-implementation)
7. [Risk Assessment](#risk-assessment)
8. [Timeline Estimation](#timeline-estimation)
9. [Success Metrics](#success-metrics)

---

## Executive Summary

### The Vision

Chuyển đổi ThreshWallet từ **Server-Side Computation** (MVP) sang **True Client-Side MPC** (Production), nơi:

- Private key shares **KHÔNG BAO GIỜ** rời khỏi thiết bị
- Backend chỉ đóng vai trò **Message Relay** (người đưa thư)
- Toàn bộ cryptographic operations diễn ra **ON-DEVICE**

### Why This Matters

| Aspect | MVP (Current) | Production (Target) |
|--------|---------------|---------------------|
| Security Model | Trust the Server | Zero Trust / Zero Knowledge |
| Key Exposure | Server sees all shares | Server sees nothing |
| Compliance | Demo only | SOC2, PCI-DSS ready |
| User Trust | "Trust us" | "Don't trust, verify" |

---

## Current Architecture (MVP)

### System Overview

```
┌─────────────────┐         ┌─────────────────────────────────┐
│   Android App   │         │         Go Backend              │
│                 │         │                                 │
│  ┌───────────┐  │  HTTP   │  ┌─────────────────────────┐   │
│  │ UI Layer  │  │ ◄─────► │  │    TSS Engine           │   │
│  └───────────┘  │         │  │  (bnb-chain/tss-lib)    │   │
│        │        │         │  │                         │   │
│  ┌───────────┐  │         │  │  - KeyGen Logic         │   │
│  │ API Client│  │         │  │  - Signing Logic        │   │
│  └───────────┘  │         │  │  - Share Management     │   │
│                 │         │  └─────────────────────────┘   │
│  ┌───────────┐  │         │              │                 │
│  │  Storage  │  │         │  ┌───────────▼───────────┐     │
│  │ (Shares)  │  │         │  │   In-Memory Store     │     │
│  └───────────┘  │         │  │   (Sessions/Shares)   │     │
└─────────────────┘         │  └───────────────────────┘     │
                            └─────────────────────────────────┘
```

### Data Flow - KeyGen (Current)

```
Android                         Backend
   │                               │
   │  POST /keygen/start           │
   │  {threshold:2, parties:3}     │
   │ ─────────────────────────────►│
   │                               │
   │                               │ ┌──────────────────┐
   │                               │ │ Execute KeyGen   │
   │                               │ │ for ALL parties  │
   │                               │ │ (Server computes)│
   │                               │ └──────────────────┘
   │                               │
   │  Response: {sessionId, status}│
   │ ◄─────────────────────────────│
   │                               │
   │  GET /keygen/{id}/share/device1
   │ ─────────────────────────────►│
   │                               │
   │  Response: {shareData: "..."}  │  ⚠️ Share travels
   │ ◄─────────────────────────────│     over network!
   │                               │
   ▼                               ▼
```

### Security Concerns in MVP

| Issue | Description | Risk Level |
|-------|-------------|------------|
| **Server Trust** | Server có quyền truy cập tất cả key shares | 🔴 Critical |
| **Network Exposure** | Shares được truyền qua HTTP/HTTPS | 🔴 Critical |
| **Single Point of Failure** | Server compromise = All keys compromised | 🔴 Critical |
| **No E2E Encryption** | Messages không được mã hóa end-to-end | 🟡 High |
| **Memory Storage** | Shares lưu trong RAM, mất khi restart | 🟡 High |

---

## Target Architecture (Production)

### System Overview

```
┌──────────────────────────────────┐
│         Android Device 1          │
│  ┌────────────────────────────┐  │
│  │      TSS Engine (Go)       │  │
│  │   via Gomobile Binding     │  │
│  │                            │  │
│  │  - Local KeyGen            │  │
│  │  - Local Signing           │  │
│  │  - E2E Message Encryption  │  │
│  └────────────────────────────┘  │
│              │                    │
│  ┌───────────▼────────────────┐  │
│  │   Android Keystore         │  │
│  │   (Hardware-backed)        │  │
│  └────────────────────────────┘  │
└──────────────┬───────────────────┘
               │
               │ Encrypted Messages Only
               │ (Server cannot read)
               ▼
┌──────────────────────────────────┐
│      Backend (Dumb Relay)        │
│                                  │
│  ┌────────────────────────────┐  │
│  │    Message Queue           │  │
│  │    (Redis/PostgreSQL)      │  │
│  │                            │  │
│  │  - Store encrypted blobs   │  │
│  │  - Route to recipients     │  │
│  │  - NO decryption ability   │  │
│  └────────────────────────────┘  │
│                                  │
│  ┌────────────────────────────┐  │
│  │    WebSocket Server        │  │
│  │    (Real-time delivery)    │  │
│  └────────────────────────────┘  │
└──────────────┬───────────────────┘
               │
               │ Encrypted Messages Only
               ▼
┌──────────────────────────────────┐
│         Android Device 2          │
│         (Same as Device 1)        │
└──────────────────────────────────┘
```

### Data Flow - KeyGen (Production)

```
Device 1                    Relay Server                   Device 2
    │                            │                             │
    │ ══════════════════════════════════════════════════════  │
    │         ROUND 1: Exchange Commitments                    │
    │ ══════════════════════════════════════════════════════  │
    │                            │                             │
    │  Local: Generate commit    │    Local: Generate commit   │
    │  c1 = Hash(secret1)        │    c2 = Hash(secret2)       │
    │                            │                             │
    │  POST /relay/send          │                             │
    │  {to:"device2",            │                             │
    │   payload: E2E_Encrypt(c1)}│                             │
    │ ──────────────────────────►│                             │
    │                            │  WebSocket Push             │
    │                            │ ───────────────────────────►│
    │                            │                             │
    │                            │  POST /relay/send           │
    │                            │  {to:"device1",             │
    │                            │   payload: E2E_Encrypt(c2)} │
    │                            │◄────────────────────────────│
    │  WebSocket Push            │                             │
    │◄───────────────────────────│                             │
    │                            │                             │
    │ ══════════════════════════════════════════════════════  │
    │         ROUND 2-4: MPC Protocol Rounds                   │
    │ ══════════════════════════════════════════════════════  │
    │         (Similar pattern, all E2E encrypted)             │
    │                            │                             │
    │ ══════════════════════════════════════════════════════  │
    │         FINAL: Each device has its share locally         │
    │ ══════════════════════════════════════════════════════  │
    │                            │                             │
    │  Share stored in           │    Share stored in          │
    │  Android Keystore          │    Android Keystore         │
    │  (NEVER leaves device)     │    (NEVER leaves device)    │
    ▼                            ▼                             ▼
```

### Security Improvements

| Aspect | How It's Achieved |
|--------|-------------------|
| **Zero Knowledge Server** | Server only sees encrypted blobs |
| **E2E Encryption** | Devices establish shared secret via ECDH |
| **Hardware Security** | Shares stored in Android Keystore (TEE/SE) |
| **No Single Point of Failure** | Compromise 1 device ≠ Compromise all |
| **Forward Secrecy** | Session keys rotated per protocol run |

---

## Gap Analysis

### Detailed Comparison Matrix

| Category | Criteria | MVP Status | Production Target | Change Effort |
|----------|----------|------------|-------------------|---------------|
| **Architecture** | | | | |
| | TSS Computation Location | Server | Client (Android) | 🔴 Major |
| | Communication Pattern | HTTP Polling | WebSocket + Push | 🟡 Medium |
| | State Management | Server RAM | Client + Persistent | 🟡 Medium |
| **Security** | | | | |
| | Key Share Storage | Server Memory | Android Keystore | 🔴 Major |
| | Message Encryption | TLS only | E2E + TLS | 🟡 Medium |
| | Authentication | None/Basic | JWT + Device Attestation | 🟡 Medium |
| | Key Derivation | Server-side | Client-side (BIP32/39) | 🟢 Minor |
| **Infrastructure** | | | | |
| | Backend Role | Compute + Store | Relay only | 🔴 Major |
| | Database | In-memory | PostgreSQL/Redis | 🟡 Medium |
| | Scalability | Single server | Horizontal scaling | 🟢 Minor |
| **Client** | | | | |
| | Crypto Library | None (API calls) | Gomobile TSS | 🔴 Major |
| | Offline Support | None | Partial (queued ops) | 🟡 Medium |
| | Multi-device Sync | Via server | P2P via relay | 🟡 Medium |

### Legend

- 🔴 **Major**: Requires significant refactoring or new implementation
- 🟡 **Medium**: Moderate changes, can reuse some existing code
- 🟢 **Minor**: Small changes, mostly configuration

---

## Migration Strategy

### Approach: Incremental Migration (Strangler Fig Pattern)

Thay vì "big bang" rewrite, chúng ta sẽ:
1. Xây dựng components mới song song với hệ thống cũ
2. Dần dần chuyển traffic sang components mới
3. Retire components cũ khi không còn cần thiết

### Phase Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                    MIGRATION TIMELINE                            │
├─────────────────────────────────────────────────────────────────┤
│                                                                  │
│  Phase 0        Phase 1         Phase 2         Phase 3         │
│  ────────       ────────        ────────        ────────        │
│  Preparation    Backend         Android         Security        │
│                 Refactor        TSS Engine      Hardening       │
│                                                                  │
│  ▓▓▓▓░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░  │
│  Week 1-2       Week 3-4        Week 5-8        Week 9-10       │
│                                                                  │
└─────────────────────────────────────────────────────────────────┘
```

---

### Phase 0: Preparation (Week 1-2)

#### Objectives
- Set up development environment for Gomobile
- Create proof-of-concept for Go → Android binding
- Design E2E encryption protocol

#### Tasks

```
□ Task 0.1: Gomobile Environment Setup
  ├── Install Go 1.21+
  ├── Install Android NDK
  ├── Install gomobile: go install golang.org/x/mobile/cmd/gomobile@latest
  ├── Initialize: gomobile init
  └── Verify: Build sample .aar successfully

□ Task 0.2: Proof of Concept
  ├── Create simple Go module with exported function
  ├── Build .aar using gomobile bind
  ├── Import into Android project
  ├── Call Go function from Kotlin
  └── Verify bidirectional data passing

□ Task 0.3: E2E Encryption Design
  ├── Choose algorithm: X25519 for key exchange, ChaCha20-Poly1305 for encryption
  ├── Design key exchange protocol
  ├── Design message format
  └── Document in technical spec
```

#### Deliverables
- [ ] Working Gomobile build pipeline
- [ ] PoC Android app calling Go code
- [ ] E2E Encryption Technical Specification

---

### Phase 1: Backend Transformation (Week 3-4)

#### Objective
Transform backend from "Smart Compute Engine" to "Dumb Message Relay"

#### Current vs Target Backend

```
CURRENT BACKEND                    TARGET BACKEND
───────────────                    ──────────────

┌─────────────────────┐            ┌─────────────────────┐
│   TSS Engine        │            │   Message Router    │
│   ───────────       │            │   ──────────────    │
│   - KeyGen Logic    │  REMOVE    │                     │
│   - Signing Logic   │ ────────►  │   (No crypto logic) │
│   - Share Compute   │            │                     │
└─────────────────────┘            └─────────────────────┘

┌─────────────────────┐            ┌─────────────────────┐
│   In-Memory Store   │            │   Message Queue     │
│   ───────────────   │  REPLACE   │   ─────────────     │
│   - Sessions        │ ────────►  │   - Redis/PG        │
│   - Shares          │            │   - Persistent      │
└─────────────────────┘            └─────────────────────┘

┌─────────────────────┐            ┌─────────────────────┐
│   HTTP Endpoints    │            │   WebSocket Server  │
│   ──────────────    │    ADD     │   ────────────────  │
│   - REST only       │ ────────►  │   - Real-time push  │
│                     │            │   - REST for compat │
└─────────────────────┘            └─────────────────────┘
```

#### New Backend API Design

```go
// Relay API - No crypto operations, just message routing

// POST /relay/register
// Register device for receiving messages
type RegisterRequest struct {
    DeviceID    string `json:"deviceId"`
    PublicKey   string `json:"publicKey"`   // For E2E key exchange
    PushToken   string `json:"pushToken"`   // FCM token (optional)
}

// POST /relay/send
// Send encrypted message to recipient(s)
type SendMessageRequest struct {
    SessionID   string   `json:"sessionId"`
    From        string   `json:"from"`
    To          []string `json:"to"`         // Recipient device IDs
    Payload     string   `json:"payload"`    // E2E encrypted, base64
    Round       int      `json:"round"`      // Protocol round number
}

// GET /relay/messages?deviceId=xxx&sessionId=xxx
// Poll for messages (fallback if WebSocket unavailable)
type MessagesResponse struct {
    Messages []RelayMessage `json:"messages"`
}

// WebSocket /relay/ws?deviceId=xxx
// Real-time message delivery
type WSMessage struct {
    Type    string `json:"type"`    // "message", "ack", "error"
    Payload string `json:"payload"`
}

// POST /relay/session
// Create a new MPC session (for coordination only)
type CreateSessionRequest struct {
    SessionID   string   `json:"sessionId"`
    Parties     []string `json:"parties"`    // Device IDs
    Type        string   `json:"type"`       // "keygen" or "signing"
}
```

#### Tasks

```
□ Task 1.1: Database Setup
  ├── Choose: PostgreSQL for persistence + Redis for pub/sub
  ├── Design schema for sessions and messages
  ├── Implement connection pooling
  └── Add migrations

□ Task 1.2: WebSocket Server
  ├── Implement gorilla/websocket server
  ├── Handle connection lifecycle
  ├── Implement pub/sub for message routing
  └── Add heartbeat/ping-pong

□ Task 1.3: Relay API Implementation
  ├── POST /relay/register
  ├── POST /relay/send
  ├── GET /relay/messages
  ├── POST /relay/session
  └── DELETE /relay/session/{id}

□ Task 1.4: Remove TSS Logic
  ├── Archive existing keygen_service.go
  ├── Archive existing signing_service.go
  ├── Remove in-memory share storage
  └── Update health check endpoint

□ Task 1.5: Backward Compatibility Layer
  ├── Keep old endpoints functional during migration
  ├── Add feature flag for old vs new mode
  └── Implement graceful deprecation
```

#### Deliverables
- [ ] New Relay-only backend deployed
- [ ] WebSocket support working
- [ ] Database persistence for messages
- [ ] Old API still functional (feature flagged)

---

### Phase 2: Android TSS Engine (Week 5-8)

#### Objective
Move all TSS computation to Android using Gomobile

#### Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Android App                             │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌──────────────────────────────────────────────────────┐   │
│  │                 Kotlin/Java Layer                     │   │
│  │                                                       │   │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐   │   │
│  │  │   UI        │  │  ViewModel  │  │  Repository │   │   │
│  │  │  (Compose)  │  │             │  │             │   │   │
│  │  └─────────────┘  └─────────────┘  └──────┬──────┘   │   │
│  │                                           │          │   │
│  └───────────────────────────────────────────┼──────────┘   │
│                                              │              │
│  ┌───────────────────────────────────────────▼──────────┐   │
│  │              TssWrapper (Kotlin)                      │   │
│  │                                                       │   │
│  │  - Converts Kotlin types ↔ Go types                   │   │
│  │  - Handles async/coroutine bridging                   │   │
│  │  - Error handling and logging                         │   │
│  │                                                       │   │
│  └───────────────────────────────────────────┬──────────┘   │
│                                              │              │
│  ┌───────────────────────────────────────────▼──────────┐   │
│  │              Gomobile Binding (.aar)                  │   │
│  │                                                       │   │
│  │  ┌─────────────────────────────────────────────────┐ │   │
│  │  │              tsslib.aar                          │ │   │
│  │  │                                                  │ │   │
│  │  │  Exported Functions:                             │ │   │
│  │  │  ──────────────────                              │ │   │
│  │  │  • StartKeyGen(config) → KeyGenSession           │ │   │
│  │  │  • ProcessKeyGenMessage(msg) → OutMessages       │ │   │
│  │  │  • FinishKeyGen() → KeyShare                     │ │   │
│  │  │                                                  │ │   │
│  │  │  • StartSigning(share, hash) → SignSession       │ │   │
│  │  │  • ProcessSignMessage(msg) → OutMessages         │ │   │
│  │  │  • FinishSigning() → Signature                   │ │   │
│  │  │                                                  │ │   │
│  │  │  • EncryptMessage(pubKey, data) → Ciphertext     │ │   │
│  │  │  • DecryptMessage(privKey, ct) → Plaintext       │ │   │
│  │  │                                                  │ │   │
│  │  │  Internal (not exported):                        │ │   │
│  │  │  ─────────────────────────                       │ │   │
│  │  │  • bnb-chain/tss-lib (full library)              │ │   │
│  │  │  • Crypto primitives                             │ │   │
│  │  │                                                  │ │   │
│  │  └─────────────────────────────────────────────────┘ │   │
│  │                                                       │   │
│  └───────────────────────────────────────────────────────┘   │
│                                                              │
│  ┌───────────────────────────────────────────────────────┐   │
│  │              Android Keystore                          │   │
│  │              (Hardware-backed storage)                 │   │
│  └───────────────────────────────────────────────────────┘   │
│                                                              │
└──────────────────────────────────────────────────────────────┘
```

#### Go Module Structure

```
tss-mobile/
├── go.mod
├── go.sum
├── tsslib.go           # Main exported functions
├── keygen.go           # KeyGen protocol wrapper
├── signing.go          # Signing protocol wrapper
├── crypto.go           # E2E encryption helpers
├── types.go            # Shared types (Gomobile compatible)
├── internal/
│   └── tss/            # Wrapper around bnb-chain/tss-lib
└── Makefile            # Build commands
```

#### Exported Go API

```go
// tsslib.go - Functions exported to Android

package tsslib

// ============================================================
// KEYGEN
// ============================================================

// KeyGenConfig holds parameters for key generation
type KeyGenConfig struct {
    PartyID     string
    PartyIDs    string  // Comma-separated: "device1,device2,server"
    Threshold   int
    TotalParties int
}

// KeyGenSession holds state during key generation
type KeyGenSession struct {
    // Opaque pointer to internal state
    handle int64
}

// KeyGenResult contains the final key share
type KeyGenResult struct {
    ShareData    []byte  // Serialized share (encrypted before storage)
    PublicKey    []byte  // Shared public key (same for all parties)
    EthAddress   string  // Derived Ethereum address
}

// StartKeyGen initializes a new key generation session
func StartKeyGen(config *KeyGenConfig) (*KeyGenSession, error)

// ProcessKeyGenMessage processes incoming message and returns outgoing messages
// Input: JSON message from another party
// Output: JSON array of messages to send
func (s *KeyGenSession) ProcessMessage(incomingMsg []byte) ([]byte, error)

// GetOutgoingMessages returns any pending messages to send
func (s *KeyGenSession) GetOutgoingMessages() ([]byte, error)

// IsComplete returns true if all rounds are done
func (s *KeyGenSession) IsComplete() bool

// GetResult returns the final key share (only valid if IsComplete)
func (s *KeyGenSession) GetResult() (*KeyGenResult, error)

// ============================================================
// SIGNING
// ============================================================

// SigningConfig holds parameters for signing
type SigningConfig struct {
    PartyID      string
    PartyIDs     string  // Participating parties (subset of KeyGen parties)
    ShareData    []byte  // This party's key share
    MessageHash  []byte  // 32-byte hash to sign
}

// SigningSession holds state during signing
type SigningSession struct {
    handle int64
}

// SignatureResult contains the final signature
type SignatureResult struct {
    R          []byte  // 32 bytes
    S          []byte  // 32 bytes
    V          int     // Recovery ID (27 or 28 for Ethereum)
    FullSig    []byte  // 65 bytes (R || S || V)
}

// StartSigning initializes a new signing session
func StartSigning(config *SigningConfig) (*SigningSession, error)

// ProcessMessage handles incoming message
func (s *SigningSession) ProcessMessage(incomingMsg []byte) ([]byte, error)

// GetOutgoingMessages returns pending messages
func (s *SigningSession) GetOutgoingMessages() ([]byte, error)

// IsComplete returns true if signing is done
func (s *SigningSession) IsComplete() bool

// GetSignature returns the final signature
func (s *SigningSession) GetSignature() (*SignatureResult, error)

// ============================================================
// E2E ENCRYPTION
// ============================================================

// GenerateKeyPair creates a new X25519 key pair for E2E encryption
func GenerateKeyPair() (publicKey []byte, privateKey []byte, err error)

// ComputeSharedSecret derives shared secret using ECDH
func ComputeSharedSecret(privateKey, peerPublicKey []byte) ([]byte, error)

// Encrypt encrypts data using ChaCha20-Poly1305
func Encrypt(sharedSecret, plaintext []byte) ([]byte, error)

// Decrypt decrypts data using ChaCha20-Poly1305
func Decrypt(sharedSecret, ciphertext []byte) ([]byte, error)
```

#### Kotlin Wrapper

```kotlin
// TssWrapper.kt - Kotlin interface to Go library

package com.threshwallet.app.tss

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import tsslib.Tsslib  // Generated by Gomobile

/**
 * Kotlin wrapper around Gomobile TSS library
 */
class TssEngine {

    // ============================================================
    // KEYGEN
    // ============================================================

    suspend fun startKeyGen(
        partyId: String,
        partyIds: List<String>,
        threshold: Int
    ): KeyGenSession = withContext(Dispatchers.Default) {
        val config = Tsslib.newKeyGenConfig().apply {
            this.partyID = partyId
            this.partyIDs = partyIds.joinToString(",")
            this.threshold = threshold.toLong()
            this.totalParties = partyIds.size.toLong()
        }

        val session = Tsslib.startKeyGen(config)
            ?: throw TssException("Failed to start KeyGen")

        KeyGenSession(session)
    }

    // ============================================================
    // SIGNING
    // ============================================================

    suspend fun startSigning(
        partyId: String,
        partyIds: List<String>,
        shareData: ByteArray,
        messageHash: ByteArray
    ): SigningSession = withContext(Dispatchers.Default) {
        val config = Tsslib.newSigningConfig().apply {
            this.partyID = partyId
            this.partyIDs = partyIds.joinToString(",")
            this.shareData = shareData
            this.messageHash = messageHash
        }

        val session = Tsslib.startSigning(config)
            ?: throw TssException("Failed to start Signing")

        SigningSession(session)
    }

    // ============================================================
    // E2E ENCRYPTION
    // ============================================================

    fun generateKeyPair(): E2EKeyPair {
        val result = Tsslib.generateKeyPair()
        return E2EKeyPair(
            publicKey = result.publicKey,
            privateKey = result.privateKey
        )
    }

    fun encrypt(sharedSecret: ByteArray, plaintext: ByteArray): ByteArray {
        return Tsslib.encrypt(sharedSecret, plaintext)
    }

    fun decrypt(sharedSecret: ByteArray, ciphertext: ByteArray): ByteArray {
        return Tsslib.decrypt(sharedSecret, ciphertext)
    }
}

/**
 * Wrapper for KeyGen session with Kotlin-friendly API
 */
class KeyGenSession internal constructor(
    private val goSession: tsslib.KeyGenSession
) {
    suspend fun processMessage(message: ByteArray): List<OutgoingMessage> =
        withContext(Dispatchers.Default) {
            val result = goSession.processMessage(message)
            parseOutgoingMessages(result)
        }

    fun isComplete(): Boolean = goSession.isComplete()

    suspend fun getResult(): KeyGenResult = withContext(Dispatchers.Default) {
        val goResult = goSession.result
            ?: throw TssException("KeyGen not complete")

        KeyGenResult(
            shareData = goResult.shareData,
            publicKey = goResult.publicKey,
            ethAddress = goResult.ethAddress
        )
    }

    private fun parseOutgoingMessages(json: ByteArray): List<OutgoingMessage> {
        // Parse JSON array of messages
        // ...
    }
}

// Similar wrapper for SigningSession...
```

#### Tasks

```
□ Task 2.1: Go Module Setup
  ├── Create tss-mobile Go module
  ├── Import bnb-chain/tss-lib
  ├── Design exported API (Gomobile compatible types only)
  └── Write unit tests for Go code

□ Task 2.2: Build Pipeline
  ├── Create Makefile for gomobile bind
  ├── Set up CI/CD for .aar generation
  ├── Configure Android project to use local .aar
  └── Test on multiple Android versions (API 24+)

□ Task 2.3: KeyGen Integration
  ├── Create TssEngine Kotlin wrapper
  ├── Create KeyGenSession wrapper
  ├── Integrate with existing KeyGenUseCase
  ├── Update KeyGenRepository to use local computation
  └── Test full KeyGen flow

□ Task 2.4: Signing Integration
  ├── Create SigningSession wrapper
  ├── Integrate with existing SigningUseCase
  ├── Update SigningRepository
  └── Test full Signing flow

□ Task 2.5: E2E Encryption
  ├── Implement key exchange on device registration
  ├── Store E2E keys in Android Keystore
  ├── Encrypt all relay messages
  └── Test E2E encryption/decryption

□ Task 2.6: Message Coordination
  ├── Implement WebSocket client
  ├── Handle message routing
  ├── Implement retry logic
  └── Handle offline scenarios
```

#### Deliverables
- [ ] tsslib.aar built and integrated
- [ ] KeyGen working entirely on-device
- [ ] Signing working entirely on-device
- [ ] E2E encryption for all relay messages

---

### Phase 3: Security Hardening (Week 9-10)

#### Objective
Production-grade security and infrastructure

#### Tasks

```
□ Task 3.1: HTTPS/TLS
  ├── Obtain SSL certificate (Let's Encrypt)
  ├── Configure HTTPS on backend
  ├── Implement certificate pinning on Android
  └── Force HTTPS, reject HTTP

□ Task 3.2: Authentication
  ├── Implement JWT authentication
  ├── Add refresh token rotation
  ├── Implement device attestation (SafetyNet/Play Integrity)
  └── Add rate limiting

□ Task 3.3: Android Keystore Integration
  ├── Store key shares in Keystore (not SharedPreferences)
  ├── Require user authentication for key access
  ├── Implement key backup strategy
  └── Handle Keystore unavailability gracefully

□ Task 3.4: Audit & Penetration Testing
  ├── Code security review
  ├── Dependency vulnerability scan
  ├── API security testing
  └── Document security measures

□ Task 3.5: Monitoring & Logging
  ├── Add structured logging
  ├── Implement error tracking (Sentry)
  ├── Add performance monitoring
  └── Create operational runbook
```

#### Deliverables
- [ ] HTTPS with certificate pinning
- [ ] JWT authentication system
- [ ] Hardware-backed key storage
- [ ] Security audit report

---

## Technical Implementation

### Gomobile Build Instructions

#### Prerequisites

```bash
# Install Go (1.21 or later)
brew install go

# Install Android SDK and NDK
# Via Android Studio or:
sdkmanager "ndk;25.2.9519653"

# Set environment variables
export ANDROID_HOME=$HOME/Library/Android/sdk
export ANDROID_NDK_HOME=$ANDROID_HOME/ndk/25.2.9519653

# Install gomobile
go install golang.org/x/mobile/cmd/gomobile@latest
go install golang.org/x/mobile/cmd/gobind@latest

# Initialize gomobile
gomobile init
```

#### Build .aar

```bash
cd tss-mobile

# Build for Android
gomobile bind -target=android -o tsslib.aar -androidapi 24 .

# The output tsslib.aar contains:
# - Compiled Go code for arm64, arm, x86, x86_64
# - JNI bindings
# - Java/Kotlin interface classes
```

#### Integrate into Android

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(files("libs/tsslib.aar"))
}
```

### E2E Encryption Protocol

```
Device A                                              Device B
────────                                              ────────

1. Generate X25519 key pair                    1. Generate X25519 key pair
   (pkA, skA)                                     (pkB, skB)

2. Register with relay:                        2. Register with relay:
   POST /relay/register                           POST /relay/register
   {deviceId: "A", publicKey: pkA}               {deviceId: "B", publicKey: pkB}

3. To send message to B:
   a. Fetch B's public key from relay
   b. Compute shared secret:
      ss = X25519(skA, pkB)
   c. Derive encryption key:
      key = HKDF(ss, "e2e-encryption")
   d. Encrypt message:
      ct = ChaCha20-Poly1305(key, msg)
   e. Send to relay:
      POST /relay/send {to: "B", payload: ct}

                                               4. Receive message from A:
                                                  a. Compute shared secret:
                                                     ss = X25519(skB, pkA)
                                                  b. Derive encryption key:
                                                     key = HKDF(ss, "e2e-encryption")
                                                  c. Decrypt message:
                                                     msg = ChaCha20-Poly1305.Open(key, ct)
```

### WebSocket Message Protocol

```json
// Client → Server: Subscribe to messages
{
    "type": "subscribe",
    "deviceId": "device1",
    "authToken": "jwt-token-here"
}

// Server → Client: New message notification
{
    "type": "message",
    "sessionId": "session-123",
    "from": "device2",
    "payload": "base64-encrypted-data",
    "round": 2,
    "timestamp": 1701388800
}

// Client → Server: Acknowledge receipt
{
    "type": "ack",
    "messageId": "msg-456"
}

// Server → Client: Session event
{
    "type": "session_event",
    "sessionId": "session-123",
    "event": "party_joined",  // or "party_left", "completed", "failed"
    "partyId": "device2"
}
```

---

## Risk Assessment

### Technical Risks

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|------------|
| **Gomobile compatibility issues** | Medium | High | Early PoC, fallback to pure Kotlin implementation |
| **APK size too large** | Low | Medium | ProGuard optimization, split APKs |
| **Battery drain from crypto** | Medium | Medium | Batch operations, background restrictions |
| **WebSocket disconnections** | High | Low | Fallback to polling, auto-reconnect |
| **Multi-device sync issues** | High | High | Robust state machine, timeout handling |
| **Android Keystore unavailability** | Low | High | Graceful degradation to EncryptedSharedPrefs |

### Security Risks

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|------------|
| **E2E key compromise** | Low | Critical | Hardware-backed storage, key rotation |
| **Man-in-the-middle** | Low | High | Certificate pinning, E2E encryption |
| **Replay attacks** | Medium | Medium | Nonces, timestamps, session binding |
| **Denial of service on relay** | Medium | Medium | Rate limiting, DDoS protection |

### Operational Risks

| Risk | Probability | Impact | Mitigation |
|------|-------------|--------|------------|
| **Extended development timeline** | High | Medium | Phased approach, MVP for each phase |
| **Team skill gap (Go + Android)** | Medium | Medium | Training, documentation |
| **Backward compatibility breaks** | Medium | High | Feature flags, gradual rollout |

---

## Timeline Estimation

### Optimistic Timeline (Full-time, 1 developer)

| Phase | Duration | Dependencies |
|-------|----------|--------------|
| Phase 0: Preparation | 2 weeks | None |
| Phase 1: Backend Refactor | 2 weeks | Phase 0 |
| Phase 2: Android TSS Engine | 4 weeks | Phase 0, 1 |
| Phase 3: Security Hardening | 2 weeks | Phase 2 |
| **Total** | **10 weeks** | |

### Realistic Timeline (Part-time or learning curve)

| Phase | Duration | Notes |
|-------|----------|-------|
| Phase 0: Preparation | 3-4 weeks | Gomobile learning curve |
| Phase 1: Backend Refactor | 3-4 weeks | WebSocket complexity |
| Phase 2: Android TSS Engine | 6-8 weeks | Integration challenges |
| Phase 3: Security Hardening | 3-4 weeks | Testing and audit |
| **Total** | **15-20 weeks** | |

---

## Success Metrics

### Phase 0 Complete When:
- [ ] Can build .aar from Go code
- [ ] Can call Go function from Kotlin
- [ ] E2E encryption spec documented

### Phase 1 Complete When:
- [ ] Backend relay API functional
- [ ] WebSocket server operational
- [ ] Messages persist in database
- [ ] Old API still works (backward compat)

### Phase 2 Complete When:
- [ ] KeyGen completes entirely on Android
- [ ] Signing completes entirely on Android
- [ ] E2E encryption on all relay messages
- [ ] No key material ever sent to server

### Phase 3 Complete When:
- [ ] HTTPS with certificate pinning
- [ ] JWT authentication
- [ ] Key shares in Android Keystore
- [ ] Security audit passed

### Production Ready When:
- [ ] All phases complete
- [ ] Load testing passed (100+ concurrent sessions)
- [ ] 99.9% uptime for relay server
- [ ] Recovery procedures documented
- [ ] Incident response plan in place

---

## Appendix

### A. Useful Resources

**Gomobile:**
- Official Guide: https://pkg.go.dev/golang.org/x/mobile/cmd/gomobile
- Tutorial: https://github.com/nicholasjackson/building-microservices-youtube/tree/master/gomobile

**TSS Library:**
- bnb-chain/tss-lib: https://github.com/bnb-chain/tss-lib
- Technical Paper: https://eprint.iacr.org/2019/114.pdf

**E2E Encryption:**
- X25519: https://www.rfc-editor.org/rfc/rfc7748
- ChaCha20-Poly1305: https://www.rfc-editor.org/rfc/rfc8439

**Android Security:**
- Android Keystore: https://developer.android.com/training/articles/keystore
- SafetyNet: https://developer.android.com/training/safetynet

### B. Glossary

| Term | Definition |
|------|------------|
| **MPC** | Multi-Party Computation - Cryptographic technique where multiple parties jointly compute a function |
| **TSS** | Threshold Signature Scheme - Type of MPC for generating signatures |
| **E2E** | End-to-End Encryption - Only sender and recipient can read messages |
| **ECDH** | Elliptic Curve Diffie-Hellman - Key exchange protocol |
| **Gomobile** | Go tool for building mobile applications |
| **Relay** | Server that forwards messages without reading them |

### C. Document History

| Version | Date | Author | Changes |
|---------|------|--------|---------|
| 1.0.0 | 2024-11-30 | Claude | Initial document |

---

**End of Document**
