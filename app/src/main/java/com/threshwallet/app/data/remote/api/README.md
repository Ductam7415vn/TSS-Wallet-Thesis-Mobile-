# API Services

This package contains Retrofit API service interfaces.

## Purpose:
- Define HTTP endpoints
- Describe request/response structure
- Type-safe network calls
- Centralized API definition

## Characteristics:
- Interface annotated with Retrofit annotations
- Methods return Response, Call, or suspend functions
- Should use DTOs for request/response bodies
- Should not contain business logic

## Example:
```kotlin
import retrofit2.Response
import retrofit2.http.*

interface UserApiService {

    @GET("users")
    suspend fun getUsers(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20
    ): List<UserDto>

    @GET("users/{id}")
    suspend fun getUserById(
        @Path("id") userId: String
    ): UserDto

    @POST("users")
    suspend fun createUser(
        @Body user: CreateUserRequest
    ): UserDto

    @PUT("users/{id}")
    suspend fun updateUser(
        @Path("id") userId: String,
        @Body user: UpdateUserRequest
    ): UserDto

    @DELETE("users/{id}")
    suspend fun deleteUser(
        @Path("id") userId: String
    ): Response<Unit>

    @GET("users/search")
    suspend fun searchUsers(
        @QueryMap filters: Map<String, String>
    ): List<UserDto>

    @Multipart
    @POST("users/{id}/avatar")
    suspend fun uploadAvatar(
        @Path("id") userId: String,
        @Part("avatar") avatar: MultipartBody.Part
    ): UserDto
}
```

## Common Annotations:
- `@GET`, `@POST`, `@PUT`, `@DELETE`, `@PATCH`: HTTP methods
- `@Path`: Replace path parameter (e.g., /users/{id})
- `@Query`: Add query parameter (e.g., ?page=1)
- `@QueryMap`: Add multiple query parameters
- `@Body`: Request body for POST/PUT
- `@Header`: Add custom header
- `@Headers`: Add multiple headers
- `@Multipart`: For file uploads
- `@Part`: Multipart request part

## Response Handling:
```kotlin
// Direct return (throws exception on error)
suspend fun getUsers(): List<UserDto>

// Response wrapper (check isSuccessful)
suspend fun getUsers(): Response<List<UserDto>>

// Result wrapper (custom error handling)
suspend fun getUsers(): Result<List<UserDto>>
```

## Guidelines:
- Use suspend functions for coroutine support
- Group related endpoints in same service interface
- Use DTOs for all request/response bodies
- Handle authentication in OkHttp interceptor, not in service
- Keep services focused and cohesive
- Document expected status codes
- Provide services via Hilt in `NetworkModule`

## Providing in Hilt:
```kotlin
@Provides
@Singleton
fun provideUserApiService(retrofit: Retrofit): UserApiService {
    return retrofit.create(UserApiService::class.java)
}
```

## Error Handling:
- Network errors are thrown as exceptions
- Handle in repository layer
- Use try-catch in repository implementations
- Consider using Result wrapper for better error handling
