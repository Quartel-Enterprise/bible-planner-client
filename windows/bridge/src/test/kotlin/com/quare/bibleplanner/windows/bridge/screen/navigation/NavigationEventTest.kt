package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class NavigationEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("navigation-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(NavigationEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                NavigationEvent.Close(route = 2),
                NavigationEvent.ShowTab(MainTab.Books),
                NavigationEvent.ClickTab(MainTab.Profile),
                NavigationEvent.ReportAiContent(
                    source = AiContentSource.DayStudy,
                    step = AiReportStep.EmailOpened,
                ),
            ),
            events,
        )
    }
}
