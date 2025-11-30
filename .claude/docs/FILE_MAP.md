# File Map - Quick Reference

## Project Structure Overview

```
MyApplication4/
├── CLAUDE.md                          # Main project documentation (READ FIRST)
├── .claude/
│   ├── settings.local.json
│   └── docs/
│       ├── ARCHITECTURE.md            # Architecture guide
│       ├── TSS_IMPLEMENTATION.md      # TSS details
│       ├── CODING_RULES.md            # Coding standards
│       ├── API_REFERENCE.md           # API documentation
│       └── FILE_MAP.md                # This file
│
├── app/
│   ├── build.gradle.kts               # App dependencies
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml
│       │   ├── java/com/threshwallet/app/
│       │   │   └── [source code]
│       │   └── res/
│       │       └── [resources]
│       ├── test/                       # Unit tests
│       └── androidTest/                # Instrumented tests
│
├── build.gradle.kts                    # Project build config
├── settings.gradle.kts                 # Project settings
└── gradle/libs.versions.toml          # Version catalog
```

---

## Source Code Map

### Configuration

| File | Purpose | When to Modify |
|------|---------|----------------|
| `config/AppConfig.kt` | Backend URL, TSS params, timeouts | Change server address, TSS configuration |

### Dependency Injection

| File | Purpose | When to Modify |
|------|---------|----------------|
| `di/AppModule.kt` | App-level dependencies | Add global singletons |
| `di/DatabaseModule.kt` | Room database, DAOs | Add new tables/DAOs |
| `di/NetworkModule.kt` | Retrofit, OkHttp, Moshi | Add new API services |
| `di/RepositoryModule.kt` | Repository bindings | Add new repositories |
| `di/SecurityModule.kt` | **Auth repository binding** | Add security bindings |

### Data Layer - Local

| File | Purpose | When to Modify |
|------|---------|----------------|
| `data/local/database/AppDatabase.kt` | Room database definition | Add new entities |
| `data/local/dao/UserDao.kt` | User DB operations | Add user queries |
| `data/local/entity/UserEntity.kt` | User table schema | Modify user fields |
| `data/local/keystore/KeyStoreManager.kt` | Encrypted key storage | Add secure storage methods |
| `data/local/security/PinManager.kt` | **PIN storage (PBKDF2)** | Modify PIN logic |
| `data/local/security/BiometricHelper.kt` | **Biometric wrapper** | Modify biometric |
| `data/local/security/AuthStateManager.kt` | **Auth state tracking** | Modify auth states |

### Data Layer - Remote

| File | Purpose | When to Modify |
|------|---------|----------------|
| `data/remote/api/UserApiService.kt` | User REST API | Add user endpoints |
| `data/remote/api/tss/KeyGenApiService.kt` | KeyGen REST API | Add TSS endpoints |
| `data/remote/dto/UserDto.kt` | User network model | Match backend changes |
| `data/remote/dto/tss/KeyGenDtos.kt` | TSS network models | Match backend changes |

### Data Layer - Repository

| File | Purpose | When to Modify |
|------|---------|----------------|
| `data/repository/UserRepositoryImpl.kt` | User data operations | Add data logic |
| `data/repository/tss/KeyGenRepositoryImpl.kt` | KeyGen data operations | Add TSS data logic |
| `data/repository/auth/AuthRepositoryImpl.kt` | **Auth data operations** | Add auth logic |

### Data Layer - Mapper

| File | Purpose | When to Modify |
|------|---------|----------------|
| `data/mapper/Mapper.kt` | Mapper interface | Never (base interface) |
| `data/mapper/UserMappers.kt` | User transformations | Add user mapping |

### Domain Layer - Models

| File | Purpose | When to Modify |
|------|---------|----------------|
| `domain/model/User.kt` | User business model | Add user properties |
| `domain/model/tss/KeyShare.kt` | Key share model | Add share properties |
| `domain/model/tss/KeyGenSession.kt` | Session model | Add session properties |
| `domain/model/auth/AuthState.kt` | **Auth states + results** | Add auth states |

### Domain Layer - Repository Interfaces

| File | Purpose | When to Modify |
|------|---------|----------------|
| `domain/repository/UserRepository.kt` | User operations contract | Add user methods |
| `domain/repository/tss/KeyGenRepository.kt` | KeyGen operations contract | Add TSS methods |
| `domain/repository/AuthRepository.kt` | **Auth operations contract** | Add auth methods |

### Domain Layer - Use Cases

| File | Purpose | When to Modify |
|------|---------|----------------|
| `domain/usecase/base/UseCase.kt` | Base use case classes | Never (base class) |
| `domain/usecase/GetUsersUseCase.kt` | Get users logic | Modify user fetching |
| `domain/usecase/tss/KeyGenUseCase.kt` | KeyGen flow logic | Modify KeyGen flow |
| `domain/usecase/auth/SetupPinUseCase.kt` | **PIN setup logic** | Modify PIN creation |
| `domain/usecase/auth/ValidatePinUseCase.kt` | **PIN validation logic** | Modify PIN checking |
| `domain/usecase/auth/BiometricAuthUseCase.kt` | **Biometric flow logic** | Modify biometric |

### Presentation Layer - Common

| File | Purpose | When to Modify |
|------|---------|----------------|
| `presentation/common/base/BaseViewModel.kt` | Base ViewModel | Add common VM logic |
| `presentation/common/base/UIState.kt` | UI state sealed class | Add new states |

### Presentation Layer - Setup Feature

| File | Purpose | When to Modify |
|------|---------|----------------|
| `presentation/features/setup/ui/SetupFragment.kt` | Setup UI | Modify setup screen |
| `presentation/features/setup/viewmodel/SetupViewModel.kt` | Setup state | Modify setup logic |

### Presentation Layer - User Feature

| File | Purpose | When to Modify |
|------|---------|----------------|
| `presentation/features/user/ui/UserListFragment.kt` | User list UI | Modify user list |
| `presentation/features/user/ui/UserAdapter.kt` | User RecyclerView | Modify list items |
| `presentation/features/user/viewmodel/UserViewModel.kt` | User state | Modify user logic |

### Presentation Layer - Auth Feature (NEW)

| File | Purpose | When to Modify |
|------|---------|----------------|
| `presentation/features/auth/ui/AuthDecisionFragment.kt` | **Auth routing** | Modify auth flow |
| `presentation/features/auth/ui/PinSetupFragment.kt` | **PIN creation UI** | Modify PIN setup screen |
| `presentation/features/auth/ui/PinUnlockFragment.kt` | **PIN unlock UI** | Modify unlock screen |
| `presentation/features/auth/viewmodel/AuthViewModel.kt` | **Auth state logic** | Modify auth logic |

### App Entry Points

| File | Purpose | When to Modify |
|------|---------|----------------|
| `MainActivity.kt` | Main activity | Add navigation |
| `MyApp.kt` | Application class | Add app-level init |

---

## Resource Files

### Layouts

| File | Purpose |
|------|---------|
| `res/layout/activity_main.xml` | Main activity layout |
| `res/layout/fragment_setup.xml` | Setup screen layout |
| `res/layout/fragment_user_list.xml` | User list layout |
| `res/layout/item_user.xml` | User list item |
| `res/layout/fragment_pin_setup.xml` | **PIN creation screen** |
| `res/layout/fragment_pin_unlock.xml` | **PIN unlock screen** |

### XML Resources

| File | Purpose |
|------|---------|
| `res/xml/network_security_config.xml` | HTTP allowed domains |
| `res/xml/data_extraction_rules.xml` | Backup rules (API 31+) |
| `res/xml/backup_rules.xml` | Backup rules (legacy) |

### Drawables

| File | Purpose |
|------|---------|
| `res/drawable/ic_check_circle.xml` | Success icon |
| `res/drawable/ic_error.xml` | Error icon |
| `res/drawable/pin_dot_empty.xml` | **Empty PIN dot** |
| `res/drawable/pin_dot_filled.xml` | **Filled PIN dot** |
| `res/drawable/ic_backspace.xml` | **Backspace icon** |
| `res/drawable/ic_fingerprint.xml` | **Fingerprint icon** |
| `res/drawable/ic_lock.xml` | **Lock icon** |

### Values

| File | Purpose |
|------|---------|
| `res/values/strings.xml` | String resources |
| `res/values/colors.xml` | Color definitions |
| `res/values/themes.xml` | App theme |

---

## Build Files

| File | Purpose | When to Modify |
|------|---------|----------------|
| `build.gradle.kts` (project) | Project-level config | Update Gradle version |
| `app/build.gradle.kts` | App dependencies | Add/update libraries |
| `settings.gradle.kts` | Module settings | Add new modules |
| `gradle/libs.versions.toml` | Version catalog | Update versions |
| `gradle.properties` | Gradle properties | Modify build settings |

---

## Quick Find

### "I need to add a new API endpoint"

1. `data/remote/api/` → Add to service interface
2. `data/remote/dto/` → Add request/response DTOs
3. `domain/repository/` → Add to interface
4. `data/repository/` → Implement in Impl
5. `di/NetworkModule.kt` → Provide if new service

### "I need to add a new database table"

1. `data/local/entity/` → Create Entity
2. `data/local/dao/` → Create DAO
3. `data/local/database/AppDatabase.kt` → Add to database
4. `di/DatabaseModule.kt` → Provide DAO

### "I need to add a new feature"

1. `domain/model/` → Create models
2. `domain/repository/` → Create interface
3. `domain/usecase/` → Create use case
4. `data/` → Implement repository
5. `di/` → Add bindings
6. `presentation/features/{name}/` → Create UI

### "I need to modify TSS configuration"

1. `config/AppConfig.kt` → Change values

### "I need to change backend URL"

1. `config/AppConfig.kt` → Update BACKEND_URL
2. `res/xml/network_security_config.xml` → Add domain if needed

---

## Test Files

| Location | Type |
|----------|------|
| `app/src/test/` | Unit tests (JVM) |
| `app/src/androidTest/` | Instrumented tests (Device) |

---

## Dependency Graph

```
┌─────────────────────────────────────────────────────────────┐
│                     ENTRY POINTS                             │
│  MyApp.kt → MainActivity.kt → Fragments                     │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    DEPENDENCY INJECTION                      │
│  AppModule ← DatabaseModule ← NetworkModule ← RepositoryModule│
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                     PRESENTATION                             │
│  Fragments → ViewModels → UseCases                          │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                       DOMAIN                                 │
│  UseCases → Repository Interfaces → Models                  │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                        DATA                                  │
│  Repository Impls → APIs / DAOs → DTOs / Entities           │
└─────────────────────────────────────────────────────────────┘
```
