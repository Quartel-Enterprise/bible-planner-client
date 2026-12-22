package com.quare.bibleplanner.core.verseannotations.domain.factory

import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.chapter
import com.quare.bibleplanner.core.verseannotations.fake.PhraseFixture.fragment
import kotlin.test.Test
import kotlin.test.assertEquals

internal class PhraseFragmentFactoryTest {
    private val factory = PhraseFragmentFactory()
    private val textByVerse = mapOf(
        2 to SECOND_VERSE,
        3 to THIRD_VERSE,
        4 to FOURTH_VERSE,
    )

    @Test
    fun `GIVEN points in the middle of words WHEN creating the fragments THEN takes the whole words`() {
        // Given
        val selection = selection(
            start = position("bebeu") + 2,
            end = position("fonte") + 2,
        )

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(secondVerseFragment("bebeu d'água da fonte")),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN points dragged backwards WHEN creating the fragments THEN gives the same phrase`() {
        // Given
        val forwards = selection(
            start = position("bebeu") + 2,
            end = position("fonte") + 2,
        )
        val backwards = forwards.copy(
            start = forwards.end,
            end = forwards.start,
        )

        // When
        val fragments = create(backwards)

        // Then
        assertEquals(
            expected = create(forwards),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN the same point twice WHEN creating the fragments THEN takes the word under it`() {
        // Given
        val selection = selection(
            start = position("fonte") + 2,
            end = position("fonte") + 2,
        )

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(secondVerseFragment("fonte")),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN a point on each letter of a joined word WHEN creating the fragments THEN takes it as one word`() {
        // Given
        val joinedWords = listOf("d'água", "disse-lhe")

        // When
        val fragmentsByWord = joinedWords.associateWith { word ->
            word.indices
                .flatMap { index ->
                    create(
                        selection(
                            start = position(word) + index,
                            end = position(word) + index,
                        ),
                    )
                }.distinct()
        }

        // Then
        assertEquals(
            expected = joinedWords.associateWith { word -> listOf(secondVerseFragment(word)) },
            actual = fragmentsByWord,
        )
    }

    @Test
    fun `GIVEN a point on the first letter of a word WHEN creating the fragments THEN leaves the word before out`() {
        // Given
        val selection = selection(
            start = position("bebeu"),
            end = position("bebeu"),
        )

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(secondVerseFragment("bebeu")),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN an end right where a word starts WHEN creating the fragments THEN leaves that word out`() {
        // Given
        val selection = selection(
            start = position("bebeu"),
            end = position("d'água"),
        )

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(secondVerseFragment("bebeu")),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN points around the punctuation WHEN creating the fragments THEN leaves the punctuation out`() {
        // Given
        val selection = selection(
            start = 0,
            end = position("; e") + 1,
        )

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(secondVerseFragment("Ele bebeu d'água da fonte")),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN a press right after the last letter of a word WHEN creating the fragments THEN takes that word`() {
        // Given
        val afterWord = position("bebeu") - 1

        // When
        val fragments = create(
            selection(
                start = afterWord,
                end = afterWord,
            ),
        )

        // Then
        assertEquals(
            expected = listOf(secondVerseFragment("Ele")),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN a press on a dash between spaces WHEN creating the fragments THEN gives none`() {
        // Given
        val text = "Vem — disse"

        // When
        val fragments = factory.create(
            selection = selection(
                start = text.indexOf("—"),
                end = text.indexOf("—"),
            ),
            textByVerse = mapOf(2 to text),
        )

        // Then
        assertEquals(
            expected = emptyList(),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN a selection across verses WHEN creating the fragments THEN gives the tail the middle and the head`() {
        // Given
        val selection = selectionAcrossVerses(endOffset = FOURTH_VERSE.indexOf("lugar") + 1)

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(
                secondVerseFragment("disse-lhe: Vem"),
                fragment(
                    quote = "E foram juntos",
                    verseNumber = 3,
                    text = THIRD_VERSE,
                ),
                fragment(
                    quote = "Ao lugar",
                    verseNumber = 4,
                    text = FOURTH_VERSE,
                ),
            ),
            actual = fragments,
        )
    }

    @Test
    fun `GIVEN points across verses dragged backwards WHEN creating the fragments THEN gives the same phrase`() {
        // Given
        // The first point has the smaller offset, but in the later verse.
        val forwards = selectionAcrossVerses(endOffset = 1)

        // When
        val fragments = create(
            forwards.copy(
                start = forwards.end,
                end = forwards.start,
            ),
        )

        // Then
        assertEquals(
            expected = create(forwards),
            actual = fragments,
        )
        assertEquals(
            expected = listOf(2, 3, 4),
            actual = fragments.map { it.ref.verseNumber },
        )
    }

    @Test
    fun `GIVEN a verse missing in the version WHEN creating the fragments THEN skips it`() {
        // Given
        val selection = selectionAcrossVerses(endOffset = 1)

        // When
        val fragments = factory.create(
            selection = selection,
            textByVerse = textByVerse - 3,
        )

        // Then
        assertEquals(
            expected = listOf(2, 4),
            actual = fragments.map { it.ref.verseNumber },
        )
    }

    @Test
    fun `GIVEN an end at the start of the last verse WHEN creating the fragments THEN leaves that verse out`() {
        // Given
        val selection = selectionAcrossVerses(endOffset = 0)

        // When
        val fragments = create(selection)

        // Then
        assertEquals(
            expected = listOf(2, 3),
            actual = fragments.map { it.ref.verseNumber },
        )
    }

    @Test
    fun `GIVEN a text stored with leading spaces WHEN creating the fragments THEN counts them in the offsets`() {
        // Given
        val text = "  Jesus chorou."

        // When
        val fragments = factory.create(
            selection = selection(
                start = 3,
                end = 4,
            ),
            textByVerse = mapOf(2 to text),
        )

        // Then
        assertEquals(
            expected = listOf(2 to 7),
            actual = fragments.map { it.startOffset to it.endOffset },
        )
    }

    private fun create(selection: PhraseSelection): List<PhraseFragment> = factory.create(
        selection = selection,
        textByVerse = textByVerse,
    )

    private fun position(quote: String): Int = SECOND_VERSE.indexOf(quote)

    private fun secondVerseFragment(quote: String): PhraseFragment = fragment(
        quote = quote,
        verseNumber = 2,
        text = SECOND_VERSE,
    )

    private fun selection(
        start: Int,
        end: Int,
    ): PhraseSelection = PhraseSelection(
        chapter = chapter,
        start = VersePosition(
            verseNumber = 2,
            offset = start,
        ),
        end = VersePosition(
            verseNumber = 2,
            offset = end,
        ),
    )

    private fun selectionAcrossVerses(endOffset: Int): PhraseSelection = PhraseSelection(
        chapter = chapter,
        start = VersePosition(
            verseNumber = 2,
            offset = position("disse-lhe") + 3,
        ),
        end = VersePosition(
            verseNumber = 4,
            offset = endOffset,
        ),
    )

    private companion object {
        const val SECOND_VERSE = "“Ele bebeu d'água da fonte”; e disse-lhe: Vem."
        const val THIRD_VERSE = "E foram juntos."
        const val FOURTH_VERSE = "Ao lugar chamado Betel."
    }
}
