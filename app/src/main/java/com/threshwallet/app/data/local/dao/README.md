# Data Access Objects (DAOs)

This package contains Room DAO interfaces for database operations.

## Purpose:
- Define database queries and operations
- Provide abstraction over SQLite
- Type-safe database access
- Compile-time verification of SQL queries

## Characteristics:
- Interface or abstract class annotated with @Dao
- Methods annotated with @Query, @Insert, @Update, @Delete
- Support for suspend functions (coroutines)
- Support for Flow for reactive updates
- Can return LiveData, Flow, or suspend functions

## Example:
```kotlin
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Query("SELECT * FROM users")
    fun getAllFlow(): Flow<List<UserEntity>>

    @Query("SELECT * FROM users")
    suspend fun getAll(): List<UserEntity>

    @Query("SELECT * FROM users WHERE user_id = :id")
    suspend fun getById(id: String): UserEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(user: UserEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<UserEntity>)

    @Update
    suspend fun update(user: UserEntity)

    @Delete
    suspend fun delete(user: UserEntity)

    @Query("DELETE FROM users WHERE user_id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM users")
    suspend fun deleteAll()
}
```

## Guidelines:
- Use `suspend` for one-shot operations
- Use `Flow<T>` for reactive/observable queries
- Use `OnConflictStrategy.REPLACE` for upsert behavior
- Write efficient queries with proper indexes
- Use meaningful method names
- Test complex queries
- Avoid exposing DAOs outside data layer
- Provide DAOs via Hilt in `DatabaseModule`

## Common Annotations:
- `@Query`: Execute custom SQL queries
- `@Insert`: Insert entities
- `@Update`: Update existing entities
- `@Delete`: Delete entities
- `@Transaction`: Mark method as transactional
- `@RawQuery`: Execute runtime-built queries

## Conflict Strategies:
- `REPLACE`: Replace old data with new data
- `IGNORE`: Ignore new data if conflict
- `ABORT`: Abort transaction if conflict
