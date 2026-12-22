package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.AnnotatedPassage
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePhraseHighlights
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.chapter
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.green
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.range
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseHighlight
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.verseRef
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.yellow
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnnotatedPassageFactoryRangesTest {
    private val factory = AnnotatedPassageFactory()

    @Test
    fun `GIVEN a verse with ranges WHEN creating the passages THEN gives it a passage as recent as its newest range`() {
        // Given
        val ranges = listOf(
            range(
                quote = "Deus",
                updatedAt = 10L,
            ),
            range(
                quote = "os céus",
                color = green,
                updatedAt = 30L,
            ),
        )

        // When
        val passages = create(phrases = listOf(phrases(ranges = ranges)))

        // Then
        assertEquals(
            expected = listOf(
                AnnotatedPassage(
                    chapter = chapter,
                    verseNumbers = listOf(1),
                    highlightColor = null,
                    highlightRanges = ranges,
                    isSaved = false,
                    note = null,
                    updatedAtEpochMillis = 30L,
                ),
            ),
            actual = passages,
        )
    }

    @Test
    fun `GIVEN the same phrase highlighted in consecutive verses WHEN creating the passages THEN keeps them apart`() {
        // Given
        val phrases = listOf(1, 2).map { verseNumber ->
            phrases(
                verseNumber = verseNumber,
                ranges = listOf(
                    range(
                        quote = "Deus",
                        verseNumber = verseNumber,
                    ),
                ),
            )
        }

        // When
        val passages = create(phrases = phrases)

        // Then
        assertEquals(
            expected = listOf(listOf(1), listOf(2)),
            actual = passages.map { it.verseNumbers },
        )
    }

    @Test
    fun `GIVEN a run of one color with ranges in its middle WHEN creating passages THEN that verse stands alone`() {
        // Given
        val highlights = listOf(1, 2, 3).map { verseNumber ->
            verseHighlight(
                color = yellow,
                verseNumber = verseNumber,
            )
        }
        val middleRange = range(
            quote = "Deus",
            color = green,
            verseNumber = 2,
        )

        // When
        val passages = create(
            highlights = highlights,
            phrases = listOf(
                phrases(
                    verseNumber = 2,
                    ranges = listOf(middleRange),
                ),
            ),
        )

        // Then
        assertEquals(
            expected = listOf(
                listOf(1) to emptyList(),
                listOf(2) to listOf(middleRange),
                listOf(3) to emptyList(),
            ),
            actual = passages.map { it.verseNumbers to it.highlightRanges },
        )
    }

    @Test
    fun `GIVEN a note over a single verse with ranges WHEN creating the passages THEN the note claims them`() {
        // Given
        val range = range("Deus")

        // When
        val passages = create(
            phrases = listOf(phrases(ranges = listOf(range))),
            notes = listOf(note(1)),
        )

        // Then
        assertEquals(
            expected = listOf("note" to listOf(range)),
            actual = passages.map { it.note?.id to it.highlightRanges },
        )
    }

    @Test
    fun `GIVEN a note over two verses with ranges in one WHEN creating the passages THEN keeps the ranges apart`() {
        // Given
        val range = range("Deus")

        // When
        val passages = create(
            phrases = listOf(phrases(ranges = listOf(range))),
            notes = listOf(note(1, 2)),
        )

        // Then
        assertEquals(
            expected = setOf(
                Triple(
                    first = listOf(1, 2),
                    second = "note",
                    third = emptyList(),
                ),
                Triple(
                    first = listOf(1),
                    second = null,
                    third = listOf(range),
                ),
            ),
            actual = passages
                .map { passage ->
                    Triple(
                        first = passage.verseNumbers,
                        second = passage.note?.id,
                        third = passage.highlightRanges,
                    )
                }.toSet(),
        )
    }

    @Test
    fun `GIVEN a displaced range WHEN creating the passages THEN shows its color as the color of the verse`() {
        // Given
        val phrases = phrases(displacedColor = green)

        // When
        val passages = create(phrases = listOf(phrases))

        // Then
        assertEquals(
            expected = listOf(green to emptyList<VerseHighlightRange>()),
            actual = passages.map { it.highlightColor to it.highlightRanges },
        )
    }

    @Test
    fun `GIVEN a displaced range on a verse with its own color WHEN creating the passages THEN the own color wins`() {
        // Given
        val phrases = phrases(displacedColor = green)

        // When
        val passages = create(
            highlights = listOf(verseHighlight(yellow)),
            phrases = listOf(phrases),
        )

        // Then
        assertEquals(
            expected = listOf(yellow),
            actual = passages.map { it.highlightColor },
        )
    }

    @Test
    fun `GIVEN a verse with neither ranges nor a displaced color WHEN creating the passages THEN gives it none`() {
        // Given
        val phrases = phrases()

        // When
        val passages = create(phrases = listOf(phrases))

        // Then
        assertEquals(
            expected = emptyList(),
            actual = passages,
        )
    }

    private fun create(
        highlights: List<VerseHighlight> = emptyList(),
        phrases: List<VersePhraseHighlights>,
        notes: List<VerseNote> = emptyList(),
    ): List<AnnotatedPassage> = factory.create(
        highlights = highlights,
        phrases = phrases,
        savedVerses = emptyList(),
        notes = notes,
    )

    private fun phrases(
        verseNumber: Int = 1,
        ranges: List<VerseHighlightRange> = emptyList(),
        displacedColor: HighlightColor? = null,
    ): VersePhraseHighlights = VersePhraseHighlights(
        ref = verseRef(verseNumber),
        ranges = ranges,
        displacedHighlight = displacedColor?.let { verseHighlight(it) },
    )

    private fun note(vararg verseNumbers: Int): VerseNote = VerseNote(
        id = "note",
        chapter = chapter,
        verseNumbers = verseNumbers.toList(),
        text = "Reflexão",
        drawingUpdatedAtEpochMillis = null,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L,
    )
}
