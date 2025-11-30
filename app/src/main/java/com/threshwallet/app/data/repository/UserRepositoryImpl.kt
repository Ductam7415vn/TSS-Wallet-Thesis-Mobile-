package com.threshwallet.app.data.repository

import com.threshwallet.app.data.local.dao.UserDao
import com.threshwallet.app.data.mapper.UserDtoMapper
import com.threshwallet.app.data.mapper.UserEntityMapper
import com.threshwallet.app.data.remote.api.UserApiService
import com.threshwallet.app.domain.model.User
import com.threshwallet.app.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Implementation of UserRepository
 * Coordinates between local (Room) and remote (API) data sources
 * Implements offline-first caching strategy
 */
class UserRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val userApiService: UserApiService,
    private val userDtoMapper: UserDtoMapper,
    private val userEntityMapper: UserEntityMapper
) : UserRepository {

    /**
     * Get users as Flow for reactive updates
     * Returns cached data from database
     */
    override fun getUsersFlow(): Flow<List<User>> {
        return userDao.getAllFlow().map { entities ->
            userEntityMapper.mapFromList(entities)
        }
    }

    /**
     * Get users with offline-first approach
     * 1. Try to fetch from API
     * 2. Cache results in database
     * 3. If network fails, fallback to cached data
     */
    override suspend fun getUsers(): List<User> {
        return try {
            // Fetch from API
            val dtos = userApiService.getUsers()
            val users = userDtoMapper.mapFromList(dtos)

            // Cache in database
            val entities = userEntityMapper.mapToList(users)
            userDao.insertAll(entities)

            users
        } catch (e: Exception) {
            // Network error - fallback to cache
            e.printStackTrace()
            val entities = userDao.getAll()
            userEntityMapper.mapFromList(entities)
        }
    }

    /**
     * Get user by ID from local cache
     */
    override suspend fun getUserById(id: String): User? {
        return userDao.getById(id)?.let {
            userEntityMapper.mapFrom(it)
        }
    }

    /**
     * Save user to local cache
     */
    override suspend fun saveUser(user: User) {
        val entity = userEntityMapper.mapTo(user)
        userDao.insert(entity)
    }

    /**
     * Delete user from local cache
     */
    override suspend fun deleteUser(id: String) {
        userDao.deleteById(id)
    }

    /**
     * Force refresh users from remote API
     */
    override suspend fun refreshUsers() {
        val dtos = userApiService.getUsers()
        val users = userDtoMapper.mapFromList(dtos)
        val entities = userEntityMapper.mapToList(users)

        // Clear old data and insert new
        userDao.deleteAll()
        userDao.insertAll(entities)
    }
}
