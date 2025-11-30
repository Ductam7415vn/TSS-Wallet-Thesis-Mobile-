# Coding Rules & Conventions

## MUST READ Before Making Changes

This document defines the coding standards for ThreshWallet. All code changes MUST follow these rules.

---

## 1. Architecture Rules

### Layer Dependencies

```
✅ ALLOWED:
   Presentation → Domain
   Data → Domain

❌ FORBIDDEN:
   Domain → Presentation
   Domain → Data
   Presentation → Data (directly)
```

### Import Rules

```kotlin
// ✅ Domain layer - Pure Kotlin only
package com.threshwallet.app.domain.model

data class User(val id: String, val name: String)

// ❌ Domain layer - NO Android imports
import android.util.Log  // FORBIDDEN in domain layer
```

---

## 2. Naming Conventions

### Classes

| Type | Pattern | Example |
|------|---------|---------|
| Domain Model | `PascalCase` | `User`, `KeyShare` |
| DTO | `*Dto`, `*Request`, `*Response` | `UserDto`, `StartKeyGenRequest` |
| Entity | `*Entity` | `UserEntity` |
| Repository Interface | `*Repository` | `UserRepository` |
| Repository Impl | `*RepositoryImpl` | `UserRepositoryImpl` |
| UseCase | `*UseCase` | `GetUsersUseCase` |
| ViewModel | `*ViewModel` | `SetupViewModel` |
| Fragment | `*Fragment` | `SetupFragment` |
| Activity | `*Activity` | `MainActivity` |
| Adapter | `*Adapter` | `UserAdapter` |
| Module (Hilt) | `*Module` | `NetworkModule` |

### Functions

```kotlin
// UseCase - use operator invoke
class GetUsersUseCase {
    suspend operator fun invoke(): Result<List<User>>
}

// Repository - verb + noun
interface UserRepository {
    suspend fun getUsers(): List<User>
    suspend fun getUserById(id: String): User?
    suspend fun saveUser(user: User)
    suspend fun deleteUser(id: String)
}

// ViewModel - action verbs
class UserViewModel {
    fun loadUsers()
    fun refreshUsers()
    fun selectUser(user: User)
}
```

### Variables

```kotlin
// Private mutable, public immutable pattern
private val _state = MutableStateFlow<UIState<T>>(UIState.Idle)
val state: StateFlow<UIState<T>> = _state.asStateFlow()

// Use descriptive names
val userList: List<User>      // ✅
val list: List<User>          // ❌

val isLoading: Boolean        // ✅
val loading: Boolean          // ❌

val errorMessage: String      // ✅
val msg: String               // ❌
```

---

## 3. File Organization

### One Class Per File

```kotlin
// ✅ User.kt
data class User(val id: String, val name: String)

// ✅ Admin.kt (separate file)
data class Admin(val id: String, val name: String, val role: String)
```

### Exception: Sealed Classes

```kotlin
// ✅ UIState.kt - sealed class with subclasses in same file
sealed class UIState<out T> {
    object Idle : UIState<Nothing>()
    object Loading : UIState<Nothing>()
    data class Success<T>(val data: T) : UIState<T>()
    data class Error(val message: String) : UIState<Nothing>()
}
```

### Package Structure

```
feature/
├── ui/
│   ├── FeatureFragment.kt
│   └── FeatureAdapter.kt
└── viewmodel/
    └── FeatureViewModel.kt
```

---

## 4. Dependency Injection

### Always Use Constructor Injection

```kotlin
// ✅ Correct
@HiltViewModel
class UserViewModel @Inject constructor(
    private val getUsersUseCase: GetUsersUseCase
) : ViewModel()

// ❌ Wrong - field injection
@HiltViewModel
class UserViewModel : ViewModel() {
    @Inject
    lateinit var getUsersUseCase: GetUsersUseCase
}
```

### Provide Dependencies in Modules

```kotlin
// NetworkModule.kt
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideRetrofit(): Retrofit = Retrofit.Builder()
        .baseUrl(AppConfig.BACKEND_URL)
        .build()
}

// RepositoryModule.kt
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl
    ): UserRepository
}
```

---

## 5. Coroutines & Flow

### Use Structured Concurrency

```kotlin
// ✅ Correct - viewModelScope
class UserViewModel @Inject constructor(...) : ViewModel() {
    fun loadUsers() {
        viewModelScope.launch {
            // async operation
        }
    }
}

// ❌ Wrong - GlobalScope
fun loadUsers() {
    GlobalScope.launch {  // NEVER use GlobalScope
        // async operation
    }
}
```

### StateFlow for State

```kotlin
// ✅ Use StateFlow
private val _state = MutableStateFlow<UIState<List<User>>>(UIState.Idle)
val state: StateFlow<UIState<List<User>>> = _state.asStateFlow()

// ❌ Don't use LiveData for new code
private val _state = MutableLiveData<UIState<List<User>>>()
```

### Collect in Lifecycle

```kotlin
// ✅ Correct - lifecycle aware
viewLifecycleOwner.lifecycleScope.launch {
    viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
        viewModel.state.collect { state ->
            updateUI(state)
        }
    }
}

// ❌ Wrong - not lifecycle aware
lifecycleScope.launch {
    viewModel.state.collect { state ->
        updateUI(state)
    }
}
```

---

## 6. Error Handling

### Use Result<T>

```kotlin
// ✅ Return Result<T> for operations that can fail
suspend fun getUsers(): Result<List<User>> {
    return try {
        val users = api.getUsers()
        Result.success(users)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

// ✅ Handle Result
val result = repository.getUsers()
result.fold(
    onSuccess = { users -> _state.value = UIState.Success(users) },
    onFailure = { error -> _state.value = UIState.Error(error.message) }
)
```

### Don't Swallow Exceptions

```kotlin
// ❌ Wrong - swallowing exception
try {
    api.getUsers()
} catch (e: Exception) {
    // Empty catch block
}

// ✅ Correct - log and handle
try {
    api.getUsers()
} catch (e: Exception) {
    Log.e(TAG, "Failed to get users", e)
    throw e  // or return Result.failure(e)
}
```

---

## 7. API & Network

### Use Retrofit Interface

```kotlin
interface UserApiService {
    @GET("/users")
    suspend fun getUsers(): Response<List<UserDto>>

    @GET("/users/{id}")
    suspend fun getUser(@Path("id") id: String): Response<UserDto>

    @POST("/users")
    suspend fun createUser(@Body user: UserDto): Response<UserDto>
}
```

### Check Response Success

```kotlin
suspend fun getUsers(): Result<List<User>> {
    return try {
        val response = api.getUsers()
        if (response.isSuccessful) {
            val users = response.body()?.map { it.toDomain() } ?: emptyList()
            Result.success(users)
        } else {
            Result.failure(Exception("API error: ${response.code()}"))
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
```

---

## 8. Data Mapping

### Use Extension Functions

```kotlin
// UserMappers.kt

// DTO → Domain
fun UserDto.toDomain(): User = User(
    id = this.id,
    name = this.name,
    email = this.email
)

// Domain → Entity
fun User.toEntity(): UserEntity = UserEntity(
    id = this.id,
    name = this.name,
    email = this.email
)

// Entity → Domain
fun UserEntity.toDomain(): User = User(
    id = this.id,
    name = this.name,
    email = this.email
)
```

### Never Expose DTOs/Entities to Presentation

```kotlin
// ✅ Correct - return Domain model
suspend fun getUsers(): List<User>

// ❌ Wrong - exposing DTO
suspend fun getUsers(): List<UserDto>
```

---

## 9. UI Patterns

### ViewBinding

```kotlin
class SetupFragment : Fragment() {

    private var _binding: FragmentSetupBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(...): View {
        _binding = FragmentSetupBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null  // Prevent memory leak
    }
}
```

### ViewModel with Hilt

```kotlin
@AndroidEntryPoint
class SetupFragment : Fragment() {

    private val viewModel: SetupViewModel by viewModels()

    // Use viewModel...
}
```

---

## 10. Code Style

### Formatting

```kotlin
// Max line length: 120 characters
// Indentation: 4 spaces (no tabs)
// Braces: K&R style

if (condition) {
    doSomething()
} else {
    doSomethingElse()
}

// When expression
when (state) {
    is UIState.Idle -> showIdle()
    is UIState.Loading -> showLoading()
    is UIState.Success -> showData(state.data)
    is UIState.Error -> showError(state.message)
}
```

### Comments

```kotlin
// ✅ Document public APIs
/**
 * Executes KeyGen for this device.
 *
 * @param partyId The party ID for this device
 * @param walletId The wallet ID
 * @return KeyShare if successful
 */
suspend fun executeKeyGen(partyId: String, walletId: String): Result<KeyShare>

// ❌ Don't state the obvious
val count = 0  // Initialize count to zero  ← Unnecessary
```

### Kotlin Idioms

```kotlin
// ✅ Use null safety
val name = user?.name ?: "Unknown"

// ✅ Use scope functions
user?.let {
    saveUser(it)
}

// ✅ Use data classes
data class User(val id: String, val name: String)

// ✅ Use sealed classes for states
sealed class UIState<out T> { ... }

// ✅ Use extension functions
fun String.isValidEmail(): Boolean = ...
```

---

## 11. Testing

### Test Naming

```kotlin
@Test
fun `getUsers returns success when API succeeds`() { }

@Test
fun `getUsers returns failure when API throws exception`() { }
```

### Use MockK

```kotlin
@Test
fun `test with mock`() {
    val mockRepository = mockk<UserRepository>()
    coEvery { mockRepository.getUsers() } returns listOf(user)

    // Test...

    coVerify { mockRepository.getUsers() }
}
```

---

## 12. Security

### Never Log Sensitive Data

```kotlin
// ❌ Wrong
Log.d(TAG, "Key share: $shareData")

// ✅ Correct
Log.d(TAG, "Key share saved for party: $partyId")
```

### Use Encrypted Storage for Keys

```kotlin
// Always use KeyStoreManager for sensitive data
keyStoreManager.saveKeyShare(keyShare)
```

---

## Quick Reference

### Checklist Before Commit

- [ ] No Android imports in domain layer
- [ ] All ViewModels use @HiltViewModel
- [ ] All Fragments use @AndroidEntryPoint
- [ ] StateFlow used (not LiveData)
- [ ] Result<T> for fallible operations
- [ ] Proper null safety
- [ ] ViewBinding cleanup in onDestroyView
- [ ] No GlobalScope usage
- [ ] DTOs/Entities mapped to Domain
- [ ] Meaningful variable names
