package com.threshwallet.app.serialization

import com.google.gson.Gson
import com.threshwallet.app.data.mapper.toDomain
import com.threshwallet.app.data.mapper.toDto
import com.threshwallet.app.data.remote.dto.tss.SerializedMessageDto
import com.threshwallet.app.domain.model.tss.SerializedMessage
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for TSS message serialization
 */
class SerializationTest {

    private lateinit var gson: Gson

    @Before
    fun setup() {
        gson = Gson()
    }

    // ========================================================================
    // SerializedMessage Tests
    // ========================================================================

    @Test
    fun `test SerializedMessage creation`() {
        val message = SerializedMessage(
            round = 1,
            from = "device1",
            to = listOf("device2", "device3"),
            isBroadcast = true,
            payload = "AgAAAAEBAQEBAAEAAQAA",
            sessionId = "session_123",
            timestamp = 1234567890L
        )

        assertEquals(1, message.round)
        assertEquals("device1", message.from)
        assertEquals(2, message.to.size)
        assertTrue(message.isBroadcast)
        assertEquals("AgAAAAEBAQEBAAEAAQAA", message.payload)
        assertEquals("session_123", message.sessionId)
        assertEquals(1234567890L, message.timestamp)
    }

    @Test
    fun `test SerializedMessageDto to JSON serialization`() {
        val dto = SerializedMessageDto(
            round = 1,
            from = "device1",
            to = listOf("device2", "device3"),
            isBroadcast = true,
            payload = "AgAAAAEBAQEBAAEAAQAA",
            sessionId = "session_123",
            timestamp = 1234567890L
        )

        val json = gson.toJson(dto)

        assertNotNull(json)
        assertTrue(json.contains("\"round\":1"))
        assertTrue(json.contains("\"from\":\"device1\""))
        assertTrue(json.contains("\"isBroadcast\":true"))
        assertTrue(json.contains("\"payload\":\"AgAAAAEBAQEBAAEAAQAA\""))
    }

    @Test
    fun `test JSON to SerializedMessageDto deserialization`() {
        val json = """
            {
                "round": 2,
                "from": "device2",
                "to": ["device1", "device3"],
                "isBroadcast": false,
                "payload": "AQIDBAU=",
                "sessionId": "session_456",
                "timestamp": 9876543210
            }
        """.trimIndent()

        val dto = gson.fromJson(json, SerializedMessageDto::class.java)

        assertNotNull(dto)
        assertEquals(2, dto.round)
        assertEquals("device2", dto.from)
        assertEquals(listOf("device1", "device3"), dto.to)
        assertFalse(dto.isBroadcast)
        assertEquals("AQIDBAU=", dto.payload)
        assertEquals("session_456", dto.sessionId)
        assertEquals(9876543210L, dto.timestamp)
    }

    @Test
    fun `test DTO to Domain mapping`() {
        val dto = SerializedMessageDto(
            round = 1,
            from = "device1",
            to = listOf("device2"),
            isBroadcast = true,
            payload = "test_payload",
            sessionId = "session_test",
            timestamp = 123L
        )

        val domain = dto.toDomain()

        assertEquals(dto.round, domain.round)
        assertEquals(dto.from, domain.from)
        assertEquals(dto.to, domain.to)
        assertEquals(dto.isBroadcast, domain.isBroadcast)
        assertEquals(dto.payload, domain.payload)
        assertEquals(dto.sessionId, domain.sessionId)
        assertEquals(dto.timestamp, domain.timestamp)
    }

    @Test
    fun `test Domain to DTO mapping`() {
        val domain = SerializedMessage(
            round = 3,
            from = "device3",
            to = listOf("device1", "device2"),
            isBroadcast = false,
            payload = "domain_payload",
            sessionId = "session_domain",
            timestamp = 456L
        )

        val dto = domain.toDto()

        assertEquals(domain.round, dto.round)
        assertEquals(domain.from, dto.from)
        assertEquals(domain.to, dto.to)
        assertEquals(domain.isBroadcast, dto.isBroadcast)
        assertEquals(domain.payload, dto.payload)
        assertEquals(domain.sessionId, dto.sessionId)
        assertEquals(domain.timestamp, dto.timestamp)
    }

    @Test
    fun `test round-trip mapping preserves data`() {
        val original = SerializedMessage(
            round = 5,
            from = "device_x",
            to = listOf("device_y", "device_z"),
            isBroadcast = true,
            payload = "round_trip_test",
            sessionId = "session_round_trip",
            timestamp = 789L
        )

        // Domain -> DTO -> Domain
        val afterRoundTrip = original.toDto().toDomain()

        assertEquals(original.round, afterRoundTrip.round)
        assertEquals(original.from, afterRoundTrip.from)
        assertEquals(original.to, afterRoundTrip.to)
        assertEquals(original.isBroadcast, afterRoundTrip.isBroadcast)
        assertEquals(original.payload, afterRoundTrip.payload)
        assertEquals(original.sessionId, afterRoundTrip.sessionId)
        assertEquals(original.timestamp, afterRoundTrip.timestamp)
    }

    // ========================================================================
    // Base64 Encoding Tests
    // ========================================================================

    @Test
    fun `test base64 payload format`() {
        // Valid base64 string
        val validBase64 = "SGVsbG8gV29ybGQ="  // "Hello World" in base64

        val message = SerializedMessage(
            round = 1,
            from = "device1",
            to = emptyList(),
            isBroadcast = true,
            payload = validBase64,
            sessionId = "test",
            timestamp = 0
        )

        // Payload should be preserved as-is
        assertEquals(validBase64, message.payload)
    }

    // ========================================================================
    // Edge Cases
    // ========================================================================

    @Test
    fun `test empty to list`() {
        val message = SerializedMessage(
            round = 1,
            from = "device1",
            to = emptyList(),
            isBroadcast = true,
            payload = "test",
            sessionId = "session",
            timestamp = 0
        )

        assertTrue(message.to.isEmpty())
    }

    @Test
    fun `test single recipient`() {
        val message = SerializedMessage(
            round = 1,
            from = "device1",
            to = listOf("device2"),
            isBroadcast = false,
            payload = "test",
            sessionId = "session",
            timestamp = 0
        )

        assertEquals(1, message.to.size)
        assertEquals("device2", message.to[0])
    }

    @Test
    fun `test multiple recipients`() {
        val message = SerializedMessage(
            round = 1,
            from = "device1",
            to = listOf("device2", "device3", "device4"),
            isBroadcast = false,
            payload = "test",
            sessionId = "session",
            timestamp = 0
        )

        assertEquals(3, message.to.size)
    }

    @Test
    fun `test zero round number`() {
        val message = SerializedMessage(
            round = 0,
            from = "device1",
            to = emptyList(),
            isBroadcast = true,
            payload = "test",
            sessionId = "session",
            timestamp = 0
        )

        assertEquals(0, message.round)
    }

    @Test
    fun `test large round number`() {
        val message = SerializedMessage(
            round = 999,
            from = "device1",
            to = emptyList(),
            isBroadcast = true,
            payload = "test",
            sessionId = "session",
            timestamp = 0
        )

        assertEquals(999, message.round)
    }

    // ========================================================================
    // JSON Format Matching Go Backend Tests
    // ========================================================================

    @Test
    fun `test JSON format matches Go backend`() {
        // JSON that Go backend would send
        val goBackendJson = """
            {
                "round": 1,
                "from": "device1",
                "to": ["device2", "device3"],
                "isBroadcast": true,
                "payload": "AgAAAAEBAQEBAAEAAQAA",
                "sessionId": "session_1735123456",
                "timestamp": 1735123456789
            }
        """.trimIndent()

        val dto = gson.fromJson(goBackendJson, SerializedMessageDto::class.java)

        assertNotNull(dto)
        assertEquals(1, dto.round)
        assertEquals("device1", dto.from)
        assertEquals(listOf("device2", "device3"), dto.to)
        assertTrue(dto.isBroadcast)
        assertEquals("AgAAAAEBAQEBAAEAAQAA", dto.payload)
        assertEquals("session_1735123456", dto.sessionId)
        assertEquals(1735123456789L, dto.timestamp)
    }

    @Test
    fun `test MessagesResponseV2 format`() {
        val json = """
            {
                "sessionId": "session_123",
                "partyId": "device1",
                "messages": [
                    {
                        "round": 1,
                        "from": "device1",
                        "to": ["device2"],
                        "isBroadcast": true,
                        "payload": "test",
                        "sessionId": "session_123",
                        "timestamp": 123
                    }
                ],
                "roundNum": 1,
                "status": "in_progress"
            }
        """.trimIndent()

        // This should parse correctly
        val response = gson.fromJson(
            json,
            com.threshwallet.app.data.remote.dto.tss.MessagesResponseV2::class.java
        )

        assertNotNull(response)
        assertEquals("session_123", response.sessionId)
        assertEquals("device1", response.partyId)
        assertEquals(1, response.messages.size)
        assertEquals(1, response.roundNum)
        assertEquals("in_progress", response.status)
    }
}
