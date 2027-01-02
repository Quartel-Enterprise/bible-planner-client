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
        val line = """{"type":"open","id":1,"screen":"readingPlan","route":null}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(
            BridgeRequest.Open(
                id = 1,
                screen = "readingPlan",
                route = null,
            ),
            request,
        )
    }

    @Test
    fun `GIVEN an open line with a route WHEN decoding THEN gets the id of the route`() {
        // Given
        val line = """{"type":"open","id":4,"screen":"day","route":2}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(
            BridgeRequest.Open(
                id = 4,
                screen = "day",
                route = 2,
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

    @Test
    fun `GIVEN a returned line WHEN decoding THEN gets the return`() {
        // Given
        val line = """{"type":"returned"}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(BridgeRequest.Returned, request)
    }

    @Test
    fun `GIVEN a failure of the app WHEN decoding THEN gets its name its message and its frames`() {
        // Given
        val frames = """[{"type":"BiblePlanner.App.MainWindow","method":"StartAsync","line":12},""" +
            """{"type":"BiblePlanner.App.App","method":"OnLaunched","line":null}]"""
        val failure = """"name":"System.InvalidOperationException","message":"boom","frames":$frames"""
        val line = """{"type":"appFailure",$failure}"""

        // When
        val request = decode(line)

        // Then
        assertEquals(
            BridgeRequest.AppFailure(
                name = "System.InvalidOperationException",
                message = "boom",
                frames = listOf(
                    AppFailureFrame(
                        type = "BiblePlanner.App.MainWindow",
                        method = "StartAsync",
                        line = 12,
                    ),
                    AppFailureFrame(
                        type = "BiblePlanner.App.App",
                        method = "OnLaunched",
                        line = null,
                    ),
                ),
            ),
            request,
        )
    }

    private fun decode(line: String): BridgeRequest = Json.decodeFromString(BridgeRequest.serializer(), line)
}
