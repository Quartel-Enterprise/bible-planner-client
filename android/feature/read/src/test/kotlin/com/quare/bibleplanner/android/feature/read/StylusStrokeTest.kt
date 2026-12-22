package com.quare.bibleplanner.android.feature.read

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class StylusStrokeTest {
    private val text = "In the beginning, God"
    private lateinit var stroke: StylusStroke

    @Test
    fun `GIVEN a stroke from the middle of a word to the middle of another WHEN marking THEN takes both whole`() {
        // Given
        prepareScenario(
            start = 2 to 4,
            end = 2 to 9,
        )

        // When
        val words = getMarkedText(verseNumber = 2)

        // Then
        assertEquals(
            expected = "the beginning",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a stroke backwards WHEN marking THEN takes the same words`() {
        // Given
        prepareScenario(
            start = 2 to 9,
            end = 2 to 4,
        )

        // When
        val words = getMarkedText(verseNumber = 2)

        // Then
        assertEquals(
            expected = "the beginning",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a stroke over three verses WHEN marking THEN goes to the end of the first and takes the second whole`() {
        // Given
        prepareScenario(
            start = 2 to 8,
            end = 4 to 1,
        )

        // When
        val marked = (1..5).map(::getMarkedText)

        // Then
        assertEquals(
            expected = listOf(null, "beginning, God", text, "In", null),
            actual = marked,
        )
    }

    @Test
    fun `GIVEN a stroke that ends right after a word where it started WHEN marking THEN takes that word`() {
        // Given
        prepareScenario(
            start = 2 to 2,
            end = 2 to 2,
        )

        // When
        val words = getMarkedText(verseNumber = 2)

        // Then
        assertEquals(
            expected = "In",
            actual = words,
        )
    }

    @Test
    fun `GIVEN a stroke over no word WHEN marking THEN takes nothing`() {
        // Given
        prepareScenario(
            start = 2 to 16,
            end = 2 to 18,
        )

        // When
        val words = getMarkedText(verseNumber = 2)

        // Then
        assertNull(words)
    }

    private fun getMarkedText(verseNumber: Int): String? = stroke
        .getMarkedWords(
            verseNumber = verseNumber,
            text = text,
        )?.let(text::substring)

    private fun prepareScenario(
        start: Pair<Int, Int>,
        end: Pair<Int, Int>,
    ) {
        stroke = StylusStroke(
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
