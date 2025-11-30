# Room Database Entities

This package contains Room database entity classes.

## Purpose:
- Represent database table structure
- Define database schema
- Should not be exposed outside the data layer

## Characteristics:
- Annotated with Room annotations (@Entity, @PrimaryKey, etc.)
- Map to database tables
- Can have relationships with other entities
- Should be mapped to domain models before use in domain/presentation layers

## Example:
```kotlin
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ColumnInfo

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey
    @ColumnInfo(name = "user_id")
    val id: String,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "email")
    val email: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
```

## Guidelines:
- Use `@Entity` to mark as database table
- Define table name with `tableName` parameter
- Use `@PrimaryKey` for primary key fields
- Use `@ColumnInfo` to specify column names (optional if name matches)
- Add `@Index` for frequently queried columns
- Use relationships (`@Relation`, `@Embedded`) when needed
- Always map entities to domain models using Mappers
- Keep database-specific details in this layer
