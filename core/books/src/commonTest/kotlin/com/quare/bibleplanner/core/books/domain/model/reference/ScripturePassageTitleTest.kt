package com.quare.bibleplanner.core.books.domain.model.reference

import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ScripturePassageTitleTest {
    private lateinit var passage: ScripturePassage

    @Test
    fun `GIVEN a whole chapter WHEN titling it THEN shows the book and the chapter`() {
        // Given
        prepareScenario()

        // When
        val title = passage.toTitle("1 João")

        // Then
        assertEquals("1 João 3", title)
    }

    @Test
    fun `GIVEN a single verse WHEN titling it THEN shows the verse after a colon`() {
        // Given
        prepareScenario(startVerse = 16)

        // When
        val title = passage.toTitle("1 João")

        // Then
        assertEquals("1 João 3:16", title)
    }

    @Test
    fun `GIVEN a verse range WHEN titling it THEN joins the verses with an en dash`() {
        // Given
        prepareScenario(
            startVerse = 4,
            endVerse = 7,
        )

        // When
        val title = passage.toTitle("1 João")

        // Then
        assertEquals("1 João 3:4–7", title)
    }

    @Test
    fun `GIVEN a verse range WHEN writing its reference THEN leaves the book out`() {
        // Given
        prepareScenario(
            startVerse = 4,
            endVerse = 7,
        )

        // When
        val reference = passage.toReference()

        // Then
        assertEquals("3:4–7", reference)
    }

    private fun prepareScenario(
        startVerse: Int? = null,
        endVerse: Int? = null,
    ) {
        passage = ScripturePassage(
            bookId = BookId.FIRST_JN,
            chapterNumber = 3,
            startVerse = startVerse,
            endVerse = endVerse,
            isChapterRead = false,
        )
    }
}
