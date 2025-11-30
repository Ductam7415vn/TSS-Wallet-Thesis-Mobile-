package com.threshwallet.app.data.mapper

import com.threshwallet.app.data.remote.dto.tss.SerializedMessageDto
import com.threshwallet.app.domain.model.tss.SerializedMessage

/**
 * Mapper functions for TSS-related models
 */

// ============================================================================
// SerializedMessage Mappers
// ============================================================================

/**
 * Convert DTO to Domain model
 */
fun SerializedMessageDto.toDomain(): SerializedMessage {
    return SerializedMessage(
        round = this.round,
        from = this.from,
        to = this.to,
        isBroadcast = this.isBroadcast,
        payload = this.payload,
        sessionId = this.sessionId,
        timestamp = this.timestamp
    )
}

/**
 * Convert Domain model to DTO
 */
fun SerializedMessage.toDto(): SerializedMessageDto {
    return SerializedMessageDto(
        round = this.round,
        from = this.from,
        to = this.to,
        isBroadcast = this.isBroadcast,
        payload = this.payload,
        sessionId = this.sessionId,
        timestamp = this.timestamp
    )
}

/**
 * Convert list of DTOs to Domain models
 */
fun List<SerializedMessageDto>.toDomainList(): List<SerializedMessage> {
    return this.map { it.toDomain() }
}

/**
 * Convert list of Domain models to DTOs
 */
fun List<SerializedMessage>.toDtoList(): List<SerializedMessageDto> {
    return this.map { it.toDto() }
}
