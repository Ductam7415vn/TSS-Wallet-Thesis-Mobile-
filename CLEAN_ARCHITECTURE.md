# Clean Architecture Setup - Android Project

## Tổng Quan (Overview)

Project này đã được setup với **Clean Architecture** chuẩn, tuân theo các nguyên tắc SOLID và Separation of Concerns. Architecture này giúp:

- ✅ **Testability**: Dễ dàng test từng layer độc lập
- ✅ **Maintainability**: Code rõ ràng, dễ bảo trì
- ✅ **Scalability**: Dễ mở rộng thêm tính năng
- ✅ **Independence**: Các layer không phụ thuộc lẫn nhau
- ✅ **Reusability**: Tái sử dụng code hiệu quả

---

## Cấu Trúc Project (Project Structure)

```
com.threshwallet.app/
│
├── di/                              # Dependency Injection (Hilt modules)
│   ├── AppModule.kt                 # Application-level dependencies
│   ├── DatabaseModule.kt            # Room database dependencies
│   ├── NetworkModule.kt             # Retrofit & OkHttp dependencies
│   └── RepositoryModule.kt          # Repository bindings
│
├── data/                            # DATA LAYER
│   ├── local/                       # Local data sources
│   │   ├── dao/                     # Room DAOs
│   │   ├── entity/                  # Room entities
│   │   └── database/                # Database setup
│   │
│   ├── remote/                      # Remote data sources
│   │   ├── api/                     # Retrofit API services
│   │   └── dto/                     # Data Transfer Objects
│   │
│   ├── repository/                  # Repository implementations
│   └── mapper/                      # Data mappers (DTO/Entity <-> Domain)
│
├── domain/                          # DOMAIN LAYER (Business Logic)
│   ├── model/                       # Domain entities (business objects)
│   ├── repository/                  # Repository interfaces
│   └── usecase/                     # Use cases (business operations)
│       └── base/                    # Base use case classes
│
├── presentation/                    # PRESENTATION LAYER (UI)
│   ├── common/                      # Shared presentation components
│   │   ├── base/                    # Base classes (Activity, Fragment, ViewModel)
│   │   └── util/                    # UI utilities and extensions
│   │
│   └── features/                    # Feature modules
│       └── user/                    # Example: User feature
│           ├── ui/                  # Fragments & Activities
│           ├── viewmodel/           # ViewModels
│           └── adapter/             # RecyclerView adapters
│
└── util/                            # App-wide utilities

```

---

## 3 Tầng Clean Architecture (3 Layers)

### 1. 🎯 PRESENTATION LAYER (UI Layer)

**Trách nhiệm:**
- Hiển thị UI và tương tác với user
- Observe data từ ViewModel
- Không chứa business logic

**Components:**
- **Activities/Fragments**: UI components
- **ViewModels**: Quản lý UI state và logic
- **Adapters**: RecyclerView adapters
- **UI State**: Pattern để quản lý trạng thái UI

**Ví dụ: UserListFragment**
```kotlin
@AndroidEntryPoint
class UserListFragment : BaseFragment<FragmentUserListBinding>() {
    private val viewModel: UserViewModel by viewModels()

    private fun observeUsersState() {
        viewModel.usersState.collect { state ->
            state
                .onLoading { showLoading() }
                .onSuccess { users -> showUsers(users) }
                .onError { message -> showError(message) }
        }
    }
}
```

**Files:**
- `presentation/common/base/BaseActivity.kt`
- `presentation/common/base/BaseFragment.kt`
- `presentation/common/base/BaseViewModel.kt`
- `presentation/common/base/UIState.kt`

---

### 2. 🎯 DOMAIN LAYER (Business Logic Layer)

**Trách nhiệm:**
- Chứa business logic thuần túy
- Độc lập với framework (Android, UI, Database, API)
- Định nghĩa "what to do", không "how to do"

**Components:**
- **Models**: Domain entities (business objects)
- **Repository Interfaces**: Contracts cho data operations
- **Use Cases**: Encapsulate business operations

**Ví dụ: GetUsersUseCase**
```kotlin
class GetUsersUseCase @Inject constructor(
    private val userRepository: UserRepository
) : NoParamsUseCase<List<User>>() {

    override suspend fun execute(): List<User> {
        val users = userRepository.getUsers()
        // Business logic: Filter users with invalid emails
        return users.filter { it.hasValidEmail() }
    }
}
```

**Files:**
- `domain/model/User.kt` - Domain model
- `domain/repository/UserRepository.kt` - Repository interface
- `domain/usecase/GetUsersUseCase.kt` - Use case
- `domain/usecase/base/UseCase.kt` - Base use case class

---

### 3. 🎯 DATA LAYER (Data Access Layer)

**Trách nhiệm:**
- Implement repository interfaces
- Quản lý data sources (API, Database, Cache)
- Map between data types (DTO/Entity -> Domain)
- Caching strategy

**Components:**
- **Repository Implementations**: Implement domain repository interfaces
- **DAOs**: Room database access
- **API Services**: Retrofit API definitions
- **DTOs**: API response/request objects
- **Entities**: Database table objects
- **Mappers**: Convert between data types

**Ví dụ: UserRepositoryImpl**
```kotlin
class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val userApiService: UserApiService,
    private val userDtoMapper: UserDtoMapper,
    private val userEntityMapper: UserEntityMapper
) : UserRepository {

    override suspend fun getUsers(): List<User> {
        return try {
            // Fetch from API
            val dtos = userApiService.getUsers()
            val users = userDtoMapper.mapFromList(dtos)

            // Cache in database
            val entities = userEntityMapper.mapToList(users)
            userDao.insertAll(entities)

            users
        } catch (e: Exception) {
            // Fallback to cache
            val entities = userDao.getAll()
            userEntityMapper.mapFromList(entities)
        }
    }
}
```

**Files:**
- `data/repository/UserRepositoryImpl.kt`
- `data/local/dao/UserDao.kt`
- `data/local/entity/UserEntity.kt`
- `data/remote/api/UserApiService.kt`
- `data/remote/dto/UserDto.kt`
- `data/mapper/UserMappers.kt`

---

## Dependency Flow (Luồng Phụ Thuộc)

```
┌─────────────────────────────────────────┐
│      PRESENTATION LAYER (UI)            │
│  Fragment -> ViewModel -> UI State      │
└──────────────┬──────────────────────────┘
               │ depends on
               ↓
┌─────────────────────────────────────────┐
│       DOMAIN LAYER (Business)           │
│  Use Cases -> Repository Interface      │
│            -> Domain Models              │
└──────────────┬──────────────────────────┘
               │ depends on
               ↓
┌─────────────────────────────────────────┐
│        DATA LAYER (Data Access)         │
│  Repository Impl -> DAO + API Service   │
│                  -> Mappers             │
└─────────────────────────────────────────┘
```

**Dependency Rule:**
- ✅ Outer layers depend on inner layers
- ❌ Inner layers NEVER depend on outer layers
- ✅ Domain layer is the center (most stable)

---

## Dependency Injection với Hilt

### Setup

**1. Application Class**
```kotlin
@HiltAndroidApp
class MyApp : Application()
```

**2. Activity/Fragment**
```kotlin
@AndroidEntryPoint
class MainActivity : AppCompatActivity()

@AndroidEntryPoint
class UserListFragment : BaseFragment<FragmentUserListBinding>()
```

**3. ViewModel**
```kotlin
@HiltViewModel
class UserViewModel @Inject constructor(
    private val getUsersUseCase: GetUsersUseCase
) : BaseViewModel()
```

### Hilt Modules

**AppModule** - Application-level dependencies
```kotlin
@Module
@InstallIn(SingletonComponent::class)
object AppModule
```

**DatabaseModule** - Room database
```kotlin
@Provides
@Singleton
fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase
```

**NetworkModule** - Retrofit & OkHttp
```kotlin
@Provides
@Singleton
fun provideRetrofit(okHttpClient: OkHttpClient, moshi: Moshi): Retrofit
```

**RepositoryModule** - Repository bindings
```kotlin
@Binds
@Singleton
abstract fun bindUserRepository(impl: UserRepositoryImpl): UserRepository
```

---

## Ví Dụ Thực Tế: User Feature

### Flow Hoàn Chỉnh

1. **User taps "Load Users" button**
   ```
   Fragment -> ViewModel.loadUsers()
   ```

2. **ViewModel calls UseCase**
   ```kotlin
   viewModelScope.launch {
       _usersState.value = UIState.Loading
       val result = getUsersUseCase()
       handleResult(result) { users ->
           _usersState.value = UIState.Success(users)
       }
   }
   ```

3. **UseCase executes business logic**
   ```kotlin
   override suspend fun execute(): List<User> {
       val users = userRepository.getUsers()
       return users.filter { it.hasValidEmail() }
   }
   ```

4. **Repository fetches data**
   ```kotlin
   // Try API first
   val dtos = userApiService.getUsers()
   val users = mapper.mapFromList(dtos)

   // Cache in database
   userDao.insertAll(entities)

   // Return domain models
   return users
   ```

5. **Fragment observes state changes**
   ```kotlin
   state.onSuccess { users ->
       adapter.submitList(users)
   }
   ```

---

## Technologies & Libraries

### Core
- **Kotlin** - Programming language
- **Coroutines** - Async operations
- **Flow/StateFlow** - Reactive streams

### Dependency Injection
- **Hilt** - DI framework by Google

### Networking
- **Retrofit** - REST API client
- **OkHttp** - HTTP client
- **Moshi** - JSON parsing

### Local Database
- **Room** - SQLite wrapper

### UI
- **View Binding** - Type-safe view access
- **Navigation Component** - Fragment navigation
- **RecyclerView** - List display
- **SwipeRefreshLayout** - Pull to refresh
- **Material Design** - UI components

### Image Loading
- **Coil** - Image loading library

### Testing
- **JUnit** - Unit testing
- **MockK** - Mocking framework
- **Turbine** - Flow testing
- **Coroutines Test** - Coroutine testing

---

## Hướng Dẫn Thêm Feature Mới

### 1. Tạo Domain Layer

```kotlin
// domain/model/Product.kt
data class Product(val id: String, val name: String, val price: Double)

// domain/repository/ProductRepository.kt
interface ProductRepository {
    suspend fun getProducts(): List<Product>
}

// domain/usecase/GetProductsUseCase.kt
class GetProductsUseCase @Inject constructor(
    private val repository: ProductRepository
) : NoParamsUseCase<List<Product>>() {
    override suspend fun execute() = repository.getProducts()
}
```

### 2. Tạo Data Layer

```kotlin
// data/remote/dto/ProductDto.kt
@JsonClass(generateAdapter = true)
data class ProductDto(val id: String, val name: String, val price: Double)

// data/local/entity/ProductEntity.kt
@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val price: Double
)

// data/mapper/ProductMappers.kt
class ProductDtoMapper @Inject constructor() : Mapper<ProductDto, Product>
class ProductEntityMapper @Inject constructor() : BidirectionalMapper<ProductEntity, Product>

// data/local/dao/ProductDao.kt
@Dao interface ProductDao { /* CRUD operations */ }

// data/remote/api/ProductApiService.kt
interface ProductApiService {
    @GET("products") suspend fun getProducts(): List<ProductDto>
}

// data/repository/ProductRepositoryImpl.kt
class ProductRepositoryImpl @Inject constructor(/* deps */) : ProductRepository
```

### 3. Update Database & Modules

```kotlin
// Update AppDatabase
@Database(entities = [UserEntity::class, ProductEntity::class], version = 2)
abstract class AppDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
}

// Update DatabaseModule
@Provides @Singleton
fun provideProductDao(db: AppDatabase) = db.productDao()

// Update NetworkModule
@Provides @Singleton
fun provideProductApiService(retrofit: Retrofit) =
    retrofit.create(ProductApiService::class.java)

// Update RepositoryModule
@Binds @Singleton
abstract fun bindProductRepository(impl: ProductRepositoryImpl): ProductRepository
```

### 4. Tạo Presentation Layer

```kotlin
// presentation/features/product/viewmodel/ProductViewModel.kt
@HiltViewModel
class ProductViewModel @Inject constructor(
    private val getProductsUseCase: GetProductsUseCase
) : BaseViewModel() {
    private val _productsState = MutableStateFlow<UIState<List<Product>>>(UIState.Idle)
    val productsState: StateFlow<UIState<List<Product>>> = _productsState.asStateFlow()

    fun loadProducts() { /* implementation */ }
}

// presentation/features/product/ui/ProductListFragment.kt
@AndroidEntryPoint
class ProductListFragment : BaseFragment<FragmentProductListBinding>() {
    private val viewModel: ProductViewModel by viewModels()
    /* implementation */
}
```

---

## Best Practices

### ✅ DO

1. **Keep domain layer pure** - No Android/framework dependencies
2. **Use dependency injection** - Constructor injection with Hilt
3. **Handle errors gracefully** - Use Result/UIState patterns
4. **Write tests** - Test each layer independently
5. **Use meaningful names** - Clear, descriptive naming
6. **Single Responsibility** - One class, one purpose
7. **Immutable data** - Use `val` and data classes
8. **Offline-first** - Cache data locally
9. **Reactive UI** - Use Flow/StateFlow for data streams

### ❌ DON'T

1. **Don't mix layers** - Keep separation of concerns
2. **Don't pass Android types to domain** - Context, Bundle, etc.
3. **Don't use LiveData in domain** - Domain should be framework-agnostic
4. **Don't expose DTOs/Entities** - Always map to domain models
5. **Don't put business logic in UI** - Use ViewModels and UseCases
6. **Don't hardcode values** - Use constants or resources
7. **Don't block main thread** - Use coroutines for async work

---

## Testing Strategy

### Unit Tests

```kotlin
// Domain Layer - Test use cases
class GetUsersUseCaseTest {
    @Test fun `test get users filters invalid emails`() { }
}

// Data Layer - Test repositories
class UserRepositoryImplTest {
    @Test fun `test offline-first caching`() { }
}

// Presentation Layer - Test ViewModels
class UserViewModelTest {
    @Test fun `test load users updates state correctly`() { }
}
```

### Instrumentation Tests

```kotlin
// Test Room DAOs
@Test fun insertAndGetUser() { }

// Test UI with Espresso
@Test fun displayUsersInRecyclerView() { }
```

---

## Configuration Files

### build.gradle.kts (app)
- View Binding enabled
- KSP for annotation processing
- Hilt plugin
- Navigation SafeArgs plugin

### libs.versions.toml
- Centralized dependency management
- Version catalog

### AndroidManifest.xml
- Hilt Application class
- Internet permission

---

## Useful Commands

```bash
# Build project
./gradlew build

# Run unit tests
./gradlew test

# Run instrumentation tests
./gradlew connectedAndroidTest

# Generate Room schema
./gradlew :app:kspDebugKotlin
```

---

## Tài Liệu Tham Khảo (References)

- [Android Clean Architecture Guide](https://developer.android.com/topic/architecture)
- [Hilt Documentation](https://dagger.dev/hilt/)
- [Kotlin Coroutines](https://kotlinlang.org/docs/coroutines-overview.html)
- [Room Database](https://developer.android.com/training/data-storage/room)
- [Retrofit](https://square.github.io/retrofit/)

---

## 📝 Notes

- **API Base URL**: Update `BASE_URL` in `NetworkModule.kt` with your actual API endpoint
- **Database Version**: Increment version in `AppDatabase.kt` when changing schema
- **Offline First**: Current implementation uses offline-first caching strategy
- **Error Handling**: Global error handling in `BaseViewModel`
- **Logging**: OkHttp logging interceptor enabled (disable in production)

---

**Clean Architecture Setup Complete! ✅**

Start building amazing features with a solid, maintainable, and testable codebase!
