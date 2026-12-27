package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ProEpisodeStateTest {
    @Test
    fun `GIVEN someone who is Pro WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ProEpisodeState(isPro = true)

        // When
        val json = Json.encodeToString(ProEpisodeState.serializer(), state)

        // Then
        assertEquals(readContractLines("pro-episode-state.json").single(), json)
    }
}
