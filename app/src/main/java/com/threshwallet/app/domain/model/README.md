# Domain Models

This package contains domain entities - pure business objects without any Android or framework dependencies.

## Characteristics:
- **Framework Independent**: No Android-specific code
- **Business Logic**: Represents core business entities
- **Immutable**: Prefer data classes with val properties
- **Validation**: Can contain business validation logic

## Example:
```kotlin
data class User(
    val id: String,
    val name: String,
    val email: String,
    val age: Int
) {
    fun isAdult(): Boolean = age >= 18
}
```

## Guidelines:
- Keep models simple and focused
- Use meaningful names
- Add business validation methods if needed
- Avoid platform-specific types (e.g., Parcelable, Serializable)
