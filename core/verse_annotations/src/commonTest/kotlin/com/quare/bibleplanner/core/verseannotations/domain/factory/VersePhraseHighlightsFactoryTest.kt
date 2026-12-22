package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.TEXT
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseHighlight
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersePhraseHighlightsFactoryTest {
    private val factory = VersePhraseHighlightsFactory(HighlightRangePainter())

    @Test
    fun `GIVEN ranges that match the text WHEN creating the phrases THEN places them in reading order`() {
        // Given
        val first = range("Deus")
        val second = range(
            quote = "os céus",
            color = green,
        )

        // When
        val phrases = create(
            text = TEXT,
            ranges = listOf(second, first),
        )

        // Then
        assertEquals(
            expected = phrases(ranges = listOf(first, second)),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN a text that changed under a range WHEN creating the phrases THEN shows its color on the whole verse`() {
        // Given
        val changedText = "No começo, Deus criou os céus e a terra."

        // When
        val phrases = create(
            text = changedText,
            ranges = listOf(range("Deus")),
        )

        // Then
        assertEquals(
            expected = VersePhraseHighlights(
                ref = verseRef(1),
                ranges = emptyList(),
                displacedHighlight = verseHighlight(yellow),
            ),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN a text that got shorter than a range WHEN creating the phrases THEN shows its color on the verse`() {
        // Given
        val shorterText = "No princípio"

        // When
        val phrases = create(
            text = shorterText,
            ranges = listOf(range("terra")),
        )

        // Then
        assertEquals(
            expected = VersePhraseHighlights(
                ref = verseRef(1),
                ranges = emptyList(),
                displacedHighlight = verseHighlight(yellow),
            ),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN several displaced ranges WHEN creating the phrases THEN the newest gives the color of the verse`() {
        // Given
        val newest = range(
            quote = "Deus",
            color = green,
            updatedAt = 30L,
        )
        val ranges = listOf(
            range(
                quote = "criou",
                updatedAt = 10L,
            ),
            newest,
            range(
                quote = "terra",
                updatedAt = 20L,
            ),
        )

        // When
        val phrases = create(
            text = "Texto novo",
            ranges = ranges,
        )

        // Then
        assertEquals(
            expected = verseHighlight(
                color = green,
                updatedAt = 30L,
            ),
            actual = phrases.displacedHighlight,
        )
    }

    @Test
    fun `GIVEN displaced ranges of the same age WHEN creating the phrases in any order THEN gives the same color`() {
        // Given
        val ranges = listOf(
            range("Deus"),
            range(
                quote = "criou",
                color = green,
            ),
        )

        // When
        val highlights = listOf(ranges, ranges.reversed()).map { ordered ->
            create(
                text = "Texto novo",
                ranges = ordered,
            ).displacedHighlight
        }

        // Then
        assertEquals(
            expected = highlights.first(),
            actual = highlights.last(),
        )
    }

    @Test
    fun `GIVEN a placed and a displaced range WHEN creating the phrases THEN keeps both kinds`() {
        // Given
        val placed = range("princípio")

        // When
        val phrases = create(
            text = "No princípio criou Deus os céus e a terra.",
            ranges = listOf(
                placed,
                range(
                    quote = "Deus",
                    color = green,
                ),
            ),
        )

        // Then
        assertEquals(
            expected = VersePhraseHighlights(
                ref = verseRef(1),
                ranges = listOf(placed),
                displacedHighlight = verseHighlight(green),
            ),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN a range whose quote does not fill its offsets WHEN creating the phrases THEN does not place it`() {
        // Given
        val deus = range("Deus")

        // When
        val phrases = create(
            text = TEXT,
            ranges = listOf(deus.copy(endOffset = deus.endOffset + 3)),
        )

        // Then
        assertEquals(
            expected = emptyList(),
            actual = phrases.ranges,
        )
        assertEquals(
            expected = verseHighlight(yellow),
            actual = phrases.displacedHighlight,
        )
    }

    @Test
    fun `GIVEN a version that is not downloaded WHEN creating the phrases THEN takes the ranges as written`() {
        // Given
        val ranges = listOf(range("Deus"), range("os céus"))

        // When
        val phrases = create(
            text = null,
            ranges = ranges,
        )

        // Then
        assertEquals(
            expected = phrases(ranges = ranges),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN overlapping ranges in a version not downloaded WHEN creating the phrases THEN the newest wins`() {
        // Given
        val older = range(
            quote = "Deus criou",
            color = green,
            updatedAt = 1L,
        )
        val newer = range(
            quote = "criou os",
            updatedAt = 2L,
        )

        // When
        val phrases = create(
            text = null,
            ranges = listOf(newer, older),
        )

        // Then
        assertEquals(
            expected = phrases(
                ranges = listOf(
                    range(
                        quote = "Deus",
                        color = green,
                        updatedAt = 1L,
                    ),
                    newer,
                ),
            ),
            actual = phrases,
        )
    }

    @Test
    fun `GIVEN no ranges in a version not downloaded WHEN creating the phrases THEN gives none`() {
        // Given
        val ranges = emptyList<VerseHighlightRange>()

        // When
        val phrases = create(
            text = null,
            ranges = ranges,
        )

        // Then
        assertEquals(
            expected = phrases(ranges = emptyList()),
            actual = phrases,
        )
    }

    private fun create(
        text: String?,
        ranges: List<VerseHighlightRange>,
    ): VersePhraseHighlights = factory.create(
        ref = verseRef(1),
        text = text,
        ranges = ranges,
    )

    private fun phrases(ranges: List<VerseHighlightRange>): VersePhraseHighlights = VersePhraseHighlights(
        ref = verseRef(1),
        ranges = ranges,
        displacedHighlight = null,
    )
}
