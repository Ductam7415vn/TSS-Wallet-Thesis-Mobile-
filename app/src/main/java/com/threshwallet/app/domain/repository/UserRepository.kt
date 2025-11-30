package com.threshwallet.app.domain.repository

import com.threshwallet.app.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for User operations
 * Defines the contract for data operations without specifying implementation
 */
interface UserRepository {

    /**
     * Get all users from data source (network + cache)
     * @return Flow of user list that updates when data changes
     */
    fun getUsersFlow(): Flow<List<User>>

    /**
     * Get all users (one-time fetch)
     */
    suspend fun getUsers(): List<User>

    /**
     * Get user by ID
     */
    suspend fun getUserById(id: String): User?

    /**
     * Save a new user or update existing
     */
    suspend fun saveUser(user: User)

    /**
     * Delete user by ID
     */
    suspend fun deleteUser(id: String)

    /**
     * Refresh users from remote source
     */
    suspend fun refreshUsers()
}
