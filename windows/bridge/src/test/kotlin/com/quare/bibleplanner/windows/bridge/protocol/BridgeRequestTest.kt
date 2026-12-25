package com.quare.bibleplanner.windows.bridge.protocol

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BridgeRequestTest {
    @Test
    fun `GIVEN an open line WHEN decoding THEN gets the id and the screen`() {
        // Given
        val line = """{"type":"open","id":1,"screen":"readingPlan"}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(
            BridgeRequest.Open(
                id = 1,
                screen = "readingPlan",
            ),
            request,
        )
    }

    @Test
    fun `GIVEN a send line WHEN decoding THEN gets the id and the event as it came`() {
        // Given
        val line = """{"type":"send","id":1,"event":{"type":"toggleDayRead","weekNumber":1,"dayNumber":2}}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(
            BridgeRequest.Send(
                id = 1,
                event = buildJsonObject {
                    put("type", "toggleDayRead")
                    put("weekNumber", 1)
                    put("dayNumber", 2)
                },
            ),
            request,
        )
    }

    @Test
    fun `GIVEN a close line WHEN decoding THEN gets the id`() {
        // Given
        val line = """{"type":"close","id":1}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(BridgeRequest.Close(id = 1), request)
    }

    @Test
    fun `GIVEN the two foreground lines WHEN decoding THEN gets whether the app is in the foreground`() {
        // Given
        val lines = listOf(
            """{"type":"foreground","isForeground":true}""",
            """{"type":"foreground","isForeground":false}""",
        )

        // When
        val requests = lines.map(::decode)

        // Then
        assertEquals(
            listOf<BridgeRequest>(
                BridgeRequest.Foreground(isForeground = true),
                BridgeRequest.Foreground(isForeground = false),
            ),
            requests,
        )
    }

    private fun decode(line: String): BridgeRequest = Json.decodeFromString(BridgeRequest.serializer(), line)
}
