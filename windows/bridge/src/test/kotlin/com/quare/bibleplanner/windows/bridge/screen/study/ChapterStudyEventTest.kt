package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChapterStudyEventTest {
    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("chapter-study-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(ChapterStudyEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf<ChapterStudyEvent>(
                ChapterStudyEvent.Generate,
                ChapterStudyEvent.Retry,
                ChapterStudyEvent.OpenSection(index = 1),
                ChapterStudyEvent.OpenReference(index = 2),
                ChapterStudyEvent.ShareKeyVerse,
                ChapterStudyEvent.Back,
                ChapterStudyEvent.AskAi,
            ),
            events,
        )
    }
}
