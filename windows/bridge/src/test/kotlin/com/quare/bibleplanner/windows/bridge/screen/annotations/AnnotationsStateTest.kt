package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import com.quare.bibleplanner.windows.bridge.contract.readContractLines
import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnnotationsStateTest {
    @Test
    fun `GIVEN a list of annotations WHEN encoding it THEN writes the names the app reads`() {
        // Given
        val state = AnnotationsState(
            searchQuery = "light",
            isRangePickerOpen = true,
            pendingRemoval = PendingRemovalState(
                bookId = "GEN",
                chapterNumber = 1,
                verseNumbers = "3",
            ),
            content = content(),
        )

        // When
        val json = Json.encodeToString(AnnotationsState.serializer(), state)

        // Then
        assertEquals(readContractLines("annotations-state.json").single(), json)
    }

    private fun content(): AnnotationsContentState = AnnotationsContentState(
        totalCount = 4,
        shownCount = 1,
        types = listOf(
            TypeFilterState(
                type = AnnotationTypeFilter.ALL,
                isSelected = true,
            ),
        ),
        colors = listOf(
            ColorFilterState(
                color = presetColor("teal"),
                count = 2,
                isSelected = false,
            ),
        ),
        books = listOf(
            BookFilterState(
                bookId = null,
                count = 4,
                isSelected = true,
            ),
            BookFilterState(
                bookId = "GEN",
                count = 3,
                isSelected = false,
            ),
        ),
        periods = listOf(
            PeriodFilterState(
                period = AnnotationPeriod.LAST_7_DAYS,
                count = 1,
                isSelected = true,
            ),
        ),
        rangeStart = LocalDate.parse("2026-12-01"),
        rangeEnd = LocalDate.parse("2026-12-05"),
        today = LocalDate.parse("2026-12-26"),
        hasActiveFilters = true,
        groups = listOf(
            AnnotationGroupState(
                kind = AnnotationGroupKind.Month,
                month = 9,
                year = 2025,
                items = listOf(item()),
            ),
        ),
        otherVersions = listOf(
            OtherVersionState(
                id = "NAA",
                abbreviation = "NAA",
                count = 2,
            ),
        ),
    )

    private fun item(): AnnotationItemState = AnnotationItemState(
        key = "NVI-GEN-1-3",
        bookId = "GEN",
        chapterNumber = 1,
        verseNumbers = "3-4, 6",
        versionAbbreviation = "NVI",
        text = "A verse",
        color = HighlightColorState(
            key = "c:200:60",
            hue = 200,
            saturation = 80,
            lightness = 60,
        ),
        isSaved = true,
        note = "A note",
        isHandwritten = true,
        phrases = listOf(
            AnnotationPhraseState(
                quote = "A phrase",
                color = presetColor("yellow"),
            ),
        ),
    )

    private fun presetColor(key: String): HighlightColorState = HighlightColorState(
        key = key,
        hue = null,
        saturation = null,
        lightness = null,
    )
}
