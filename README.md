# 🔐 ThreshWallet

**A Secure Bitcoin Testnet Wallet with Threshold Signature Scheme (TSS)**

ThreshWallet is a next-generation cryptocurrency wallet that leverages **Threshold Signature Scheme (TSS)** technology to provide enhanced security for Bitcoin transactions. Built with Clean Architecture principles and modern Android development practices.

---

## 🌟 Features

### Current Features
- ✅ **Clean Architecture** - Scalable, maintainable, and testable codebase
- ✅ **Modern Android Stack** - Kotlin, Coroutines, Flow, Hilt
- ✅ **Offline-First** - Local database with Room
- ✅ **MVVM Pattern** - Reactive UI with StateFlow

### Planned Features
- 🔜 **Threshold Signature Scheme (TSS)** - Multi-party computation for key management
- 🔜 **Bitcoin Testnet Integration** - Full BTC testnet support
- 🔜 **Multi-Signature Transactions** - Enhanced security through distributed key generation
- 🔜 **Secure Key Storage** - Hardware-backed keystore integration
- 🔜 **Transaction History** - Complete transaction tracking and management
- 🔜 **QR Code Support** - Easy address sharing and scanning
- 🔜 **Biometric Authentication** - Fingerprint/Face unlock

---

## 🔒 What is Threshold Signature Scheme (TSS)?

**Threshold Signature Scheme (TSS)** is a cryptographic protocol that distributes the signing power across multiple parties, eliminating the single point of failure present in traditional private key management.

### How TSS Works

```
Traditional Wallet:
┌─────────────┐
│ Private Key │  ← Single point of failure
└─────────────┘
      │
      ▼
  Signature
```

```
TSS Wallet:
┌──────────┐  ┌──────────┐  ┌──────────┐
│ Key Share│  │ Key Share│  │ Key Share│
│    1/3   │  │    2/3   │  │    3/3   │
└──────────┘  └──────────┘  └──────────┘
      │             │             │
      └─────────────┼─────────────┘
                    │
          (Threshold: 2 of 3)
                    ▼
               Signature
```

### TSS Advantages

1. **No Single Point of Failure**
   - Private key never exists in full on any single device
   - Keys are generated and stored as distributed shares

2. **Enhanced Security**
   - Compromise of one key share doesn't compromise the wallet
   - Requires threshold number of shares to sign transactions

3. **Flexible Key Management**
   - Support for n-of-m threshold configurations
   - Easy key rotation without changing addresses

4. **Privacy**
   - On-chain transactions look identical to regular transactions
   - No special multi-sig scripts required

---

## 🏗️ Architecture

ThreshWallet follows **Clean Architecture** principles with clear separation of concerns:

```
┌─────────────────────────────────────────┐
│      PRESENTATION LAYER                 │
│  Fragment → ViewModel → UI State        │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│       DOMAIN LAYER                      │
│  Use Cases → Repository Interface       │
│           → Domain Models               │
└──────────────┬──────────────────────────┘
               │
┌──────────────▼──────────────────────────┐
│        DATA LAYER                       │
│  Repository → DAO + API Service         │
│            → Mappers                    │
└─────────────────────────────────────────┘
```

### Project Structure

```
com.threshwallet.app/
│
├── di/                    # Dependency Injection
│   ├── AppModule
│   ├── DatabaseModule
│   ├── NetworkModule
│   └── RepositoryModule
│
├── data/                  # Data Layer
│   ├── local/            # Room Database
│   ├── remote/           # API Services
│   ├── repository/       # Repository Implementations
│   └── mapper/           # Data Mappers
│
├── domain/               # Domain Layer
│   ├── model/           # Business Models
│   ├── repository/      # Repository Interfaces
│   └── usecase/         # Business Logic
│
└── presentation/         # Presentation Layer
    ├── common/          # Shared Components
    └── features/        # Feature Modules
```

---

## 🛠️ Technology Stack

### Core
- **Kotlin** - Modern programming language for Android
- **Coroutines & Flow** - Asynchronous programming
- **Clean Architecture** - Separation of concerns

### Dependency Injection
- **Hilt** - Dependency injection framework

### Database
- **Room** - Local SQLite database

### Networking
- **Retrofit** - REST API client
- **OkHttp** - HTTP client
- **Moshi** - JSON parsing

### UI
- **View Binding** - Type-safe view access
- **Navigation Component** - Fragment navigation
- **Material Design 3** - Modern UI components

### Crypto (Planned)
- **BitcoinJ** - Bitcoin protocol implementation
- **TSS Library** - Threshold signature implementation
- **BouncyCastle** - Cryptographic operations

### Security
- **Android Keystore** - Hardware-backed key storage
- **Biometric Authentication** - Fingerprint/Face unlock
- **Encrypted SharedPreferences** - Secure local storage

---

## 🚀 Getting Started

### Prerequisites

- Android Studio Hedgehog or later
- JDK 11 or higher
- Android SDK 24+ (Android 7.0+)
- Gradle 8.0+

### Installation

1. **Clone the repository**
   ```bash
   git clone https://github.com/yourusername/ThreshWallet.git
   cd ThreshWallet
   ```

2. **Open in Android Studio**
   ```
   File → Open → Select ThreshWallet folder
   ```

3. **Sync Project**
   ```
   File → Sync Project with Gradle Files
   ```

4. **Build and Run**
   ```bash
   ./gradlew build
   ```
   Or click Run button in Android Studio

### Configuration

Update the API base URL in `NetworkModule.kt`:
```kotlin
private const val BASE_URL = "https://your-api-endpoint.com/"
```

---

## 📱 App Modules

### Wallet Module (Planned)
- **Key Generation** - TSS-based distributed key generation
- **Transaction Creation** - Build Bitcoin transactions
- **Transaction Signing** - Threshold signature generation
- **Broadcasting** - Submit transactions to Bitcoin testnet

### Security Module (Planned)
- **Biometric Auth** - Fingerprint/Face unlock
- **PIN Protection** - Fallback authentication
- **Secure Storage** - Encrypted key shares

### Networking Module
- **Bitcoin API** - Blockchain data and broadcasting
- **TSS Coordination** - Multi-party computation communication

---

## 🔐 Security Considerations

### Current Security Measures
- ✅ HTTPS-only communication
- ✅ Certificate pinning ready
- ✅ ProGuard obfuscation
- ✅ No logging in production

### Planned Security Measures
- 🔜 Hardware-backed keystore for key shares
- 🔜 Biometric authentication
- 🔜 Secure enclave utilization
- 🔜 Anti-tampering detection
- 🔜 Secure boot verification

⚠️ **Security Notice**: This is a testnet wallet for development and testing. Do NOT use with real Bitcoin (mainnet) without thorough security audits.

---

## 🧪 Testing

### Unit Tests
```bash
./gradlew test
```

### Instrumentation Tests
```bash
./gradlew connectedAndroidTest
```

### Test Coverage
- Domain Layer: Use cases and business logic
- Data Layer: Repository and mapper tests
- Presentation Layer: ViewModel tests

---

## 📚 Documentation

- [Clean Architecture Setup](CLEAN_ARCHITECTURE.md) - Detailed architecture documentation
- [TSS Implementation Guide](docs/TSS_GUIDE.md) - Coming soon
- [API Documentation](docs/API.md) - Coming soon
- [Security Best Practices](docs/SECURITY.md) - Coming soon

---

## 🗺️ Roadmap

### Phase 1: Foundation (Current)
- [x] Clean Architecture setup
- [x] Modern Android stack
- [x] Basic UI framework
- [ ] Bitcoin testnet integration
- [ ] Wallet core implementation

### Phase 2: TSS Integration
- [ ] TSS library integration
- [ ] Distributed key generation (DKG)
- [ ] Threshold signing protocol
- [ ] Key share management
- [ ] Multi-party computation

### Phase 3: Wallet Features
- [ ] Transaction creation
- [ ] Transaction signing
- [ ] Transaction broadcasting
- [ ] Address generation
- [ ] Balance tracking
- [ ] Transaction history

### Phase 4: Security & UX
- [ ] Biometric authentication
- [ ] Hardware wallet support
- [ ] QR code scanning
- [ ] Push notifications
- [ ] Backup & recovery

### Phase 5: Advanced Features
- [ ] Multi-currency support
- [ ] DeFi integration
- [ ] NFT support
- [ ] Cross-chain swaps

---

## 🤝 Contributing

Contributions are welcome! Please follow these guidelines:

1. Fork the repository
2. Create a feature branch (`git checkout -b feature/AmazingFeature`)
3. Follow Clean Architecture principles
4. Write tests for new features
5. Commit your changes (`git commit -m 'Add AmazingFeature'`)
6. Push to the branch (`git push origin feature/AmazingFeature`)
7. Open a Pull Request

### Code Style
- Follow Kotlin coding conventions
- Use meaningful variable/function names
- Document complex logic
- Write unit tests for business logic

---

## 📄 License

This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.

---

## 🙏 Acknowledgments

- **Bitcoin Community** - For the amazing open-source ecosystem
- **TSS Research** - Based on academic research in threshold cryptography
- **Clean Architecture** - Robert C. Martin's architectural principles
- **Android Community** - For modern development tools and libraries

---

## 📞 Contact

- **Project Lead**: [Your Name]
- **Email**: your.email@example.com
- **Twitter**: @ThreshWallet
- **Discord**: [Join our community](https://discord.gg/threshwallet)

---

## ⚠️ Disclaimer

**TESTNET ONLY**: This wallet is currently designed for Bitcoin Testnet only. Do not use with real Bitcoin (mainnet) funds. The software is provided "as is" without warranty of any kind.

**ALPHA SOFTWARE**: ThreshWallet is in early development. Use at your own risk.

**SECURITY AUDIT**: No formal security audit has been conducted. Do not trust this wallet with significant funds until a professional audit is completed.

---

## 🌟 Star History

If you find this project useful, please consider giving it a star ⭐

---

**Built with ❤️ using Clean Architecture and modern Android development practices**

**TSS: Redefining Wallet Security**
