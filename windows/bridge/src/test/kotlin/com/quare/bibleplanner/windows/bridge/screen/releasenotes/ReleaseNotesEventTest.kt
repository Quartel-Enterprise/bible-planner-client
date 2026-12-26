package com.quare.bibleplanner.windows.bridge.screen.releasenotes

import com.quare.bibleplanner.feature.releasenotes.presentation.model.ReleaseNotesTab
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ReleaseNotesEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("release-notes-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ReleaseNotesEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                ReleaseNotesEvent.SelectTab(tab = ReleaseNotesTab.UPCOMING),
                ReleaseNotesEvent.OpenRelease(version = "2.18.0"),
                ReleaseNotesEvent.OpenAll,
                ReleaseNotesEvent.Back,
            ),
            events,
        )
    }
}
