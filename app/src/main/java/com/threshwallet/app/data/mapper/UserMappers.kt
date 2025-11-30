package com.threshwallet.app.data.mapper

import com.threshwallet.app.data.local.entity.UserEntity
import com.threshwallet.app.data.remote.dto.UserDto
import com.threshwallet.app.domain.model.User
import javax.inject.Inject

/**
 * Mapper for converting UserDto (API) to User (Domain)
 */
class UserDtoMapper @Inject constructor() : Mapper<UserDto, User> {
    override fun mapFrom(input: UserDto): User {
        return User(
            id = input.id,
            name = input.name,
            email = input.email,
            avatarUrl = input.avatarUrl,
            createdAt = input.createdAt ?: System.currentTimeMillis()
        )
    }
}

/**
 * Bidirectional mapper for converting between UserEntity (Database) and User (Domain)
 */
class UserEntityMapper @Inject constructor() : BidirectionalMapper<UserEntity, User> {

    override fun mapFrom(input: UserEntity): User {
        return User(
            id = input.id,
            name = input.name,
            email = input.email,
            avatarUrl = input.avatarUrl,
            createdAt = input.createdAt
        )
    }

    override fun mapTo(output: User): UserEntity {
        return UserEntity(
            id = output.id,
            name = output.name,
            email = output.email,
            avatarUrl = output.avatarUrl,
            createdAt = output.createdAt
        )
    }
}
