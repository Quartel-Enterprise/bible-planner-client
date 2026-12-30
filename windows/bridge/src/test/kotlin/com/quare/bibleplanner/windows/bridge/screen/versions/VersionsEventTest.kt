package com.quare.bibleplanner.windows.bridge.screen.versions

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersionsEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("bible-versions-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(VersionsEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                VersionsEvent.Select("NVI"),
                VersionsEvent.Download("NVI"),
                VersionsEvent.Pause("NVI"),
                VersionsEvent.Resume("NVI"),
                VersionsEvent.Update("NVI"),
                VersionsEvent.Delete("NVI"),
                VersionsEvent.Search("nv"),
                VersionsEvent.SelectSuggestion("NAA"),
                VersionsEvent.OpenFilters,
                VersionsEvent.DismissFilters,
                VersionsEvent.ToggleFilter(language = null),
                VersionsEvent.ToggleFilter(language = "pt-BR"),
                VersionsEvent.ClearFilters,
                VersionsEvent.SetSync(isOn = true),
                VersionsEvent.Retry,
                VersionsEvent.Back,
            ),
            events,
        )
    }
}
