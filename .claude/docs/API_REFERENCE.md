# API Reference

## Base Configuration

```kotlin
// config/AppConfig.kt
const val BACKEND_URL = "http://10.0.2.2:8080"  // Emulator
// const val BACKEND_URL = "http://192.168.1.100:8080"  // Real device
```

---

## Health Check

### Endpoint

```http
GET /health
```

### Response

```json
{
    "status": "ok"
}
```

### Kotlin

```kotlin
// KeyGenApiService.kt
@GET("/health")
suspend fun healthCheck(): Response<HealthResponse>

// HealthResponse.kt
@JsonClass(generateAdapter = true)
data class HealthResponse(
    val status: String
)
```

---

## KeyGen API

### Start Session

```http
POST /keygen/start
Content-Type: application/json
```

#### Request

```json
{
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"]
}
```

#### Response

```json
{
    "sessionId": "session_1234567890",
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"],
    "status": "created"
}
```

#### Kotlin

```kotlin
// KeyGenApiService.kt
@POST("/keygen/start")
suspend fun startKeyGen(
    @Body request: StartKeyGenRequest
): Response<StartKeyGenResponse>

// DTOs
@JsonClass(generateAdapter = true)
data class StartKeyGenRequest(
    val threshold: Int,
    val parties: Int,
    val partyIds: List<String>
)

@JsonClass(generateAdapter = true)
data class StartKeyGenResponse(
    val sessionId: String,
    val threshold: Int,
    val parties: Int,
    val partyIds: List<String>,
    val status: String
)
```

---

### Get Session Status

```http
GET /keygen/{sessionId}/status
```

#### Response

```json
{
    "sessionId": "session_1234567890",
    "status": "in_progress",
    "threshold": 2,
    "parties": 3,
    "partyIds": ["device1", "device2", "device3"],
    "completedParties": 1
}
```

#### Status Values

| Status | Description |
|--------|-------------|
| `created` | Session created, waiting for parties |
| `in_progress` | KeyGen in progress |
| `completed` | All shares generated |
| `failed` | KeyGen failed |
| `expired` | Session timed out |

#### Kotlin

```kotlin
@GET("/keygen/{sessionId}/status")
suspend fun getStatus(
    @Path("sessionId") sessionId: String
): Response<StatusResponse>

@JsonClass(generateAdapter = true)
data class StatusResponse(
    val sessionId: String,
    val status: String,
    val threshold: Int,
    val parties: Int,
    val partyIds: List<String>,
    val completedParties: Int
)
```

---

### Get Messages (Polling)

```http
GET /keygen/{sessionId}/messages?partyId={partyId}
```

#### Response

```json
{
    "messages": [
        "base64_encoded_message_1",
        "base64_encoded_message_2"
    ],
    "status": "in_progress",
    "roundNum": 2
}
```

#### Kotlin

```kotlin
@GET("/keygen/{sessionId}/messages")
suspend fun getMessages(
    @Path("sessionId") sessionId: String,
    @Query("partyId") partyId: String
): Response<MessagesResponse>

@JsonClass(generateAdapter = true)
data class MessagesResponse(
    val messages: List<String>,
    val status: String,
    val roundNum: Int
)
```

---

### Send Message

```http
POST /keygen/{sessionId}/message
Content-Type: application/json
```

#### Request

```json
{
    "partyId": "device1",
    "message": "base64_encoded_message"
}
```

#### Response

```json
{
    "status": "ok"
}
```

#### Kotlin

```kotlin
@POST("/keygen/{sessionId}/message")
suspend fun sendMessage(
    @Path("sessionId") sessionId: String,
    @Body request: MessageRequest
): Response<MessageResponse>

@JsonClass(generateAdapter = true)
data class MessageRequest(
    val partyId: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class MessageResponse(
    val status: String
)
```

---

### Get Completed Share

```http
GET /keygen/{sessionId}/share/{partyId}
```

#### Response

```json
{
    "partyId": "device1",
    "share": "encrypted_share_data_base64",
    "status": "completed"
}
```

#### Kotlin

```kotlin
@GET("/keygen/{sessionId}/share/{partyId}")
suspend fun getShare(
    @Path("sessionId") sessionId: String,
    @Path("partyId") partyId: String
): Response<ShareResponse>

@JsonClass(generateAdapter = true)
data class ShareResponse(
    val partyId: String,
    val share: String,
    val status: String
)
```

---

## User API (Reference Implementation)

### Get All Users

```http
GET /users
```

#### Response

```json
[
    {
        "id": "1",
        "name": "John Doe",
        "email": "john@example.com",
        "avatar": "https://example.com/avatar.jpg"
    }
]
```

#### Kotlin

```kotlin
// UserApiService.kt
@GET("/users")
suspend fun getUsers(): Response<List<UserDto>>

@JsonClass(generateAdapter = true)
data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val avatar: String?
)
```

---

## Error Responses

### Standard Error Format

```json
{
    "error": "error_code",
    "message": "Human readable message"
}
```

### Common Error Codes

| HTTP Code | Error | Description |
|-----------|-------|-------------|
| 400 | `bad_request` | Invalid request body |
| 404 | `not_found` | Session/resource not found |
| 409 | `conflict` | Session already exists |
| 500 | `internal_error` | Server error |
| 503 | `service_unavailable` | Backend temporarily down |

---

## Network Configuration

### Timeouts

```kotlin
// AppConfig.kt
const val CONNECT_TIMEOUT = 10_000L  // 10 seconds
const val READ_TIMEOUT = 30_000L     // 30 seconds
const val WRITE_TIMEOUT = 30_000L    // 30 seconds
```

### OkHttp Setup

```kotlin
// NetworkModule.kt
@Provides
@Singleton
fun provideOkHttpClient(): OkHttpClient {
    return OkHttpClient.Builder()
        .connectTimeout(AppConfig.CONNECT_TIMEOUT, TimeUnit.MILLISECONDS)
        .readTimeout(AppConfig.READ_TIMEOUT, TimeUnit.MILLISECONDS)
        .writeTimeout(AppConfig.WRITE_TIMEOUT, TimeUnit.MILLISECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        })
        .build()
}
```

### Retrofit Setup

```kotlin
@Provides
@Singleton
fun provideRetrofit(
    okHttpClient: OkHttpClient,
    moshi: Moshi
): Retrofit {
    return Retrofit.Builder()
        .baseUrl(AppConfig.BACKEND_URL)
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
}
```

---

## Testing APIs

### Using cURL

```bash
# Health check
curl http://localhost:8080/health

# Start KeyGen
curl -X POST http://localhost:8080/keygen/start \
  -H "Content-Type: application/json" \
  -d '{"threshold": 2, "parties": 3, "partyIds": ["device1", "device2", "device3"]}'

# Get status
curl http://localhost:8080/keygen/session_123/status

# Get messages
curl "http://localhost:8080/keygen/session_123/messages?partyId=device1"

# Get share
curl http://localhost:8080/keygen/session_123/share/device1
```

### Android Emulator

For emulator, use `10.0.2.2` to access host machine:

```kotlin
const val BACKEND_URL = "http://10.0.2.2:8080"
```

### Real Device

For real device on same network:

```kotlin
const val BACKEND_URL = "http://192.168.1.100:8080"  // Your machine's IP
```

---

## Rate Limiting

### Polling Configuration

```kotlin
// AppConfig.kt
const val POLL_INTERVAL_MS = 500L      // Poll every 0.5 seconds
const val POLL_TIMEOUT_MS = 300_000L   // Give up after 5 minutes
```

### Recommended Polling Pattern

```kotlin
while (System.currentTimeMillis() - startTime < POLL_TIMEOUT_MS) {
    val messages = api.getMessages(sessionId, partyId)
    // Process messages...

    val status = api.getStatus(sessionId)
    if (status.status == "completed") break

    delay(POLL_INTERVAL_MS)  // Don't hammer the server
}
```
