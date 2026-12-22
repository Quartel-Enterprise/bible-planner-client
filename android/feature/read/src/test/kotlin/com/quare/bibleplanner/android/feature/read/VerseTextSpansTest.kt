package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.feature.read.presentation.model.VerseHighlightRangeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VersePhraseSpanUiModel
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VerseTextSpansTest {
    private val yellow = HighlightColor.Preset(PresetHighlightColor.YELLOW)
    private lateinit var verse: VerseUiModel

    @Test
    fun `GIVEN no selected phrase WHEN splitting it THEN no words are selected`() {
        // Given
        prepareScenario(
            selectedPhrase = null,
            highlightRanges = listOf(0 to 10),
        )

        // When
        val uncolored = verse.getUncoloredSelectedSpans()
        val colored = verse.getColoredSelectedSpans()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = uncolored,
        )
        assertEquals(
            expected = emptyList(),
            actual = colored,
        )
    }

    @Test
    fun `GIVEN a phrase over words with no colour WHEN splitting it THEN all of it takes the tint`() {
        // Given
        prepareScenario(selectedPhrase = 4 to 20)

        // When
        val uncolored = verse.getUncoloredSelectedSpans()
        val colored = verse.getColoredSelectedSpans()

        // Then
        assertEquals(
            expected = listOf(span(4, 20)),
            actual = uncolored,
        )
        assertEquals(
            expected = emptyList(),
            actual = colored,
        )
    }

    @Test
    fun `GIVEN a phrase over two highlighted ones WHEN splitting it THEN only the words between them take the tint`() {
        // Given
        prepareScenario(
            selectedPhrase = 4 to 30,
            highlightRanges = listOf(0 to 10, 15 to 20, 40 to 50),
        )

        // When
        val uncolored = verse.getUncoloredSelectedSpans()
        val colored = verse.getColoredSelectedSpans()

        // Then
        assertEquals(
            expected = listOf(span(10, 15), span(20, 30)),
            actual = uncolored,
        )
        assertEquals(
            expected = listOf(span(4, 10), span(15, 20)),
            actual = colored,
        )
    }

    @Test
    fun `GIVEN a highlighted phrase selected again WHEN splitting it THEN all of it keeps its colour`() {
        // Given
        prepareScenario(
            selectedPhrase = 4 to 20,
            highlightRanges = listOf(4 to 20),
        )

        // When
        val uncolored = verse.getUncoloredSelectedSpans()
        val colored = verse.getColoredSelectedSpans()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = uncolored,
        )
        assertEquals(
            expected = listOf(span(4, 20)),
            actual = colored,
        )
    }

    @Test
    fun `GIVEN a phrase in a verse highlighted whole WHEN splitting it THEN all of it keeps its colour`() {
        // Given
        prepareScenario(
            selectedPhrase = 4 to 20,
            highlightColor = yellow,
        )

        // When
        val uncolored = verse.getUncoloredSelectedSpans()
        val colored = verse.getColoredSelectedSpans()

        // Then
        assertEquals(
            expected = emptyList(),
            actual = uncolored,
        )
        assertEquals(
            expected = listOf(span(4, 20)),
            actual = colored,
        )
    }

    private fun span(
        start: Int,
        endExclusive: Int,
    ): VersePhraseSpanUiModel = VersePhraseSpanUiModel(
        start = start,
        endExclusive = endExclusive,
    )

    private fun prepareScenario(
        selectedPhrase: Pair<Int, Int>?,
        highlightRanges: List<Pair<Int, Int>> = emptyList(),
        highlightColor: HighlightColor? = null,
    ) {
        verse = VerseUiModel(
            number = 1,
            heading = null,
            text = "In the beginning God created the heavens and the earth.",
            isSelected = false,
            highlightColor = highlightColor,
            highlightRanges = highlightRanges.map { (start, endExclusive) ->
                VerseHighlightRangeUiModel(
                    start = start,
                    endExclusive = endExclusive,
                    color = yellow,
                )
            },
            selectedPhrase = selectedPhrase?.let { (start, endExclusive) ->
                span(
                    start = start,
                    endExclusive = endExclusive,
                )
            },
            isSaved = false,
            noteMark = null,
        )
    }
}
