package com.quare.bibleplanner.windows.bridge.screen.downloads

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class DownloadsStateTest {
    @Test
    fun `GIVEN downloads under way WHEN encoding them THEN writes the names the app reads`() {
        // Given
        val state = DownloadsState(progress = 0.5f)

        // When
        val json = Json.encodeToString(DownloadsState.serializer(), state)

        // Then
        assertEquals(readContractLines("downloads-state.json").single(), json)
    }
}
