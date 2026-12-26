package com.quare.bibleplanner.windows.bridge.screen.legal

import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LegalEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its link`() {
        // Given
        val lines = readContractLines("legal-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(LegalEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                LegalEvent.OpenLink(
                    link = LegalLinkState(
                        url = "https://example.com",
                        page = null,
                        anchor = null,
                    ),
                ),
                LegalEvent.OpenLink(
                    link = LegalLinkState(
                        url = null,
                        page = LegalPage.TERMS_OF_SERVICE,
                        anchor = "keep",
                    ),
                ),
                LegalEvent.OpenLink(
                    link = LegalLinkState(
                        url = null,
                        page = null,
                        anchor = "keep",
                    ),
                ),
                LegalEvent.Retry,
                LegalEvent.Back,
            ),
            events,
        )
    }
}
