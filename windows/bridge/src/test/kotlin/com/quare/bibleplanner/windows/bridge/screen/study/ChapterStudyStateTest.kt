package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ChapterStudyStateTest {
    @Test
    fun `GIVEN the study of a chapter WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = ChapterStudyState(
            bookId = "GEN",
            chapterNumber = 3,
            offer = StudyOfferState(
                kind = StudyOfferKind.Generate,
                isPro = true,
                remainingFree = null,
                freeLimit = null,
            ),
            isStarting = true,
            phase = 2,
            failure = StudyFailureState(cause = null),
            study = ChapterStudyContentState(
                summary = "A summary",
                context = "A context",
                outline = listOf(
                    OutlineSectionState(
                        startVerse = 1,
                        endVerse = 7,
                        title = "The fall",
                    ),
                ),
                peopleAndPlaces = listOf("Adam", "Eden"),
                keyVerse = KeyVerseState(
                    startVerse = 15,
                    endVerse = 15,
                    note = "The promise",
                    text = "A verse",
                ),
                references = listOf(
                    StudyReferenceState(
                        bookId = "EXO",
                        chapterNumber = 2,
                        startVerse = 1,
                        endVerse = 3,
                    ),
                ),
                questions = listOf("A question"),
            ),
        )

        // When
        val json = Json.encodeToString(ChapterStudyState.serializer(), state)

        // Then
        assertEquals(readContractLines("chapter-study-state.json").single(), json)
    }
}
