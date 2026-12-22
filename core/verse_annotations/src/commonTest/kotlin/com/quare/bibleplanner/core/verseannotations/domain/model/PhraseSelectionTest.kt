package com.quare.bibleplanner.core.verseannotations.domain.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class PhraseSelectionTest {
    private val text = "In the beginning, God"
    private lateinit var selection: PhraseSelection

    @Test
    fun `GIVEN a selection between the middles of two words WHEN finding its words THEN takes both whole`() {
        // Given
        prepareScenario(
            start = 2 to 4,
            end = 2 to 9,
        )

        // When
        val words = getWords(verseNumber = 2)

        // Then
        assertEquals(
            expected = "the beginning",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a selection backwards WHEN finding its words THEN takes the same words`() {
        // Given
        prepareScenario(
            start = 2 to 9,
            end = 2 to 4,
        )

        // When
        val words = getWords(verseNumber = 2)

        // Then
        assertEquals(
            expected = "the beginning",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a selection over three verses WHEN finding its words THEN takes the second whole`() {
        // Given
        prepareScenario(
            start = 2 to 8,
            end = 4 to 1,
        )

        // When
        val marked = (1..5).map(::getWords)

        // Then
        assertEquals(
            expected = listOf(null, "beginning, God", text, "In", null),
            actual = marked,
        )
    }

    @Test
    fun `GIVEN a single point right after a word WHEN finding its words THEN takes that word`() {
        // Given
        prepareScenario(
            start = 2 to 2,
            end = 2 to 2,
        )

        // When
        val words = getWords(verseNumber = 2)

        // Then
        assertEquals(
            expected = "In",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a selection forwards from the end of a word WHEN finding its words THEN keeps that word`() {
        // Given
        prepareScenario(
            start = 2 to 16,
            end = 2 to 20,
        )

        // When
        val words = getWords(verseNumber = 2)

        // Then
        assertEquals(
            expected = "beginning, God",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a selection backwards from the start of a word WHEN finding its words THEN keeps that word`() {
        // Given
        prepareScenario(
            start = 2 to 7,
            end = 2 to 4,
        )

        // When
        val words = getWords(verseNumber = 2)

        // Then
        assertEquals(
            expected = "the beginning",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a selection over no word WHEN finding its words THEN takes nothing`() {
        // Given
        prepareScenario(
            start = 2 to 17,
            end = 2 to 18,
        )

        // When
        val words = getWords(verseNumber = 2)

        // Then
        assertNull(words)
    }

    private fun getWords(verseNumber: Int): String? = selection
        .findWordsInVerse(
            verseNumber = verseNumber,
            text = text,
        )?.let(text::substring)

    private fun prepareScenario(
        start: Pair<Int, Int>,
        end: Pair<Int, Int>,
    ) {
        selection = PhraseSelection(
            chapter = ChapterRef(
                bibleVersionId = "WEB",
                bookId = BookId.GEN,
                chapterNumber = 1,
            ),
            start = VersePosition(
                verseNumber = start.first,
                offset = start.second,
            ),
            end = VersePosition(
                verseNumber = end.first,
                offset = end.second,
            ),
        )
    }
}
