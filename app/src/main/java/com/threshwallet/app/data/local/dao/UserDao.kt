package com.threshwallet.app.data.local.dao

import androidx.room.*
import com.threshwallet.app.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for User operations
 * Provides type-safe access to the users table
 */
@Dao
interface UserDao {

    /**
     * Get all users as Flow (reactive updates)
     */
    @Query("SELECT * FROM users ORDER BY name ASC")
    fun getAllFlow(): Flow<List<UserEntity>>

    /**
     * Get all users (one-time fetch)
     */
    @Query("SELECT * FROM users ORDER BY name ASC")
    suspend fun getAll(): List<UserEntity>

    /**
     * Get user by ID
     */
    @Query("SELECT * FROM users WHERE user_id = :id")
    suspend fun getById(id: String): UserEntity?

    /**
     * Insert or replace user
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(user: UserEntity)

    /**
     * Insert or replace multiple users
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(users: List<UserEntity>)

    /**
     * Update user
     */
    @Update
    suspend fun update(user: UserEntity)

    /**
     * Delete user
     */
    @Delete
    suspend fun delete(user: UserEntity)

    /**
     * Delete user by ID
     */
    @Query("DELETE FROM users WHERE user_id = :id")
    suspend fun deleteById(id: String)

    /**
     * Delete all users
     */
    @Query("DELETE FROM users")
    suspend fun deleteAll()

    /**
     * Get user count
     */
    @Query("SELECT COUNT(*) FROM users")
    suspend fun getCount(): Int
}
