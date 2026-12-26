package com.quare.bibleplanner.windows.bridge.screen.account

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RenameDeviceEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("rename-device-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(RenameDeviceEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<RenameDeviceEvent>(
                RenameDeviceEvent.Save(name = "My PC"),
                RenameDeviceEvent.Cancel,
            ),
            events,
        )
    }
}
