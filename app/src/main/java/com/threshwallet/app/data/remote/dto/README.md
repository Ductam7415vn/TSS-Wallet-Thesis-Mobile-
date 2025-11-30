# Data Transfer Objects (DTOs)

This package contains DTOs used for API responses and requests.

## Purpose:
- Represent data structure from external APIs
- Match JSON structure exactly
- Should not be used outside the data layer

## Characteristics:
- Annotated with JSON parsing annotations (e.g., @Json from Moshi)
- May have different field names than domain models
- Can include nullable fields as APIs might return incomplete data
- Minimal or no business logic

## Example:
```kotlin
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class UserDto(
    @Json(name = "user_id")
    val id: String,

    @Json(name = "full_name")
    val name: String,

    @Json(name = "email_address")
    val email: String,

    @Json(name = "profile_image_url")
    val profileImageUrl: String?
)
```

## Guidelines:
- Use `@JsonClass(generateAdapter = true)` for Moshi code generation
- Map JSON field names with `@Json(name = "...")` if they differ from Kotlin property names
- Keep DTOs separate from domain models
- Always map DTOs to domain models using Mappers before exposing to domain layer
- Use nullable types for optional API fields
