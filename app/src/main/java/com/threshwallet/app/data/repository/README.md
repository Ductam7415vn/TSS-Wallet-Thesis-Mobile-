# Repository Implementations

This package contains concrete implementations of repository interfaces defined in the domain layer.

## Purpose:
- Implement repository contracts from domain layer
- Coordinate between local and remote data sources
- Handle data caching strategies
- Map between data layer types (DTOs, Entities) and domain models

## Characteristics:
- Implements repository interfaces from `domain/repository/`
- Uses DAOs for local data access
- Uses API services for remote data access
- Uses Mappers to convert between data types
- Handles errors and exceptions
- Can implement caching logic

## Example:
```kotlin
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val userApiService: UserApiService,
    private val userDtoMapper: UserDtoMapper,
    private val userEntityMapper: UserEntityMapper
) : UserRepository {

    override suspend fun getUsers(): List<User> {
        // Try to fetch from API
        return try {
            val dtos = userApiService.getUsers()
            val users = userDtoMapper.mapFromList(dtos)

            // Cache in database
            val entities = userEntityMapper.mapToList(users)
            userDao.insertAll(entities)

            users
        } catch (e: Exception) {
            // Fallback to local cache
            val entities = userDao.getAll()
            userEntityMapper.mapFromList(entities)
        }
    }

    override suspend fun getUserById(id: String): User? {
        return userDao.getById(id)?.let {
            userEntityMapper.mapFrom(it)
        }
    }

    override suspend fun saveUser(user: User) {
        val entity = userEntityMapper.mapTo(user)
        userDao.insert(entity)
    }
}
```

## Guidelines:
- Constructor inject dependencies (DAOs, API services, Mappers)
- Implement all methods from repository interface
- Handle network errors gracefully
- Consider offline-first approach with caching
- Always map data types before returning to domain layer
- Use coroutines for async operations
- Document complex caching strategies
- Register in `di/RepositoryModule.kt` using `@Binds`

## Binding in Hilt:
```kotlin
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl
    ): UserRepository
}
```
