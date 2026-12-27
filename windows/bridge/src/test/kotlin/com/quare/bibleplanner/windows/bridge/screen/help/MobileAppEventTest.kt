package com.quare.bibleplanner.windows.bridge.screen.help

import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MobileAppEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its store`() {
        // Given
        val lines = readContractLines("mobile-app-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(MobileAppEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                MobileAppEvent.OpenStore(store = RatingStore.PLAY_STORE),
                MobileAppEvent.OpenStore(store = RatingStore.APP_STORE),
                MobileAppEvent.Cancel,
            ),
            events,
        )
    }
}
