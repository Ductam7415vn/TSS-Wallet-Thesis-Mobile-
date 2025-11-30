# Android Client - API Specification v2.2

> **Purpose:** This document describes all API endpoints that the Android client expects from the backend.
> Use this to verify compatibility between Android and Backend implementations.

**Last Updated:** November 30, 2024
**Android App Version:** 2.2 (Backend v4.0.0 Compatible)
**Backend Version:** 4.0.0-Production
**Status:** ✅ KeyGen Ready | ✅ Signing Ready | ✅ Verify Ready | ✅ Multi-Network Ready

---

## Version History

| Version | Date | Changes |
|---------|------|---------|
| 2.2 | Nov 30, 2024 | **Backend v4.0.0 compatibility**: Multi-network support, status mapping, SignatureResponse updates |
| 2.1 | Nov 30, 2024 | Added Verify UI, Keccak256 hashing, timeout fixes |
| 2.0 | Nov 30, 2024 | Added Signing Protocol (Week 2-3) |
| 1.0 | Nov 29, 2024 | Initial KeyGen Protocol (Week 1) |

---

## Table of Contents

1. [Base Configuration](#base-configuration)
2. [API Endpoints Overview](#api-endpoints-overview)
3. [KeyGen Endpoints (Week 1)](#keygen-endpoints-week-1)
4. [Signing Endpoints (Week 2-3)](#signing-endpoints-week-2-3)
5. [Android Features](#android-features)
6. [Android Flow Diagrams](#android-flow-diagrams)
7. [Error Handling](#error-handling)
8. [Test Commands (cURL)](#test-commands-curl)
9. [File Locations](#file-locations)

---

## Base Configuration

```kotlin
// File: AppConfig.kt (v2.2 - Backend v4.0.0 Compatible)
object AppConfig {
    const val COMPATIBLE_BACKEND_VERSION = "4.0.0"
    const val BACKEND_URL = "http://192.168.100.171:8080"

    // TSS Configuration
    const val DEFAULT_THRESHOLD = 2
    const val DEFAULT_PARTIES = 3
    const val DEFAULT_PARTY_IDS = "device1,device2,device3"
    const val DEFAULT_PARTY_ID = "device1"  // This device

    // Network Timeouts
    const val CONNECT_TIMEOUT = 30_000L      // 30 seconds
    const val READ_TIMEOUT = 300_000L        // 5 minutes (for KeyGen)
    const val WRITE_TIMEOUT = 60_000L        // 1 minute

    // Polling Configuration
    const val POLL_INTERVAL_MS = 500L        // 0.5 seconds
    const val POLL_TIMEOUT_MS = 300_000L     // 5 minutes

    // Ethereum Networks (v2.2 - Multi-network support)
    object Ethereum {
        // Supported networks (matching Backend v4.0.0)
        val SEPOLIA = NetworkConfig(11155111L, "Sepolia Testnet", "https://rpc.sepolia.org")
        val GOERLI = NetworkConfig(5L, "Goerli Testnet", "https://rpc.ankr.com/eth_goerli")
        val MAINNET = NetworkConfig(1L, "Ethereum Mainnet", "https://eth.llamarpc.com")

        val CURRENT_NETWORK = SEPOLIA  // Default
    }
}
```

### Network Security Config (v2.1)

```xml
<!-- res/xml/network_security_config.xml -->
<network-security-config>
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="true">10.0.2.2</domain>
        <domain includeSubdomains="true">192.168.100.171</domain>
        <domain includeSubdomains="true">192.168.100.173</domain>
        <domain includeSubdomains="true">localhost</domain>
    </domain-config>
</network-security-config>
```

---

## API Endpoints Overview

### KeyGen Endpoints (Week 1) ✅

| # | Method | Endpoint | Description | Status |
|---|--------|----------|-------------|--------|
| 1 | GET | `/health` | Health check | ✅ Tested |
| 2 | POST | `/keygen/start` | Start KeyGen (synchronous) | ✅ Tested |
| 3 | GET | `/keygen/{sessionId}/status` | Get session status | ✅ Tested |
| 4 | GET | `/keygen/{sessionId}/share/{partyId}` | Get key share | ✅ Tested |

### Signing Endpoints (Week 2-3) ✅

| # | Method | Endpoint | Description | Status |
|---|--------|----------|-------------|--------|
| 5 | POST | `/signing/start` | Start signing session | ✅ Tested |
| 6 | GET | `/signing/{signingId}/status` | Get signing status | ✅ Ready |
| 7 | GET | `/signing/{signingId}/signature` | Get signature (r, s, v) | ✅ Tested |
| 8 | POST | `/signing/verify` | Verify signature | ✅ Tested |

---

## KeyGen Endpoints (Week 1)

### 1. Health Check

```
GET /health
```

**Response (200 OK):**
```json
{
    "status": "ok",
    "service": "tss-wallet-backend",
    "version": "2.0.0-mvp"
}
```

**Android DTO:**
```kotlin
@JsonClass(generateAdapter = true)
data class HealthResponse(
    @Json(name = "status") val status: String
)
```

---

### 2. Start KeyGen Session

```
POST /keygen/start
Content-Type: application/json
```

**Request Body:**
```json
{
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"]
}
```

**Response (200 OK):**
```json
{
    "sessionId": "session_1732869123456789",
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"],
    "status": "completed",
    "completedParties": 3,
    "createdAt": "2025-11-29T15:30:00Z",
    "message": "KeyGen completed successfully"
}
```

> **Note:** Backend runs KeyGen **synchronously**. When response returns, KeyGen is already completed (status: "completed").

**Android DTOs:**
```kotlin
// Request
@JsonClass(generateAdapter = true)
data class StartKeyGenRequest(
    @Json(name = "threshold") val threshold: Int,
    @Json(name = "parties") val parties: Int,
    @Json(name = "partyIds") val partyIds: List<String>
)

// Response
@JsonClass(generateAdapter = true)
data class StartKeyGenResponse(
    @Json(name = "sessionId") val sessionId: String,
    @Json(name = "threshold") val threshold: Int,
    @Json(name = "parties") val parties: Int,
    @Json(name = "partyIds") val partyIds: List<String>,
    @Json(name = "status") val status: String
)
```

**Timing:** ~2-3 minutes (synchronous)

---

### 3. Get KeyGen Status

```
GET /keygen/{sessionId}/status
```

**Path Parameters:**
| Parameter | Type | Description |
|-----------|------|-------------|
| sessionId | string | Session ID from /keygen/start |

**Response (200 OK):**
```json
{
    "sessionId": "session_1732869123456789",
    "status": "completed",
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"],
    "completedParties": 3,
    "createdAt": "2025-11-29T15:30:00Z"
}
```

**Status Values:**
| Status | Description |
|--------|-------------|
| `created` | Session created, not started |
| `in_progress` | KeyGen protocol running |
| `completed` | KeyGen finished successfully |
| `failed` | KeyGen failed |
| `error` | Error occurred |

---

### 4. Get Key Share

```
GET /keygen/{sessionId}/share/{partyId}
```

**Path Parameters:**
| Parameter | Type | Description |
|-----------|------|-------------|
| sessionId | string | Session ID |
| partyId | string | Party ID (e.g., "device1") |

**Response (200 OK):**
```json
{
    "partyId": "device1",
    "partyIndex": 0,
    "publicKey": "04a1b2c3d4e5f6...65bytes...hex",
    "ethAddress": "0x742d35Cc6634C0532925a3b844Bc9e7595f8dE12",
    "shareData": "base64EncodedShareData...",
    "status": "ready"
}
```

> **Important:** Android accepts both `shareData` and `share` field names for backward compatibility.

---

## Signing Endpoints (Week 2-3)

### 5. Start Signing Session

```
POST /signing/start
Content-Type: application/json
```

**Request Body:**
```json
{
    "keygenSessionId": "session_1732869123456789",
    "message": "a1b2c3d4e5f6789012345678901234567890123456789012345678901234abcd",
    "signerIds": ["device1", "device2"]
}
```

**Request Parameters:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| keygenSessionId | string | Yes | Session ID from completed KeyGen |
| message | string | Yes | 32-byte hash to sign (64 hex chars, **NO 0x prefix**) |
| signerIds | string[] | Yes | Parties participating (min: threshold) |

**Response (200 OK):**
```json
{
    "signingId": "signing_1732869200000000",
    "keygenSessionId": "session_1732869123456789",
    "signerIds": ["device1", "device2"],
    "status": "completed",
    "createdAt": "2025-11-29T16:00:00Z",
    "message": "Signing completed successfully"
}
```

**Timing:** ~30-60 seconds (synchronous)

**Error Responses:**
| HTTP Code | Error | Cause |
|-----------|-------|-------|
| 400 | message must be hex-encoded | Invalid hex string |
| 400 | message must be 32 bytes | Wrong message length |
| 400 | signerIds must have at least 2 parties | Not enough signers |
| 404/500 | keygen session not found | Invalid keygenSessionId or backend restarted |
| 400 | keygen session not completed | KeyGen not finished |
| 400 | signer not found in keygen session | Invalid signer ID |

---

### 6. Get Signing Status

```
GET /signing/{signingId}/status
```

**Response (200 OK):**
```json
{
    "signingId": "signing_1732869200000000",
    "keygenSessionId": "session_1732869123456789",
    "signerIds": ["device1", "device2"],
    "status": "completed",
    "completedSigners": 2,
    "createdAt": "2025-11-29T16:00:00Z"
}
```

**Status Values (Backend v4.0.0):**
| Backend Status | Android Enum | Description |
|----------------|--------------|-------------|
| `initialized` | `CREATED` | Session created, not started |
| `created` | `CREATED` | (Legacy) Session created |
| `in_progress` | `IN_PROGRESS` | Signing protocol running |
| `completed` | `COMPLETED` | Signature generated successfully |
| `ready` | `COMPLETED` | Signature ready for retrieval |
| `failed` | `FAILED` | Signing failed |
| `error` | `FAILED` | Error occurred |

> **Note:** Backend v4.0.0 uses `initialized` instead of `created`. Android v2.2 handles both.

---

### 7. Get Signature

```
GET /signing/{signingId}/signature
```

**Response (200 OK) - Backend v4.0.0:**
```json
{
    "signingId": "signing_1732869200000000",
    "r": "fc385cd88ae36711bd3854c92783e8f20ecceef0e03b72b1ab17c3d6d1e92275",
    "s": "593f5c32cd97499ef9ca1234567890abcdef1234567890abcdef1234567890ab",
    "v": 28,
    "signature": "fc385cd88ae36711bd3854c92783e8f20ecceef0e03b72b1ab17c3d6d1e92275593f5c32cd97499ef9ca1234567890abcdef1234567890abcdef1234567890ab1c",
    "messageHash": "original_message_hash_64_hex_chars",
    "status": "ready"
}
```

**Response Fields:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| signingId | string | Yes | Signing session ID |
| r | string | Yes | R component (64 hex chars) |
| s | string | Yes | S component (64 hex chars) |
| v | int | Yes | Recovery ID (27 or 28) |
| signature | string | **New v4.0** | Combined r+s+v (130 hex chars) |
| messageHash | string | Optional | Original message hash |
| status | string | Yes | "ready" when available |

**Signature Format:**
```
┌────────────────┬────────────────┬───────┐
│    R (32)      │    S (32)      │ V (1) │
│   64 hex       │   64 hex       │ 2 hex │
└────────────────┴────────────────┴───────┘
Total: 65 bytes = 130 hex characters
```

**Android DTO (v2.2):**
```kotlin
@JsonClass(generateAdapter = true)
data class SignatureResponse(
    @Json(name = "signingId") val signingId: String,
    @Json(name = "r") val r: String,
    @Json(name = "s") val s: String,
    @Json(name = "v") val v: Int,
    @Json(name = "signature") val signature: String? = null,  // NEW: Backend v4.0
    @Json(name = "messageHash") val messageHash: String? = null,
    @Json(name = "status") val status: String,
    @Json(name = "error") val error: String? = null
) {
    fun toHex(): String {
        // Use backend's combined signature if available
        signature?.let { sig ->
            val cleanSig = sig.removePrefix("0x")
            if (cleanSig.length == 130) return cleanSig
        }
        // Otherwise construct from components
        val vHex = String.format("%02x", v)
        return r + s + vHex
    }

    fun toEthereumFormat(): String = "0x${toHex()}"
}
```

---

### 8. Verify Signature

```
POST /signing/verify
Content-Type: application/json
```

**Request Body:**
```json
{
    "keygenSessionId": "session_1732869123456789",
    "message": "a1b2c3d4e5f6789012345678901234567890123456789012345678901234abcd",
    "signature": "fc385cd88ae36711bd38...130_hex_chars_total...1c"
}
```

**Request Parameters:**
| Field | Type | Required | Description |
|-------|------|----------|-------------|
| keygenSessionId | string | Yes | Session ID (for public key lookup) |
| message | string | Yes | Original message hash (64 hex chars, **NO 0x prefix**) |
| signature | string | Yes | Full signature r+s+v (130 hex chars, **NO 0x prefix**) |

**Response (200 OK):**
```json
{
    "valid": true,
    "message": "a1b2c3d4e5f6789012345678901234567890123456789012345678901234abcd"
}
```

---

## Android Features

### Message Hashing (v2.1)

Android uses **Keccak256** (BouncyCastle) for Ethereum-compatible message hashing:

```kotlin
// SigningUseCase.kt
private fun hashMessage(message: String): String {
    // Ethereum personal_sign prefix
    val prefix = "\u0019Ethereum Signed Message:\n${message.length}"
    val fullMessage = prefix + message

    // Hash with Keccak256
    val hash = keccak256(fullMessage.toByteArray())

    // Return as 64 hex chars (no 0x prefix)
    return hash.joinToString("") { String.format("%02x", it) }
}

private fun keccak256(data: ByteArray): ByteArray {
    val keccak = org.bouncycastle.crypto.digests.KeccakDigest(256)
    keccak.update(data, 0, data.size)
    val hash = ByteArray(32)
    keccak.doFinal(hash, 0)
    return hash
}
```

**Dependencies (build.gradle.kts):**
```kotlin
implementation("org.bouncycastle:bcprov-jdk15on:1.70")
```

### Verify Signature UI (v2.1)

After signing, user can tap "Verify Signature" button to confirm validity:

```kotlin
// SigningViewModel.kt
sealed class VerifyState {
    data object Idle : VerifyState()
    data object Verifying : VerifyState()
    data object Valid : VerifyState()      // Signature is valid!
    data object Invalid : VerifyState()    // Signature is invalid
    data class Error(val message: String) : VerifyState()
}

fun verifySignature(signature: Signature) {
    viewModelScope.launch {
        _verifyState.value = VerifyState.Verifying

        val result = signingUseCase.verifySignature(
            keygenSessionId = keygenSessionId,
            messageHash = signature.messageHash,
            signature = signature.toHex()  // No 0x prefix!
        )

        _verifyState.value = if (result.getOrNull() == true) {
            VerifyState.Valid
        } else {
            VerifyState.Invalid
        }
    }
}
```

---

## Android Flow Diagrams

### Complete Flow (Week 1 + Week 2-3)

```
┌─────────────────────────────────────────────────────────────┐
│                 COMPLETE TSS WALLET FLOW                     │
└─────────────────────────────────────────────────────────────┘

┌─────────────────────────────────────────────────────────────┐
│ WEEK 1: KEY GENERATION                                       │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  1. POST /keygen/start                                       │
│     → Wait 2-3 minutes                                       │
│     → Get sessionId                                          │
│                                                              │
│  2. GET /keygen/{sessionId}/share/device1                   │
│     → Get ethAddress, shareData                              │
│                                                              │
│  3. Save to EncryptedSharedPreferences:                     │
│     - sessionId ← IMPORTANT for signing!                    │
│     - shareData                                              │
│     - ethAddress                                             │
│                                                              │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│ WEEK 2-3: SIGNING                                            │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  1. User enters message: "Hello World"                       │
│                                                              │
│  2. Android hashes message (Keccak256):                     │
│     → "\x19Ethereum Signed Message:\n11Hello World"          │
│     → keccak256 → 64 hex chars                               │
│                                                              │
│  3. POST /signing/start                                      │
│     Body: {keygenSessionId, message: hash, signerIds}        │
│     → Wait 30-60 seconds                                     │
│     → Get signingId                                          │
│                                                              │
│  4. GET /signing/{signingId}/signature                       │
│     → Get r, s, v, messageHash                               │
│                                                              │
│  5. Display signature to user                                │
│     → r: fc385cd88ae36711bd38...                            │
│     → s: 593f5c32cd97499ef9ca...                            │
│     → v: 28                                                  │
│     → Full: 0xfc385cd88ae36711bd38...1c                     │
│                                                              │
│  6. POST /signing/verify (optional)                          │
│     Body: {keygenSessionId, message: hash, signature}        │
│     → Response: {valid: true}                                │
│     → Show "Signature is VALID!" to user                     │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

---

## Error Handling

### HTTP Status Codes

| Code | Meaning | Android Action |
|------|---------|----------------|
| 200 | Success | Process response |
| 400 | Bad Request | Show validation error |
| 404 | Not Found | Session/Signing ID invalid |
| 500 | Server Error | Show error, may need re-KeyGen |
| Timeout | No response | Retry with exponential backoff |

### Common Errors & Solutions

| Error | Cause | Solution |
|-------|-------|----------|
| "keygen session not found" | Backend restarted | Run KeyGen again |
| "message must be hex-encoded" | Invalid message format | Use Keccak256 hash |
| "message must be 32 bytes" | Wrong hash length | Ensure 64 hex chars |
| "CLEARTEXT communication not permitted" | Missing network config | Add IP to network_security_config.xml |
| Timeout | Read timeout too short | Increase READ_TIMEOUT to 5 minutes |

---

## Test Commands (cURL)

### Complete Test Script

```bash
#!/bin/bash
# test_tss_complete.sh
# Updated for v2.1

BASE_URL="http://192.168.100.171:8080"

echo "=== TSS Wallet Complete Test v2.1 ==="
echo "Backend: $BASE_URL"
echo ""

# 1. Health
echo "1. Health Check..."
curl -s $BASE_URL/health | jq .
echo ""

# 2. KeyGen (wait 2-3 minutes)
echo "2. Starting KeyGen (2-3 minutes)..."
KEYGEN=$(curl -s -X POST $BASE_URL/keygen/start \
  -H "Content-Type: application/json" \
  -d '{"threshold":2,"parties":3,"partyIds":["device1","device2","device3"]}')
echo $KEYGEN | jq .
SESSION_ID=$(echo $KEYGEN | jq -r '.sessionId')
echo "Session ID: $SESSION_ID"
echo ""

# 3. Get Share
echo "3. Getting key share..."
curl -s $BASE_URL/keygen/$SESSION_ID/share/device1 | jq .
echo ""

# 4. Signing (wait 30-60 seconds)
# Note: Message must be 64 hex chars (32 bytes), no 0x prefix
MESSAGE="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"
echo "4. Starting Signing (30-60 seconds)..."
SIGNING=$(curl -s -X POST $BASE_URL/signing/start \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\":\"$SESSION_ID\",\"message\":\"$MESSAGE\",\"signerIds\":[\"device1\",\"device2\"]}")
echo $SIGNING | jq .
SIGNING_ID=$(echo $SIGNING | jq -r '.signingId')
echo "Signing ID: $SIGNING_ID"
echo ""

# 5. Get Signature
echo "5. Getting signature..."
SIG_RESPONSE=$(curl -s $BASE_URL/signing/$SIGNING_ID/signature)
echo $SIG_RESPONSE | jq .
R=$(echo $SIG_RESPONSE | jq -r '.r')
S=$(echo $SIG_RESPONSE | jq -r '.s')
V=$(echo $SIG_RESPONSE | jq -r '.v')
# Convert v to hex
V_HEX=$(printf "%02x" $V)
SIGNATURE="${R}${S}${V_HEX}"
echo "Full Signature: $SIGNATURE"
echo ""

# 6. Verify
echo "6. Verifying signature..."
curl -s -X POST $BASE_URL/signing/verify \
  -H "Content-Type: application/json" \
  -d "{\"keygenSessionId\":\"$SESSION_ID\",\"message\":\"$MESSAGE\",\"signature\":\"$SIGNATURE\"}" | jq .
echo ""

echo "=== Test Complete ==="
```

---

## File Locations

### Android Project Structure (v2.1)

```
app/src/main/java/com/threshwallet/app/
├── config/
│   └── AppConfig.kt                        # Timeouts updated v2.1
│
├── data/
│   ├── remote/
│   │   ├── api/tss/
│   │   │   ├── KeyGenApiService.kt         # KeyGen Retrofit interface
│   │   │   └── SigningApiService.kt        # Signing Retrofit interface
│   │   └── dto/tss/
│   │       ├── KeyGenDtos.kt               # KeyGen DTOs
│   │       └── SigningDtos.kt              # Signing DTOs + Verify
│   └── repository/tss/
│       ├── KeyGenRepositoryImpl.kt
│       └── SigningRepositoryImpl.kt
│
├── domain/
│   ├── model/tss/
│   │   ├── KeyShare.kt                     # + sessionId field
│   │   ├── SigningSession.kt
│   │   └── Signature.kt                    # + messageHash field
│   ├── repository/tss/
│   │   ├── KeyGenRepository.kt
│   │   └── SigningRepository.kt            # + verifySignature()
│   └── usecase/tss/
│       ├── KeyGenUseCase.kt
│       └── SigningUseCase.kt               # + keccak256() v2.1
│
├── presentation/
│   └── features/
│       ├── setup/
│       │   ├── screen/SetupScreen.kt
│       │   └── viewmodel/SetupViewModel.kt
│       ├── signing/
│       │   ├── screen/SigningScreen.kt     # + VerifySection v2.1
│       │   └── viewmodel/SigningViewModel.kt # + VerifyState v2.1
│       └── wallet/
│           ├── screen/WalletScreen.kt
│           └── viewmodel/WalletViewModel.kt
│
├── di/
│   ├── NetworkModule.kt
│   └── RepositoryModule.kt
│
└── res/xml/
    └── network_security_config.xml         # + IP addresses v2.1

docs/
├── ANDROID_API_SPEC.md                     # This file
├── BACKEND_REPORT.md                       # Backend documentation
└── MANUAL_TEST_CASES.md                    # Test cases v2.1

scripts/
└── test_signing.sh                         # Automated test script
```

---

## Summary

### What Android Expects (v2.1)

| Endpoint | Method | Status | Notes |
|----------|--------|--------|-------|
| `/health` | GET | ✅ Tested | Basic health check |
| `/keygen/start` | POST | ✅ Tested | Synchronous (2-3 min) |
| `/keygen/{sessionId}/status` | GET | ✅ Tested | Optional |
| `/keygen/{sessionId}/share/{partyId}` | GET | ✅ Tested | Get key share |
| `/signing/start` | POST | ✅ Tested | Synchronous (30-60s) |
| `/signing/{signingId}/status` | GET | ✅ Ready | Optional |
| `/signing/{signingId}/signature` | GET | ✅ Tested | Get (r, s, v) |
| `/signing/verify` | POST | ✅ Tested | Verify signature |

### Key Points for Backend

1. **Synchronous Operations:** Android expects `/keygen/start` and `/signing/start` to be synchronous

2. **Session ID Storage:** Android stores `sessionId` from KeyGen for use in Signing

3. **Message Format:**
   - Must be exactly 32 bytes (64 hex characters)
   - **NO `0x` prefix**
   - Android hashes user input with Keccak256

4. **Signature Format:**
   - Return r, s, v separately AND combined signature
   - Signature should be **130 hex chars** (r + s + v_hex)
   - **NO `0x` prefix** in API requests

5. **Session Persistence:** Backend currently stores sessions in memory - will lose them on restart

---

## What's New in v2.2 (Backend v4.0.0 Compatibility)

| Feature | Description |
|---------|-------------|
| **Multi-Network Support** | Sepolia, Goerli, and Mainnet configurations |
| **Status Mapping Fix** | Handle `initialized` status from Backend v4.0 |
| **SignatureResponse Update** | Added `signature` field (combined r+s+v) |
| **NetworkConfig Class** | New data class for network configuration |

## What's New in v2.1

| Feature | Description |
|---------|-------------|
| **Keccak256 Hashing** | User messages are properly hashed before signing |
| **Verify UI** | Button to verify signature after signing |
| **Timeout Fixes** | READ_TIMEOUT increased to 5 minutes for KeyGen |
| **Network Config** | Added more IPs to cleartext allowlist |
| **VerifyState** | New state management for verification flow |

---

## Backend v4.0.0 Migration Checklist

If upgrading from Android v2.1 to v2.2:

- [x] Update `SigningRepositoryImpl.parseStatus()` to handle `"initialized"` and `"ready"`
- [x] Update `SignatureResponse` DTO to include optional `signature` field
- [x] Update `AppConfig.kt` with multi-network support
- [x] Update documentation to reflect v4.0.0 compatibility

---

*Document generated: November 30, 2024*
*Android App Version: 2.2 (Backend v4.0.0 Compatible)*
*Compatibility: Backend v4.0.0-Production*
