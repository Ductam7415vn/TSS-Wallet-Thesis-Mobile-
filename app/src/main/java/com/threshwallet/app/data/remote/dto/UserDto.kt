package com.threshwallet.app.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * Data Transfer Object for User from API
 * Matches the structure of the API response
 */
@JsonClass(generateAdapter = true)
data class UserDto(
    @Json(name = "id")
    val id: String,

    @Json(name = "name")
    val name: String,

    @Json(name = "email")
    val email: String,

    @Json(name = "avatar")
    val avatarUrl: String? = null,

    @Json(name = "created_at")
    val createdAt: Long? = null
)

/**
 * Example API response:
 * {
 *   "id": "123",
 *   "name": "John Doe",
 *   "email": "john@example.com",
 *   "avatar": "https://example.com/avatar.jpg",
 *   "created_at": 1234567890
 * }
 */
