# Security Implementation Guide

## Overview

ThreshWallet sử dụng hệ thống xác thực 2 lớp để bảo vệ ví:
1. **PIN (Primary)**: Mã PIN 6 chữ số, lưu trữ dưới dạng hash PBKDF2
2. **Biometric (Secondary)**: Fingerprint/Face ID làm shortcut để mở khóa nhanh

---

## Architecture

### Layered Structure

```
┌─────────────────────────────────────────────────────────────────┐
│                    PRESENTATION LAYER                            │
│  ┌─────────────────┐  ┌─────────────────┐  ┌─────────────────┐  │
│  │ AuthDecision    │  │ PinSetup        │  │ PinUnlock       │  │
│  │ Fragment        │  │ Fragment        │  │ Fragment        │  │
│  └────────┬────────┘  └────────┬────────┘  └────────┬────────┘  │
│           │                    │                    │            │
│           └────────────────────┼────────────────────┘            │
│                                │                                 │
│                    ┌───────────▼───────────┐                     │
│                    │     AuthViewModel     │                     │
│                    └───────────┬───────────┘                     │
└────────────────────────────────┼────────────────────────────────┘
                                 │
┌────────────────────────────────┼────────────────────────────────┐
│                    DOMAIN LAYER│                                 │
│  ┌─────────────────┐  ┌────────▼────────┐  ┌─────────────────┐  │
│  │ SetupPinUseCase │  │ValidatePinUseCase│  │BiometricAuthUseCase│
│  └────────┬────────┘  └────────┬────────┘  └────────┬────────┘  │
│           │                    │                    │            │
│           └────────────────────┼────────────────────┘            │
│                                │                                 │
│                    ┌───────────▼───────────┐                     │
│                    │    AuthRepository     │ (interface)         │
│                    └───────────────────────┘                     │
│                                                                  │
│  Models: AuthState, PinValidationResult, BiometricResult         │
└──────────────────────────────────────────────────────────────────┘
                                 │
┌────────────────────────────────┼────────────────────────────────┐
│                     DATA LAYER │                                 │
│                    ┌───────────▼───────────┐                     │
│                    │  AuthRepositoryImpl   │                     │
│                    └───────────┬───────────┘                     │
│           ┌────────────────────┼────────────────────┐            │
│           │                    │                    │            │
│  ┌────────▼────────┐  ┌────────▼────────┐  ┌────────▼────────┐  │
│  │   PinManager    │  │ BiometricHelper │  │AuthStateManager │  │
│  │ (PBKDF2 Hash)   │  │ (AndroidX Bio)  │  │  (StateFlow)    │  │
│  └─────────────────┘  └─────────────────┘  └─────────────────┘  │
│           │                                                      │
│  ┌────────▼────────┐                                             │
│  │EncryptedShared  │                                             │
│  │  Preferences    │                                             │
│  │ (AES-256-GCM)   │                                             │
│  └─────────────────┘                                             │
└──────────────────────────────────────────────────────────────────┘
```

---

## File Structure

```
app/src/main/java/com/threshwallet/app/
│
├── domain/
│   ├── model/auth/
│   │   └── AuthState.kt              # Auth states + validation results
│   │
│   ├── repository/
│   │   └── AuthRepository.kt         # Auth interface
│   │
│   └── usecase/auth/
│       ├── SetupPinUseCase.kt        # PIN creation logic
│       ├── ValidatePinUseCase.kt     # PIN validation logic
│       └── BiometricAuthUseCase.kt   # Biometric flow
│
├── data/
│   ├── local/security/
│   │   ├── PinManager.kt             # PIN storage (PBKDF2)
│   │   ├── BiometricHelper.kt        # Biometric wrapper
│   │   └── AuthStateManager.kt       # State management
│   │
│   └── repository/auth/
│       └── AuthRepositoryImpl.kt     # Repository implementation
│
├── presentation/features/auth/
│   ├── ui/
│   │   ├── AuthDecisionFragment.kt   # Routing decision
│   │   ├── PinSetupFragment.kt       # PIN creation UI
│   │   └── PinUnlockFragment.kt      # PIN unlock UI
│   │
│   └── viewmodel/
│       └── AuthViewModel.kt          # Auth UI logic
│
├── di/
│   └── SecurityModule.kt             # Hilt DI bindings
│
└── res/
    ├── layout/
    │   ├── fragment_pin_setup.xml
    │   └── fragment_pin_unlock.xml
    │
    └── drawable/
        ├── pin_dot_empty.xml
        ├── pin_dot_filled.xml
        ├── ic_backspace.xml
        ├── ic_fingerprint.xml
        └── ic_lock.xml
```

---

## Security Features

### 1. PIN Storage (PBKDF2)

PIN **KHÔNG BAO GIỜ** được lưu dưới dạng plain text. Thay vào đó:

```
┌─────────────────────────────────────────────────────────────┐
│                    PIN STORAGE FLOW                          │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  User enters PIN: "123456"                                   │
│         │                                                    │
│         ▼                                                    │
│  ┌──────────────────┐                                        │
│  │ Generate Salt    │ (32 bytes, SecureRandom)               │
│  └────────┬─────────┘                                        │
│           │                                                  │
│           ▼                                                  │
│  ┌──────────────────────────────────────────────────┐        │
│  │ PBKDF2WithHmacSHA256                             │        │
│  │ - Iterations: 10,000                             │        │
│  │ - Key Length: 256 bits                           │        │
│  │ - Input: PIN + Salt                              │        │
│  └────────┬─────────────────────────────────────────┘        │
│           │                                                  │
│           ▼                                                  │
│  ┌──────────────────┐                                        │
│  │ Base64 Encode    │                                        │
│  └────────┬─────────┘                                        │
│           │                                                  │
│           ▼                                                  │
│  ┌──────────────────────────────────────────────────┐        │
│  │ EncryptedSharedPreferences                       │        │
│  │ ├── pin_hash: "base64_encoded_hash"              │        │
│  │ └── pin_salt: "base64_encoded_salt"              │        │
│  │                                                  │        │
│  │ Encryption: AES-256-GCM (Android Keystore)       │        │
│  └──────────────────────────────────────────────────┘        │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

**PinManager.kt Implementation:**

```kotlin
// PBKDF2 parameters
private const val PBKDF2_ITERATIONS = 10000
private const val PBKDF2_KEY_LENGTH = 256
private const val SALT_LENGTH = 32

private fun hashPin(pin: String, salt: ByteArray): ByteArray {
    val spec = PBEKeySpec(
        pin.toCharArray(),
        salt,
        PBKDF2_ITERATIONS,
        PBKDF2_KEY_LENGTH
    )
    val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
    return factory.generateSecret(spec).encoded
}
```

### 2. Encrypted Storage

Sử dụng AndroidX Security Crypto với Android Keystore:

```kotlin
private val masterKey: MasterKey by lazy {
    MasterKey.Builder(context)
        .setKeyGenParameterSpec(
            KeyGenParameterSpec.Builder(
                MasterKey.DEFAULT_MASTER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        .build()
}

private val encryptedPrefs: SharedPreferences by lazy {
    EncryptedSharedPreferences.create(
        context,
        "thresh_wallet_pin_prefs",
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )
}
```

**Encryption Details:**
- **Key Encryption**: AES-256-SIV (Synthetic IV mode)
- **Value Encryption**: AES-256-GCM
- **Key Storage**: Android Keystore (hardware-backed on supported devices)

### 3. Brute Force Protection

```
┌─────────────────────────────────────────────────────────────┐
│                  ATTEMPT LIMITING                            │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  Max Attempts: 5                                             │
│  Lockout Duration: 5 minutes                                 │
│                                                              │
│  Attempt 1: Wrong PIN → "4 attempts remaining"               │
│  Attempt 2: Wrong PIN → "3 attempts remaining"               │
│  Attempt 3: Wrong PIN → "2 attempts remaining"               │
│  Attempt 4: Wrong PIN → "1 attempt remaining"                │
│  Attempt 5: Wrong PIN → LOCKOUT (5 minutes)                  │
│                                                              │
│  After 5 minutes → Attempts reset to 0                       │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

**Implementation:**

```kotlin
fun incrementFailedAttempts() {
    val currentAttempts = getFailedAttempts() + 1
    val editor = encryptedPrefs.edit()
        .putInt(KEY_FAILED_ATTEMPTS, currentAttempts)

    // Set lockout timestamp if max attempts reached
    if (currentAttempts >= 5) {
        editor.putLong(KEY_LOCKOUT_TIMESTAMP, System.currentTimeMillis())
    }
    editor.apply()
}

fun getFailedAttempts(): Int {
    val lockoutTimestamp = encryptedPrefs.getLong(KEY_LOCKOUT_TIMESTAMP, 0)
    if (lockoutTimestamp > 0 &&
        System.currentTimeMillis() - lockoutTimestamp > LOCKOUT_DURATION_MS) {
        // Lockout expired, reset
        resetFailedAttempts()
        return 0
    }
    return encryptedPrefs.getInt(KEY_FAILED_ATTEMPTS, 0)
}
```

### 4. Screenshot Prevention

```kotlin
// MainActivity.kt
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Prevent screenshots and screen recording
    window.setFlags(
        WindowManager.LayoutParams.FLAG_SECURE,
        WindowManager.LayoutParams.FLAG_SECURE
    )
}
```

---

## Auth State Machine

```
┌─────────────────────────────────────────────────────────────┐
│                    AUTH STATE DIAGRAM                        │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│                    ┌──────────────┐                          │
│                    │   NotSetup   │ (First time user)        │
│                    └──────┬───────┘                          │
│                           │                                  │
│                    PIN Created                               │
│                           │                                  │
│                           ▼                                  │
│    ┌──────────────────────────────────────────────┐          │
│    │                                              │          │
│    │              ┌──────────────┐                │          │
│    │   ┌─────────►│    Locked    │◄───────────┐   │          │
│    │   │          └──────┬───────┘            │   │          │
│    │   │                 │                    │   │          │
│    │   │          Valid PIN/Bio               │   │          │
│    │   │                 │                    │   │          │
│    │   │                 ▼                    │   │          │
│    │   │          ┌──────────────┐            │   │          │
│    │   │          │Authenticated │────────────┘   │          │
│    │   │          └──────────────┘   App Pause    │          │
│    │   │                                          │          │
│    │   │    Wrong PIN                             │          │
│    │   │         │                                │          │
│    │   │         ▼                                │          │
│    │   │    ┌──────────────┐                      │          │
│    │   └────│    Failed    │                      │          │
│    │        │ (attempts<5) │                      │          │
│    │        └──────┬───────┘                      │          │
│    │               │                              │          │
│    │        attempts >= 5                         │          │
│    │               │                              │          │
│    │               ▼                              │          │
│    │        ┌──────────────┐                      │          │
│    │        │  LockedOut   │──── 5 min ──────────►│          │
│    │        └──────────────┘                      │          │
│    │                                              │          │
│    └──────────────────────────────────────────────┘          │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

**AuthState.kt:**

```kotlin
sealed class AuthState {
    object NotSetup : AuthState()      // No PIN created yet
    object Locked : AuthState()        // App locked, need auth
    object Authenticated : AuthState() // User authenticated

    data class Failed(
        val attempts: Int,
        val maxAttempts: Int = MAX_ATTEMPTS
    ) : AuthState() {
        val remainingAttempts: Int get() = maxAttempts - attempts
        val isLockedOut: Boolean get() = attempts >= maxAttempts
    }

    companion object {
        const val MAX_ATTEMPTS = 5
    }
}
```

---

## Navigation Flow

```
┌─────────────────────────────────────────────────────────────┐
│                   NAVIGATION FLOW                            │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│                    App Start                                 │
│                        │                                     │
│                        ▼                                     │
│              ┌─────────────────────┐                         │
│              │ AuthDecisionFragment│                         │
│              └──────────┬──────────┘                         │
│                         │                                    │
│            ┌────────────┴────────────┐                       │
│            │                         │                       │
│      isPinSetup?                isPinSetup?                  │
│         NO                         YES                       │
│            │                         │                       │
│            ▼                         ▼                       │
│   ┌─────────────────┐      ┌─────────────────┐               │
│   │ PinSetupFragment│      │PinUnlockFragment│               │
│   └────────┬────────┘      └────────┬────────┘               │
│            │                        │                        │
│      PIN Created              Valid PIN/Bio                  │
│            │                        │                        │
│            └────────────┬───────────┘                        │
│                         │                                    │
│                         ▼                                    │
│              ┌─────────────────────┐                         │
│              │    SetupFragment    │ (Main App)              │
│              └─────────────────────┘                         │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

**nav_graph.xml (simplified):**

```xml
<navigation app:startDestination="@id/authDecisionFragment">

    <fragment android:id="@+id/authDecisionFragment">
        <action android:id="@+id/action_authDecision_to_pinSetup"
                app:destination="@id/pinSetupFragment" />
        <action android:id="@+id/action_authDecision_to_pinUnlock"
                app:destination="@id/pinUnlockFragment" />
    </fragment>

    <fragment android:id="@+id/pinSetupFragment">
        <action android:id="@+id/action_pinSetupFragment_to_setupFragment"
                app:destination="@id/setupFragment" />
    </fragment>

    <fragment android:id="@+id/pinUnlockFragment">
        <action android:id="@+id/action_pinUnlockFragment_to_setupFragment"
                app:destination="@id/setupFragment" />
    </fragment>

    <fragment android:id="@+id/setupFragment" />
</navigation>
```

---

## Biometric Authentication

### Availability Check

```kotlin
fun isBiometricAvailable(): Boolean {
    return when (biometricManager.canAuthenticate(
        BiometricManager.Authenticators.BIOMETRIC_STRONG
    )) {
        BiometricManager.BIOMETRIC_SUCCESS -> true
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> false
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> false
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> false
        else -> false
    }
}
```

### Biometric Prompt

```kotlin
fun showBiometricPrompt(
    activity: FragmentActivity,
    title: String,
    subtitle: String,
    negativeButtonText: String,
    onSuccess: () -> Unit,
    onError: (errorCode: Int, errorMessage: String) -> Unit
) {
    val executor = ContextCompat.getMainExecutor(context)

    val callback = object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: AuthenticationResult) {
            onSuccess()
        }
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
            onError(errorCode, errString.toString())
        }
    }

    val biometricPrompt = BiometricPrompt(activity, executor, callback)

    val promptInfo = BiometricPrompt.PromptInfo.Builder()
        .setTitle(title)
        .setSubtitle(subtitle)
        .setNegativeButtonText(negativeButtonText)
        .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
        .build()

    biometricPrompt.authenticate(promptInfo)
}
```

### Error Handling

```kotlin
fun isUserCancellation(errorCode: Int): Boolean {
    return errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
           errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
           errorCode == BiometricPrompt.ERROR_CANCELED
}

fun isLockoutError(errorCode: Int): Boolean {
    return errorCode == BiometricPrompt.ERROR_LOCKOUT ||
           errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT
}
```

---

## PIN Setup Flow

```
┌─────────────────────────────────────────────────────────────┐
│                    PIN SETUP FLOW                            │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  State: EnterPin                                             │
│  ┌─────────────────────────────────────────────────────┐     │
│  │  "Create PIN"                                       │     │
│  │  "Enter a 6-digit PIN to secure your wallet"        │     │
│  │                                                     │     │
│  │         ○ ○ ○ ○ ○ ○  (empty dots)                   │     │
│  │                                                     │     │
│  │         [1] [2] [3]                                 │     │
│  │         [4] [5] [6]                                 │     │
│  │         [7] [8] [9]                                 │     │
│  │         [ ] [0] [⌫]                                 │     │
│  └─────────────────────────────────────────────────────┘     │
│                         │                                    │
│                  User enters 6 digits                        │
│                         │                                    │
│                         ▼                                    │
│  State: ConfirmPin                                           │
│  ┌─────────────────────────────────────────────────────┐     │
│  │  "Confirm PIN"                                      │     │
│  │  "Enter your PIN again to confirm"                  │     │
│  │                                                     │     │
│  │         ○ ○ ○ ○ ○ ○  (empty dots)                   │     │
│  └─────────────────────────────────────────────────────┘     │
│                         │                                    │
│              ┌──────────┴──────────┐                         │
│              │                     │                         │
│         PIN Match              PIN Mismatch                  │
│              │                     │                         │
│              ▼                     ▼                         │
│  State: AskBiometric      State: Error                       │
│  ┌─────────────────────┐  ┌─────────────────────┐            │
│  │ "Enable Fingerprint?"│  │ "PINs do not match" │            │
│  │ [Switch: ON/OFF]     │  │ → Back to EnterPin  │            │
│  └─────────────────────┘  └─────────────────────┘            │
│              │                                               │
│       Yes/No selected                                        │
│              │                                               │
│              ▼                                               │
│      Navigate to Main App                                    │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

---

## PIN Unlock Flow

```
┌─────────────────────────────────────────────────────────────┐
│                    PIN UNLOCK FLOW                           │
├─────────────────────────────────────────────────────────────┤
│                                                              │
│  ┌─────────────────────────────────────────────────────┐     │
│  │          [App Logo]                                 │     │
│  │       "Welcome Back"                                │     │
│  │  "Enter your PIN to unlock"                         │     │
│  │                                                     │     │
│  │         ○ ○ ○ ○ ○ ○                                 │     │
│  │                                                     │     │
│  │         [1] [2] [3]                                 │     │
│  │         [4] [5] [6]                                 │     │
│  │         [7] [8] [9]                                 │     │
│  │         [🔐] [0] [⌫]  ← Biometric button (if enabled)│    │
│  │                                                     │     │
│  │      [Use Fingerprint]  ← Alternative button        │     │
│  └─────────────────────────────────────────────────────┘     │
│                         │                                    │
│           ┌─────────────┴─────────────┐                      │
│           │                           │                      │
│      Valid PIN                   Invalid PIN                 │
│           │                           │                      │
│           ▼                           ▼                      │
│   Navigate to Main            Show Error                     │
│                              "Wrong PIN. X attempts left"    │
│                                       │                      │
│                              attempts >= 5?                  │
│                                       │                      │
│                           ┌───────────┴───────────┐          │
│                           │                       │          │
│                          NO                      YES         │
│                           │                       │          │
│                           ▼                       ▼          │
│                    Allow retry              Show Lockout     │
│                                            "Try again in     │
│                                             5 minutes"       │
│                                                              │
└─────────────────────────────────────────────────────────────┘
```

---

## ViewModel States & Events

### PinSetupState

```kotlin
sealed class PinSetupState {
    object EnterPin : PinSetupState()     // Initial state
    object ConfirmPin : PinSetupState()   // Confirm PIN
    object Saving : PinSetupState()       // Saving to storage
    object Success : PinSetupState()      // PIN saved
    object AskBiometric : PinSetupState() // Ask to enable biometric
    data class Error(val message: String) : PinSetupState()
}
```

### AuthEvent (One-time events)

```kotlin
sealed class AuthEvent {
    object PinSetupSuccess : AuthEvent()
    object NavigateToMain : AuthEvent()
    object UnlockSuccess : AuthEvent()
    data class UnlockFailed(
        val message: String,
        val attemptsRemaining: Int
    ) : AuthEvent()
    object LockedOut : AuthEvent()
    data class BiometricError(val message: String) : AuthEvent()
}
```

---

## Dependency Injection

### SecurityModule.kt

```kotlin
@Module
@InstallIn(SingletonComponent::class)
abstract class SecurityModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository
}
```

### Auto-provided by Hilt (via @Inject constructor)

- `PinManager` - Singleton
- `BiometricHelper` - Singleton
- `AuthStateManager` - Singleton
- `AuthRepositoryImpl` - Singleton

---

## Testing Considerations

### Unit Tests

```kotlin
// Test PIN hashing
@Test
fun `PIN hash should be deterministic with same salt`() {
    val pin = "123456"
    val salt = ByteArray(32) { it.toByte() }

    val hash1 = pinManager.hashPin(pin, salt)
    val hash2 = pinManager.hashPin(pin, salt)

    assertEquals(hash1.toList(), hash2.toList())
}

// Test failed attempts
@Test
fun `should lockout after 5 failed attempts`() {
    repeat(5) { pinManager.incrementFailedAttempts() }

    assertTrue(pinManager.getFailedAttempts() >= 5)
    assertTrue(pinManager.getRemainingLockoutTime() > 0)
}
```

### Integration Tests

```kotlin
// Test full auth flow
@Test
fun `should authenticate successfully with correct PIN`() = runTest {
    // Setup PIN
    authRepository.setupPin("123456")

    // Validate
    val result = authRepository.validatePin("123456")

    assertEquals(PinValidationResult.Success, result)
    assertEquals(AuthState.Authenticated, authRepository.authState.value)
}
```

---

## Security Checklist

| Feature | Status | Implementation |
|---------|--------|----------------|
| PIN never stored plain text | ✅ | PBKDF2 hash |
| Encrypted storage | ✅ | AES-256-GCM via EncryptedSharedPreferences |
| Brute force protection | ✅ | 5 attempts, 5 min lockout |
| Biometric support | ✅ | BIOMETRIC_STRONG |
| Screenshot prevention | ✅ | FLAG_SECURE |
| Secure random salt | ✅ | SecureRandom, 32 bytes |
| Key in Android Keystore | ✅ | MasterKey with Keystore |

---

## Future Enhancements

### Planned

1. **Root Detection** - Warn/block on rooted devices
2. **App Lock Timeout** - Re-lock after X minutes in background
3. **PIN Change** - Allow changing PIN
4. **Biometric Toggle** - Settings to enable/disable biometric
5. **Secure Backup** - Encrypted cloud backup of wallet data

### Optional

1. **Face ID Fallback** - Use face recognition if fingerprint fails
2. **Device Binding** - Tie wallet to specific device
3. **2FA via Backend** - Additional server-side verification

---

## Troubleshooting

| Issue | Cause | Solution |
|-------|-------|----------|
| Biometric not showing | Not enrolled | Check `BiometricHelper.getBiometricStatus()` |
| Always locked out | Corrupted prefs | Call `pinManager.clearAll()` |
| PIN not accepted | Hash mismatch | Verify PBKDF2 parameters match |
| Crash on launch | viewLifecycleOwner | Use `lifecycleScope` for fragments without view |

---

## Version History

| Version | Date | Changes |
|---------|------|---------|
| 1.0.0 | 2024-11 | Initial PIN + Biometric implementation |

---

**Last Updated**: November 2024
