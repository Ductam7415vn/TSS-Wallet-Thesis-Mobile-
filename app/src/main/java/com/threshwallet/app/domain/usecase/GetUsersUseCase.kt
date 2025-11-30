package com.threshwallet.app.domain.usecase

import com.threshwallet.app.domain.model.User
import com.threshwallet.app.domain.repository.UserRepository
import com.threshwallet.app.domain.usecase.base.NoParamsUseCase
import javax.inject.Inject

/**
 * Use case for getting all users
 * Encapsulates the business logic of fetching users
 *
 * Example: Can add filtering, sorting, or validation logic here
 */
class GetUsersUseCase @Inject constructor(
    private val userRepository: UserRepository
) : NoParamsUseCase<List<User>>() {

    override suspend fun execute(): List<User> {
        // Get users from repository
        val users = userRepository.getUsers()

        // Business logic: Filter out users with invalid emails
        return users.filter { it.hasValidEmail() }

        // Can add more business logic:
        // - Sort by name
        // - Filter by criteria
        // - Transform data
        // - Validate
    }
}
