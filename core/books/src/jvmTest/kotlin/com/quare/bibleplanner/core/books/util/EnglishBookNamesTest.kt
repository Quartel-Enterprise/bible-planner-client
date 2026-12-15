package com.quare.bibleplanner.core.books.util

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.books.presentation.model.BookTestament
import com.quare.bibleplanner.core.books.presentation.model.readGroupTitle
import com.quare.bibleplanner.core.books.presentation.model.readTestamentTitle
import com.quare.bibleplanner.core.model.book.BookId
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EnglishBookNamesTest {
    private val originalLocale: Locale = Locale.getDefault()

    @BeforeTest
    fun setUp() {
        Locale.setDefault(Locale.ENGLISH)
    }

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a few books WHEN reading their names in English THEN each reads its own name`() {
        // Given
        val books = listOf(BookId.GEN, BookId.FIRST_CH, BookId.REV)

        // When
        val names = books.map(BookId::getBookName)

        // Then
        assertEquals(listOf("Genesis", "1 Chronicles", "Revelation"), names)
    }

    @Test
    fun `GIVEN the Pentateuch WHEN reading its title in English THEN reads Pentateuch`() {
        // Given
        val group = BookGroup.Pentateuch

        // When
        val title = group.readGroupTitle()

        // Then
        assertEquals("Pentateuch", title)
    }

    @Test
    fun `GIVEN the New Testament WHEN reading its title in English THEN reads its own title`() {
        // Given
        val testaments = BookTestament.entries

        // When
        val titles = testaments.map(BookTestament::readTestamentTitle)

        // Then
        assertEquals(listOf("Old Testament", "New Testament"), titles)
    }
}
