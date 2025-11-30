package com.threshwallet.app.data.remote.api

import com.threshwallet.app.data.remote.dto.UserDto
import retrofit2.http.*

/**
 * Retrofit API service for User endpoints
 *
 * Base URL is configured in NetworkModule
 * Example: https://api.example.com/
 */
interface UserApiService {

    /**
     * Get all users
     * GET /users
     */
    @GET("users")
    suspend fun getUsers(): List<UserDto>

    /**
     * Get user by ID
     * GET /users/{id}
     */
    @GET("users/{id}")
    suspend fun getUserById(
        @Path("id") userId: String
    ): UserDto

    /**
     * Create new user
     * POST /users
     */
    @POST("users")
    suspend fun createUser(
        @Body user: UserDto
    ): UserDto

    /**
     * Update user
     * PUT /users/{id}
     */
    @PUT("users/{id}")
    suspend fun updateUser(
        @Path("id") userId: String,
        @Body user: UserDto
    ): UserDto

    /**
     * Delete user
     * DELETE /users/{id}
     */
    @DELETE("users/{id}")
    suspend fun deleteUser(
        @Path("id") userId: String
    )
}
