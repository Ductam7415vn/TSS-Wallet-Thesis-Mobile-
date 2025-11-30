package com.threshwallet.app.data.mapper

/**
 * Base interface for mapping between different data representations
 *
 * @param I Input type (usually DTO or Entity)
 * @param O Output type (usually Domain Model)
 */
interface Mapper<I, O> {
    /**
     * Map from input type to output type
     */
    fun mapFrom(input: I): O

    /**
     * Map a list of input items to output items
     */
    fun mapFromList(input: List<I>): List<O> {
        return input.map { mapFrom(it) }
    }
}

/**
 * Bidirectional mapper for two-way conversions
 */
interface BidirectionalMapper<I, O> : Mapper<I, O> {
    /**
     * Map from output type back to input type
     */
    fun mapTo(output: O): I

    /**
     * Map a list of output items to input items
     */
    fun mapToList(output: List<O>): List<I> {
        return output.map { mapTo(it) }
    }
}

/**
 * Example Usage:
 *
 * // One-way mapper (DTO -> Domain)
 * class UserDtoMapper : Mapper<UserDto, User> {
 *     override fun mapFrom(input: UserDto): User {
 *         return User(
 *             id = input.id,
 *             name = input.name,
 *             email = input.email
 *         )
 *     }
 * }
 *
 * // Two-way mapper (Entity <-> Domain)
 * class UserEntityMapper : BidirectionalMapper<UserEntity, User> {
 *     override fun mapFrom(input: UserEntity): User {
 *         return User(
 *             id = input.id,
 *             name = input.name,
 *             email = input.email
 *         )
 *     }
 *
 *     override fun mapTo(output: User): UserEntity {
 *         return UserEntity(
 *             id = output.id,
 *             name = output.name,
 *             email = output.email
 *         )
 *     }
 * }
 */
