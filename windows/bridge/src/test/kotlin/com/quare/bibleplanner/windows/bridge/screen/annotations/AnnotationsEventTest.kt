package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnnotationsEventTest {
    private val key = "NVI-GEN-1-3"

    @Test
    fun `GIVEN the JSON of every event WHEN decoding THEN gets each event with its values`() {
        // Given
        val lines = readContractLines("annotations-events.jsonl")

        // When
        val events = lines.map { line -> Json.decodeFromString(AnnotationsEvent.serializer(), line) }

        // Then
        assertEquals(
            listOf(
                AnnotationsEvent.Back,
                AnnotationsEvent.Search(query = "light"),
                AnnotationsEvent.SelectType(filter = AnnotationTypeFilter.NOTES),
                AnnotationsEvent.SelectColor(colorKey = "teal"),
                AnnotationsEvent.OpenBooks,
                AnnotationsEvent.SelectBook(bookId = null),
                AnnotationsEvent.SelectBook(bookId = "GEN"),
                AnnotationsEvent.OpenPeriods,
                AnnotationsEvent.SelectPeriod(period = AnnotationPeriod.LAST_7_DAYS),
                AnnotationsEvent.DismissMenu,
                AnnotationsEvent.ApplyRange(
                    start = LocalDate.parse("2026-12-01"),
                    end = null,
                ),
                AnnotationsEvent.ApplyRange(
                    start = LocalDate.parse("2026-12-01"),
                    end = LocalDate.parse("2026-12-05"),
                ),
                AnnotationsEvent.DismissRange,
                AnnotationsEvent.ClearFilters,
                AnnotationsEvent.Open(key),
                AnnotationsEvent.OpenItemMenu(key),
                AnnotationsEvent.DismissItemMenu,
                AnnotationsEvent.OpenInChapter(key),
                AnnotationsEvent.OpenNote(key),
                AnnotationsEvent.Share(key),
                AnnotationsEvent.Remove(key),
                AnnotationsEvent.ConfirmRemoval,
                AnnotationsEvent.CancelRemoval,
                AnnotationsEvent.UseVersion(id = "NAA"),
            ),
            events,
        )
    }
}
