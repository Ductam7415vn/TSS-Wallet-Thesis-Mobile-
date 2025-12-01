# TSS Mobile - Gomobile Bindings for Android

This Go module provides TSS (Threshold Signature Scheme) operations for Android via Gomobile.

## Overview

This module wraps the `tss-lib` library and exposes a mobile-friendly API that can be compiled to an Android AAR library using Gomobile.

## Prerequisites

1. **Go 1.21+**
   ```bash
   go version  # Should be 1.21 or higher
   ```

2. **Android SDK & NDK**
   - Android SDK installed
   - NDK version 21+ installed
   - Set `ANDROID_HOME` and `ANDROID_NDK_HOME` environment variables

3. **Gomobile**
   ```bash
   go install golang.org/x/mobile/cmd/gomobile@latest
   gomobile init
   ```

## Building

### 1. Download Dependencies

```bash
cd tss-mobile
go mod tidy
```

### 2. Build AAR for Android

```bash
# Build for Android (arm64, arm, x86_64, x86)
gomobile bind -target=android -androidapi 24 -o tsslib.aar ./tsslib

# Or build for specific architectures only (faster, smaller)
gomobile bind -target=android/arm64,android/arm -androidapi 24 -o tsslib.aar ./tsslib
```

### 3. Integrate with Android Project

1. Copy `tsslib.aar` to `app/libs/`
2. Add to `app/build.gradle.kts`:
   ```kotlin
   dependencies {
       implementation(files("libs/tsslib.aar"))
   }
   ```

## API Reference

### KeyGen Operations

```kotlin
// Kotlin usage example
import tsslib.Tsslib

// Start keygen
val config = Tsslib.newKeyGenConfig().apply {
    sessionID = "session123"
    partyID = "party1"
    partyIDs = """["party1", "party2", "party3"]"""
    threshold = 2
    totalParties = 3
}
val sessionId = Tsslib.startKeyGen(config)

// Process incoming message
val outMessages = Tsslib.processKeyGenMessage(sessionId, incomingMsgBase64)

// Check completion
val isComplete = Tsslib.isKeyGenComplete(sessionId)

// Get result
val result = Tsslib.getKeyGenResult(sessionId)
val shareData = result.shareData  // Base64 encoded
val publicKey = result.publicKey
val ethAddress = result.ethAddress
```

### Signing Operations

```kotlin
// Start signing
val config = Tsslib.newSigningConfig().apply {
    sessionID = "sign123"
    partyID = "party1"
    partyIDs = """["party1", "party2"]"""
    threshold = 2
    shareData = savedShareDataBase64
    messageHash = messageHashBase64  // 32 bytes
}
val sessionId = Tsslib.startSigning(config)

// Process messages (similar to keygen)
val outMessages = Tsslib.processSigningMessage(sessionId, incomingMsgBase64)

// Get signature result
val sig = Tsslib.getSigningResult(sessionId)
val r = sig.r
val s = sig.s
val v = sig.v
```

## Project Structure

```
tss-mobile/
├── go.mod              # Go module definition
├── go.sum              # Dependency checksums (after go mod tidy)
├── README.md           # This file
└── tsslib/
    └── tsslib.go       # Main library code
```

## Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    Android App                          │
│  ┌─────────────────────────────────────────────────┐   │
│  │              GomobileTssEngine.kt               │   │
│  │         (Kotlin wrapper for tsslib.aar)         │   │
│  └─────────────────────────────────────────────────┘   │
│                         │ JNI                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │                 tsslib.aar                       │   │
│  │         (Gomobile-generated bindings)           │   │
│  └─────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
                         │
┌─────────────────────────────────────────────────────────┐
│                    Go Package                           │
│  ┌─────────────────────────────────────────────────┐   │
│  │               tsslib/tsslib.go                   │   │
│  │        (Mobile-friendly API wrapper)             │   │
│  └─────────────────────────────────────────────────┘   │
│                         │                               │
│  ┌─────────────────────────────────────────────────┐   │
│  │            bnb-chain/tss-lib                     │   │
│  │      (Core TSS implementation in Go)             │   │
│  └─────────────────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────┘
```

## Development Status

- [x] Basic project structure
- [x] Gomobile-compatible API design
- [x] Session management
- [ ] Full tss-lib integration for KeyGen
- [ ] Full tss-lib integration for Signing
- [ ] X25519 key exchange for E2E encryption
- [ ] Comprehensive error handling
- [ ] Unit tests

## Notes

### Gomobile Limitations

1. **Supported Types**: Only basic types and structs with basic types are exported
   - `string`, `int`, `int64`, `float64`, `bool`, `[]byte`
   - Structs with exported fields of supported types
   - No maps, channels, or interfaces

2. **Error Handling**: Functions can return `(T, error)` - errors are converted to exceptions

3. **Memory**: Large data should be passed as base64 strings, not raw bytes

### Security Considerations

1. **Key Storage**: Share data should be stored encrypted on Android (Android Keystore)
2. **Memory**: Sensitive data is cleared from Go memory when sessions are cleaned up
3. **Transport**: All messages between parties must be E2E encrypted (handled by RelayRepository)

## License

MIT License - see LICENSE file
