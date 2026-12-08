package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.model.book.BookId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class BookSlugMapperTest {
    private val mapper = BookSlugMapper()

    @Test
    fun `GIVEN Genesis WHEN mapping to a slug THEN is genesis`() {
        // Given
        val bookId = BookId.GEN

        // When
        val slug = mapper.toSlug(bookId)

        // Then
        assertEquals("genesis", slug)
    }

    @Test
    fun `GIVEN a numbered book WHEN mapping to a slug THEN puts the number first with a hyphen`() {
        // Given
        val bookId = BookId.FIRST_SA

        // When
        val slug = mapper.toSlug(bookId)

        // Then
        assertEquals("1-samuel", slug)
    }

    @Test
    fun `GIVEN the Song of Songs WHEN mapping to a slug THEN joins its words with hyphens`() {
        // Given
        val bookId = BookId.SNG

        // When
        val slug = mapper.toSlug(bookId)

        // Then
        assertEquals("song-of-songs", slug)
    }

    @Test
    fun `GIVEN Revelation WHEN mapping to a slug THEN is revelation`() {
        // Given
        val bookId = BookId.REV

        // When
        val slug = mapper.toSlug(bookId)

        // Then
        assertEquals("revelation", slug)
    }

    @Test
    fun `GIVEN every book WHEN mapping to slugs THEN each is a distinct lowercase English slug`() {
        // Given
        val bookIds = BookId.entries

        // When
        val slugs = bookIds.map(mapper::toSlug)

        // Then
        assertEquals(bookIds.size, slugs.toSet().size)
        assertTrue(slugs.all { slug -> slug.matches(Regex("[1-3]?-?[a-z]+(-[a-z]+)*")) })
    }

    @Test
    fun `GIVEN every book slug WHEN mapping back THEN returns the same book`() {
        // Given
        val slugs = BookId.entries.map(mapper::toSlug)

        // When
        val bookIds = slugs.map(mapper::fromSlug)

        // Then
        assertEquals(BookId.entries, bookIds)
    }

    @Test
    fun `GIVEN a slug with spaces and capitals WHEN mapping back THEN ignores them`() {
        // Given
        val slug = " Song-Of-Songs "

        // When
        val bookId = mapper.fromSlug(slug)

        // Then
        assertEquals(BookId.SNG, bookId)
    }

    @Test
    fun `GIVEN an unknown slug WHEN mapping back THEN returns null`() {
        // Given
        val slug = "narnia"

        // When
        val bookId = mapper.fromSlug(slug)

        // Then
        assertNull(bookId)
    }
}
