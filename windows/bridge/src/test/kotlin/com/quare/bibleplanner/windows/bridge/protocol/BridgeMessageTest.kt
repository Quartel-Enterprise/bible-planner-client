package com.quare.bibleplanner.windows.bridge.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BridgeMessageTest {
    @Test
    fun `GIVEN the ready message WHEN encoding THEN holds only its type`() {
        // Given
        val message = BridgeMessage.Ready

        // When
        val line = encode(message)

        // Then
        assertEquals("""{"type":"ready"}""", line)
    }

    @Test
    fun `GIVEN a state WHEN encoding THEN holds the id and the state with its nulls`() {
        // Given
        val message = BridgeMessage.State(
            id = 1,
            state = buildJsonObject {
                put("plan", "BOOKS")
                put("loaded", JsonNull)
            },
        )

        // When
        val line = encode(message)

        // Then
        assertEquals("""{"type":"state","id":1,"state":{"plan":"BOOKS","loaded":null}}""", line)
    }

    @Test
    fun `GIVEN an action WHEN encoding THEN holds the id and the action`() {
        // Given
        val message = BridgeMessage.Action(
            id = 1,
            action = buildJsonObject { put("type", "clearFocus") },
        )

        // When
        val line = encode(message)

        // Then
        assertEquals("""{"type":"action","id":1,"action":{"type":"clearFocus"}}""", line)
    }

    @Test
    fun `GIVEN a failure of a screen WHEN encoding THEN holds its id and message`() {
        // Given
        val message = BridgeMessage.Failure(
            id = 1,
            message = "boom",
        )

        // When
        val line = encode(message)

        // Then
        assertEquals("""{"type":"failure","id":1,"message":"boom"}""", line)
    }

    @Test
    fun `GIVEN a failure of no screen WHEN encoding THEN the id is written as null`() {
        // Given
        val message = BridgeMessage.Failure(
            id = null,
            message = "boom",
        )

        // When
        val line = encode(message)

        // Then
        assertEquals("""{"type":"failure","id":null,"message":"boom"}""", line)
    }

    private fun encode(message: BridgeMessage): String = Json.encodeToString(BridgeMessage.serializer(), message)
}
