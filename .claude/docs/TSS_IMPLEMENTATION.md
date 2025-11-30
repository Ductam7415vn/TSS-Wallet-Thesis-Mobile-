# TSS Implementation Guide

## What is TSS (Threshold Signature Scheme)?

TSS is a cryptographic protocol that allows multiple parties to jointly generate and use a private key without ever reconstructing it in a single location. This provides enhanced security for cryptocurrency wallets.

### 2-of-3 Configuration

```
┌─────────┐    ┌─────────┐    ┌─────────┐
│ Device1 │    │ Device2 │    │ Device3 │
│ (Share1)│    │ (Share2)│    │ (Share3)│
└─────────┘    └─────────┘    └─────────┘
     │              │              │
     └──────────────┼──────────────┘
                    │
              Need 2 of 3 to sign
```

- **Threshold (t)**: 2 - minimum shares needed to sign
- **Parties (n)**: 3 - total number of shares
- Any 2 devices can sign a transaction
- No single device has the complete private key

---

## TSS Flow Overview

### Phase 1: Key Generation (KeyGen)

```
┌─────────────────────────────────────────────────────────────┐
│                    KEY GENERATION FLOW                       │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Device1          Backend           Device2       Device3   │
│     │                │                  │            │       │
│     │──Start KeyGen─►│                  │            │       │
│     │                │◄──Start KeyGen───│            │       │
│     │                │◄──Start KeyGen────────────────│       │
│     │                │                  │            │       │
│     │◄──Messages─────│──Messages───────►│            │       │
│     │                │──Messages────────────────────►│       │
│     │                │                  │            │       │
│     │  [Process]     │                  │ [Process]  │[Proc] │
│     │                │                  │            │       │
│     │──Send Msg─────►│                  │            │       │
│     │                │◄──Send Msg───────│            │       │
│     │                │◄──Send Msg────────────────────│       │
│     │                │                  │            │       │
│     │    ... (multiple rounds) ...      │            │       │
│     │                │                  │            │       │
│     │◄──Share1───────│                  │            │       │
│     │                │──Share2─────────►│            │       │
│     │                │──Share3──────────────────────►│       │
│     │                │                  │            │       │
└─────────────────────────────────────────────────────────────┘
```

### Phase 2: Signing (Future Implementation)

```
┌─────────────────────────────────────────────────────────────┐
│                      SIGNING FLOW                            │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Device1          Backend           Device2                  │
│     │                │                  │                    │
│     │──Start Sign───►│                  │                    │
│     │                │◄──Join Sign──────│                    │
│     │                │                  │                    │
│     │◄──Messages─────│──Messages───────►│                    │
│     │                │                  │                    │
│     │  [Partial Sig] │                  │ [Partial Sig]      │
│     │                │                  │                    │
│     │──Partial──────►│◄──Partial────────│                    │
│     │                │                  │                    │
│     │◄──Final Sig────│──Final Sig──────►│                    │
│     │                │                  │                    │
└─────────────────────────────────────────────────────────────┘
```

---

## Implementation Details

### Key Files

| File | Purpose |
|------|---------|
| `config/AppConfig.kt` | TSS configuration parameters |
| `domain/model/tss/KeyShare.kt` | Key share domain model |
| `domain/model/tss/KeyGenSession.kt` | Session information |
| `domain/repository/tss/KeyGenRepository.kt` | Repository interface |
| `domain/usecase/tss/KeyGenUseCase.kt` | KeyGen business logic |
| `data/remote/api/tss/KeyGenApiService.kt` | API endpoints |
| `data/remote/dto/tss/KeyGenDtos.kt` | Request/Response DTOs |
| `data/repository/tss/KeyGenRepositoryImpl.kt` | Repository implementation |
| `data/local/keystore/KeyStoreManager.kt` | Encrypted key storage |

---

## API Endpoints

### Health Check

```http
GET /health

Response:
{
    "status": "ok"
}
```

### Start KeyGen Session

```http
POST /keygen/start
Content-Type: application/json

{
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"]
}

Response:
{
    "sessionId": "session_123456",
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"],
    "status": "created"
}
```

### Get Session Status

```http
GET /keygen/{sessionId}/status

Response:
{
    "sessionId": "session_123456",
    "status": "in_progress",  // or "completed", "failed"
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"],
    "completedParties": 1
}
```

### Get Messages (Polling)

```http
GET /keygen/{sessionId}/messages?partyId=device1

Response:
{
    "messages": ["base64_encoded_msg_1", "base64_encoded_msg_2"],
    "status": "in_progress",
    "roundNum": 2
}
```

### Send Message

```http
POST /keygen/{sessionId}/message
Content-Type: application/json

{
    "partyId": "device1",
    "message": "base64_encoded_message"
}

Response:
{
    "status": "ok"
}
```

### Get Completed Share

```http
GET /keygen/{sessionId}/share/{partyId}

Response:
{
    "partyId": "device1",
    "share": "encrypted_share_data",
    "status": "completed"
}
```

---

## Data Models

### KeyShare (Domain)

```kotlin
data class KeyShare(
    val partyId: String,           // "device1"
    val walletId: String,          // "wallet1"
    val threshold: Int,            // 2
    val parties: Int,              // 3
    val shareData: String,         // Encrypted share
    val publicAddress: String,     // Bitcoin address
    val createdAt: Long            // Timestamp
)
```

### KeyGenSession (Domain)

```kotlin
data class KeyGenSession(
    val sessionId: String,
    val threshold: Int,
    val parties: Int,
    val partyIds: List<String>,
    val status: String,
    val completedParties: Int
)
```

---

## KeyGenUseCase Flow

```kotlin
suspend fun executeKeyGen(
    partyId: String,
    walletId: String,
    threshold: Int = 2,
    parties: Int = 3,
    partyIds: List<String>,
    onProgress: (Int) -> Unit
): Result<KeyShare> {

    // Step 1: Health check (5%)
    repository.healthCheck()

    // Step 2: Start session (10-20%)
    val session = repository.startKeyGen(threshold, parties, partyIds)

    // Step 3: Poll and relay messages (20-80%)
    while (!timeout) {
        val messages = repository.getMessages(sessionId, partyId)
        // Process messages...

        val status = repository.getStatus(sessionId)
        if (status.status == "completed") break

        delay(POLL_INTERVAL_MS)
    }

    // Step 4: Download share (85-100%)
    val share = repository.getShare(sessionId, partyId)

    // Step 5: Save locally
    repository.saveKeyShare(keyShare)

    return Result.success(keyShare)
}
```

---

## Encrypted Storage

### KeyStoreManager

Uses `EncryptedSharedPreferences` with AES-256-GCM encryption:

```kotlin
private val masterKey = MasterKey.Builder(context)
    .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
    .build()

private val encryptedPrefs = EncryptedSharedPreferences.create(
    context,
    "tss_keystore",
    masterKey,
    EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
    EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
)
```

### Storage Operations

```kotlin
// Save
fun saveKeyShare(keyShare: KeyShare): Result<Unit>

// Get single
fun getKeyShare(partyId: String): Result<KeyShare?>

// Check exists
fun hasKeyShare(partyId: String): Boolean

// Get all
fun getAllKeyShares(): Result<List<KeyShare>>

// Delete
fun deleteKeyShare(partyId: String): Result<Unit>

// Clear all
fun clearAllKeyShares(): Result<Unit>
```

---

## UI States

### SetupState

```kotlin
sealed class SetupState {
    object Idle : SetupState()

    data class HasExistingKey(
        val keyShare: KeyShare
    ) : SetupState()

    data class KeyGenInProgress(
        val progress: Int  // 0-100
    ) : SetupState()

    data class KeyGenSuccess(
        val keyShare: KeyShare
    ) : SetupState()

    data class KeyGenFailed(
        val error: String
    ) : SetupState()
}
```

### UI Flow

```
App Start
    │
    ▼
Check Existing Key ──Yes──► HasExistingKey
    │                           │
    No                          │
    │                           ▼
    ▼                      Show Details
   Idle                    [Continue]
    │
    │ Click "Start KeyGen"
    ▼
KeyGenInProgress
    │
    │ Progress updates
    ▼
Success ─────────────► KeyGenFailed
    │                      │
    ▼                      ▼
Show Details           Show Error
[Continue]             [Retry]
```

---

## Configuration

### AppConfig.kt

```kotlin
object AppConfig {
    // Backend URL
    const val BACKEND_URL = "http://10.0.2.2:8080"  // Emulator

    // TSS Configuration
    const val DEFAULT_THRESHOLD = 2
    const val DEFAULT_PARTIES = 3
    const val DEFAULT_PARTY_IDS = "device1,device2,device3"

    // Timeouts
    const val CONNECT_TIMEOUT = 10_000L   // 10s
    const val READ_TIMEOUT = 30_000L      // 30s
    const val WRITE_TIMEOUT = 30_000L     // 30s

    // Polling
    const val POLL_INTERVAL_MS = 500L     // 0.5s
    const val POLL_TIMEOUT_MS = 300_000L  // 5 minutes
}
```

---

## Error Handling

### Common Errors

| Error | Cause | Solution |
|-------|-------|----------|
| `Backend not reachable` | Server down | Start backend |
| `Connection refused` | Wrong URL | Check AppConfig |
| `Timeout` | Slow network | Increase timeout |
| `Session expired` | Too long | Restart KeyGen |
| `Invalid party ID` | Wrong ID | Check party IDs |

### Error Responses

```kotlin
Result.failure(Exception("Backend not reachable: ${error.message}"))
Result.failure(Exception("Failed to start session"))
Result.failure(Exception("KeyGen timeout after 300s"))
```

---

## Testing

### Manual Testing

1. Start backend server
2. Run app on emulator
3. Click "Start KeyGen"
4. Watch Logcat for progress
5. Verify success/error state

### Expected Logs

```
D/KeyGenUseCase: Starting KeyGen for device1
D/KeyGenUseCase: Session created: session_123
D/KeyGenUseCase: Polling... (0s)
D/KeyGenUseCase: Party device1 received 2 messages
D/KeyGenUseCase: Polling... (1s)
...
D/KeyGenUseCase: KeyGen session completed!
D/KeyGenUseCase: KeyShare saved!
```

---

## Future Enhancements

### TODO List

- [ ] Implement actual TSS library integration
- [ ] Add signing protocol
- [ ] Multi-device simulation
- [ ] Bitcoin address derivation
- [ ] Transaction creation
- [ ] QR code for key share backup
- [ ] Biometric authentication
- [ ] Key rotation protocol
