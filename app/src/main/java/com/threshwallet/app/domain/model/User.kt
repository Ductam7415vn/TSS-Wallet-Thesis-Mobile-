package com.threshwallet.app.domain.model

/**
 * Domain model representing a User
 * This is a pure business object without any framework dependencies
 */
data class User(
    val id: String,
    val name: String,
    val email: String,
    val avatarUrl: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    /**
     * Business logic: Check if user has a valid email
     */
    fun hasValidEmail(): Boolean {
        return email.contains("@") && email.contains(".")
    }

    /**
     * Business logic: Get display name (first name only)
     */
    fun getDisplayName(): String {
        return name.split(" ").firstOrNull() ?: name
    }
}
