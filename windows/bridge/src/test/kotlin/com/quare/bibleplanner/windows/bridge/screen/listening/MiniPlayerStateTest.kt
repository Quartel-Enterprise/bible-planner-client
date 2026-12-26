package com.quare.bibleplanner.windows.bridge.screen.listening

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MiniPlayerStateTest {
    @Test
    fun `GIVEN a chapter playing WHEN encoding the mini player THEN writes the names the app reads`() {
        // Given
        val state = MiniPlayerState(session = listeningSession)

        // When
        val json = Json.encodeToString(MiniPlayerState.serializer(), state)

        // Then
        assertEquals(readContractLines("mini-player-state.json").single(), json)
    }
}
