# Repository Interfaces

This package contains repository interfaces that define contracts for data operations.

## Clean Architecture Principle:
The domain layer defines **what** data operations are needed, but not **how** they are implemented.
The data layer implements these interfaces.

## Characteristics:
- **Interface Only**: No implementation here
- **Framework Independent**: No Android or database-specific code
- **Domain Models**: Uses domain models, not DTOs
- **Abstraction**: Hides data source details (API, Database, Cache)

## Example:
```kotlin
interface UserRepository {
    suspend fun getUsers(): List<User>
    suspend fun getUserById(id: String): User?
    suspend fun saveUser(user: User)
    suspend fun deleteUser(id: String)
}
```

## Benefits:
- **Testability**: Easy to mock for testing
- **Flexibility**: Can switch implementations without changing domain layer
- **Dependency Inversion**: Domain doesn't depend on data layer
- **Single Responsibility**: Clear contracts for data operations

## Implementation:
- Actual implementations live in `data/repository/`
- Use Hilt to bind interfaces to implementations in `di/RepositoryModule.kt`
