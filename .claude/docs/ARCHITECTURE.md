# Architecture Guide - ThreshWallet

## Overview

ThreshWallet follows **Clean Architecture** principles with strict separation of concerns across three layers.

---

## Layer Diagram

```
┌────────────────────────────────────────────────────────────────┐
│                      PRESENTATION LAYER                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │  Fragments   │  │  ViewModels  │  │   Adapters   │          │
│  │  (UI Logic)  │  │ (State Mgmt) │  │ (RecyclerView)│          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
│                           │                                     │
│                    Uses: UIState<T>                             │
│                    Uses: StateFlow                              │
└────────────────────────────────────────────────────────────────┘
                            │
                            │ Depends on
                            ▼
┌────────────────────────────────────────────────────────────────┐
│                        DOMAIN LAYER                             │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │    Models    │  │   UseCases   │  │  Repository  │          │
│  │ (KeyShare,   │  │ (KeyGenUse   │  │  Interfaces  │          │
│  │  User, etc)  │  │   Case, etc) │  │              │          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
│                                                                 │
│  NO EXTERNAL DEPENDENCIES - Pure Kotlin only                    │
└────────────────────────────────────────────────────────────────┘
                            │
                            │ Implements
                            ▼
┌────────────────────────────────────────────────────────────────┐
│                         DATA LAYER                              │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │    Remote    │  │    Local     │  │  Repository  │          │
│  │  (Retrofit   │  │   (Room,     │  │    Impls     │          │
│  │   APIs)      │  │  KeyStore)   │  │              │          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
│                                                                 │
│  ┌──────────────┐  ┌──────────────┐                            │
│  │    DTOs      │  │   Mappers    │                            │
│  │  (Network    │  │ (DTO↔Entity  │                            │
│  │   models)    │  │  ↔Domain)    │                            │
│  └──────────────┘  └──────────────┘                            │
└────────────────────────────────────────────────────────────────┘
```

---

## Dependency Flow

```
Presentation ──────► Domain ◄────── Data
     │                  │              │
     │                  │              │
     ▼                  ▼              ▼
  Hilt DI          Pure Kotlin    Hilt DI
  Android          No Android     Android
  Framework        dependencies   Framework
```

**Rules:**
1. Outer layers depend on inner layers
2. Domain layer has NO dependencies on other layers
3. Data layer implements Domain interfaces
4. Presentation layer only knows about Domain

---

## Package Structure

### Domain Layer (`domain/`)

```
domain/
├── model/                    # Business entities
│   ├── User.kt              # User domain model
│   └── tss/
│       ├── KeyShare.kt      # TSS key share
│       └── KeyGenSession.kt # KeyGen session info
│
├── repository/              # Abstract contracts
│   ├── UserRepository.kt
│   └── tss/
│       └── KeyGenRepository.kt
│
└── usecase/                 # Business operations
    ├── base/
    │   └── UseCase.kt       # Base use case classes
    ├── GetUsersUseCase.kt
    └── tss/
        └── KeyGenUseCase.kt
```

### Data Layer (`data/`)

```
data/
├── local/
│   ├── database/
│   │   └── AppDatabase.kt   # Room database
│   ├── dao/
│   │   └── UserDao.kt       # Database operations
│   ├── entity/
│   │   └── UserEntity.kt    # DB table representation
│   └── keystore/
│       └── KeyStoreManager.kt # Encrypted storage
│
├── remote/
│   ├── api/
│   │   ├── UserApiService.kt
│   │   └── tss/
│   │       └── KeyGenApiService.kt
│   └── dto/
│       ├── UserDto.kt
│       └── tss/
│           └── KeyGenDtos.kt
│
├── repository/
│   ├── UserRepositoryImpl.kt
│   └── tss/
│       └── KeyGenRepositoryImpl.kt
│
└── mapper/
    ├── Mapper.kt            # Mapper interface
    └── UserMappers.kt       # User transformations
```

### Presentation Layer (`presentation/`)

```
presentation/
├── common/
│   └── base/
│       ├── BaseViewModel.kt # Common ViewModel logic
│       └── UIState.kt       # State sealed class
│
└── features/
    ├── setup/               # TSS Setup feature
    │   ├── ui/
    │   │   └── SetupFragment.kt
    │   └── viewmodel/
    │       └── SetupViewModel.kt
    │
    └── user/                # User management feature
        ├── ui/
        │   ├── UserListFragment.kt
        │   └── UserAdapter.kt
        └── viewmodel/
            └── UserViewModel.kt
```

---

## Data Flow Examples

### KeyGen Flow

```
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│   Setup     │     │   KeyGen    │     │   KeyGen    │
│  Fragment   │────►│  ViewModel  │────►│   UseCase   │
└─────────────┘     └─────────────┘     └─────────────┘
                                               │
                                               ▼
                                        ┌─────────────┐
                                        │   KeyGen    │
                                        │ Repository  │
                                        └─────────────┘
                                               │
                          ┌────────────────────┼────────────────────┐
                          ▼                    ▼                    ▼
                   ┌─────────────┐      ┌─────────────┐      ┌─────────────┐
                   │   KeyGen    │      │  KeyStore   │      │   Health    │
                   │     API     │      │   Manager   │      │    Check    │
                   └─────────────┘      └─────────────┘      └─────────────┘
```

### State Flow

```
User Action → ViewModel → UseCase → Repository → API/DB
                ↓
           StateFlow
                ↓
            Fragment (UI Update)
```

---

## Dependency Injection

### Module Structure

```
di/
├── AppModule.kt        # Application-level dependencies
├── DatabaseModule.kt   # Room database & DAOs
├── NetworkModule.kt    # Retrofit, OkHttp, Moshi
└── RepositoryModule.kt # Repository bindings
```

### Key Bindings

```kotlin
// NetworkModule.kt
@Provides
fun provideRetrofit(): Retrofit

@Provides
fun provideKeyGenApiService(retrofit: Retrofit): KeyGenApiService

// RepositoryModule.kt
@Binds
fun bindKeyGenRepository(impl: KeyGenRepositoryImpl): KeyGenRepository
```

---

## Adding New Features

### Step-by-Step Guide

1. **Domain Layer First**
   ```kotlin
   // 1. Create model
   data class NewFeature(val id: String, val name: String)

   // 2. Create repository interface
   interface NewFeatureRepository {
       suspend fun getAll(): Result<List<NewFeature>>
   }

   // 3. Create use case
   class GetNewFeaturesUseCase @Inject constructor(
       private val repository: NewFeatureRepository
   ) {
       suspend operator fun invoke(): Result<List<NewFeature>>
   }
   ```

2. **Data Layer**
   ```kotlin
   // 4. Create DTO
   @JsonClass(generateAdapter = true)
   data class NewFeatureDto(val id: String, val name: String)

   // 5. Create API service
   interface NewFeatureApiService {
       @GET("/features")
       suspend fun getAll(): Response<List<NewFeatureDto>>
   }

   // 6. Implement repository
   class NewFeatureRepositoryImpl @Inject constructor(
       private val api: NewFeatureApiService
   ) : NewFeatureRepository
   ```

3. **DI Bindings**
   ```kotlin
   // 7. Add to NetworkModule
   @Provides
   fun provideNewFeatureApi(retrofit: Retrofit): NewFeatureApiService

   // 8. Add to RepositoryModule
   @Binds
   fun bindNewFeatureRepository(impl: NewFeatureRepositoryImpl): NewFeatureRepository
   ```

4. **Presentation Layer**
   ```kotlin
   // 9. Create ViewModel
   @HiltViewModel
   class NewFeatureViewModel @Inject constructor(
       private val useCase: GetNewFeaturesUseCase
   ) : ViewModel()

   // 10. Create Fragment
   @AndroidEntryPoint
   class NewFeatureFragment : Fragment()
   ```

---

## Best Practices

### Do's

- Keep Domain layer pure (no Android imports)
- Use `Result<T>` for error handling
- Use `StateFlow` for reactive state
- Use constructor injection
- Write use cases for complex operations
- Map between layers (DTO → Domain → Entity)

### Don'ts

- Don't import Android classes in Domain
- Don't expose Entities or DTOs to Presentation
- Don't call APIs directly from ViewModels
- Don't use callbacks (use suspend/Flow)
- Don't share ViewModels between features
