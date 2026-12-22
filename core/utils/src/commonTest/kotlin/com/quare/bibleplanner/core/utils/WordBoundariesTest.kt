package com.quare.bibleplanner.core.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class WordBoundariesTest {
    @Test
    fun `GIVEN words and numbers WHEN looking for word starts THEN finds only their first characters`() {
        // Given
        val text = "No ano, 40 dias"

        // When
        val starts = text.indices.filter(text::isWordStart)

        // Then
        assertEquals(listOf(0, 3, 8, 11), starts)
    }

    @Test
    fun `GIVEN an accented first letter WHEN looking for word starts THEN it is one and the letter after it is not`() {
        // Given
        val text = "é água"

        // When
        val starts = text.indices.filter(text::isWordStart)

        // Then
        assertEquals(listOf(0, 2), starts)
    }

    @Test
    fun `GIVEN a joined word WHEN looking for word starts THEN finds the letter after the joiner too`() {
        // Given
        val text = "d'água"

        // When
        val starts = text.indices.filter(text::isWordStart)

        // Then
        assertEquals(listOf(0, 2), starts)
    }

    @Test
    fun `GIVEN indexes out of the text WHEN checking for a word start THEN none is`() {
        // Given
        val text = "amor"
        val indexes = listOf(-1, 4, 5)

        // When
        val results = indexes.map(text::isWordStart)

        // Then
        assertEquals(listOf(false, false, false), results)
    }

    @Test
    fun `GIVEN an empty text WHEN checking its first index for a word start THEN it is not one`() {
        // Given
        val text = ""

        // When
        val isStart = text.isWordStart(0)

        // Then
        assertFalse(isStart)
    }

    @Test
    fun `GIVEN a word before a comma WHEN finding its end THEN stops right after the last letter`() {
        // Given
        val text = VERSE

        // When
        val end = text.findWordEnd(
            start = 3,
            limit = text.length,
        )

        // Then
        assertEquals(12, end)
    }

    @Test
    fun `GIVEN a start that is not on a word WHEN finding its end THEN returns the start`() {
        // Given
        val text = "«Haja luz»"

        // When
        val end = text.findWordEnd(
            start = 0,
            limit = text.length,
        )

        // Then
        assertEquals(0, end)
    }

    @Test
    fun `GIVEN the last word of the text WHEN finding its end THEN returns the length of the text`() {
        // Given
        val text = VERSE

        // When
        val end = text.findWordEnd(
            start = 20,
            limit = text.length,
        )

        // Then
        assertEquals(24, end)
    }

    @Test
    fun `GIVEN a limit inside the word WHEN finding its end THEN stops at the limit`() {
        // Given
        val text = VERSE

        // When
        val end = text.findWordEnd(
            start = 3,
            limit = 7,
        )

        // Then
        assertEquals(7, end)
    }

    @Test
    fun `GIVEN a joined word WHEN finding its end THEN goes past the joiner`() {
        // Given
        val text = "disse-lhe Deus"

        // When
        val end = text.findWordEnd(
            start = 0,
            limit = text.length,
        )

        // Then
        assertEquals(9, end)
    }

    @Test
    fun `GIVEN a closing quote after the word WHEN finding its end THEN leaves the quote out`() {
        // Given
        val text = "amor' eterno"

        // When
        val end = text.findWordEnd(
            start = 0,
            limit = text.length,
        )

        // Then
        assertEquals(4, end)
    }

    @Test
    fun `GIVEN a limit right after a joiner WHEN finding the end of the word THEN leaves the joiner out`() {
        // Given
        val text = "disse-lhe"

        // When
        val end = text.findWordEnd(
            start = 0,
            limit = 6,
        )

        // Then
        assertEquals(5, end)
    }

    @Test
    fun `GIVEN a verse WHEN finding its words THEN returns every word in order with an inclusive last index`() {
        // Given
        val text = VERSE

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(0..1, 3..11, 14..18, 20..23), words)
    }

    @Test
    fun `GIVEN words joined by apostrophes and hyphens WHEN finding the words THEN each one is a single word`() {
        // Given
        val text = "d'água d’água disse-lhe Beth-El"

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(0..5, 7..12, 14..22, 24..30), words)
    }

    @Test
    fun `GIVEN joiners around words WHEN finding the words THEN leaves the joiners out`() {
        // Given
        val text = "'amor' ’paz’ -luz-"

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(1..4, 8..10, 14..16), words)
    }

    @Test
    fun `GIVEN Portuguese and Spanish accents WHEN finding the words THEN they are part of the words`() {
        // Given
        val text = "coração às ñandú pingüino"

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(0..6, 8..9, 11..15, 17..24), words)
    }

    @Test
    fun `GIVEN an em dash and a comma without spaces WHEN finding the words THEN they separate the words`() {
        // Given
        val text = "luz—trevas,noite"

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(0..2, 4..9, 11..15), words)
    }

    @Test
    fun `GIVEN a number WHEN finding the words THEN it is a word`() {
        // Given
        val text = "os 144 mil"

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(0..1, 3..5, 7..9), words)
    }

    @Test
    fun `GIVEN an emoji before a word WHEN finding the words THEN the range counts UTF-16 code units`() {
        // Given
        val text = "\uD83D\uDE00 amor"

        // When
        val words = text.findWords()

        // Then
        assertEquals(listOf(3..6), words)
    }

    @Test
    fun `GIVEN an empty text WHEN finding the words THEN returns none`() {
        // Given
        val text = ""

        // When
        val words = text.findWords()

        // Then
        assertEquals(emptyList(), words)
    }

    @Test
    fun `GIVEN only punctuation and joiners WHEN finding the words THEN returns none`() {
        // Given
        val text = "— ' ’ - ,.!"

        // When
        val words = text.findWords()

        // Then
        assertEquals(emptyList(), words)
    }

    @Test
    fun `GIVEN an interval from mid-word to mid-word WHEN finding the whole words THEN takes both words`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 5,
            end = 16,
        )

        // Then
        assertEquals(3..18, range)
    }

    @Test
    fun `GIVEN an interval inside one word WHEN finding the whole words THEN takes that word whole`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 5,
            end = 7,
        )

        // Then
        assertEquals(3..11, range)
    }

    @Test
    fun `GIVEN an interval on the last letter of a word WHEN finding the whole words THEN takes that word`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 11,
            end = 12,
        )

        // Then
        assertEquals(3..11, range)
    }

    @Test
    fun `GIVEN an interval ending where a word starts WHEN finding the whole words THEN leaves that word out`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 0,
            end = 3,
        )

        // Then
        assertEquals(0..1, range)
    }

    @Test
    fun `GIVEN an interval ending one letter into a word WHEN finding the whole words THEN takes that word`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 0,
            end = 4,
        )

        // Then
        assertEquals(0..11, range)
    }

    @Test
    fun `GIVEN an interval starting right after a word WHEN finding the whole words THEN leaves that word out`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 12,
            end = 16,
        )

        // Then
        assertEquals(14..18, range)
    }

    @Test
    fun `GIVEN an interval with punctuation around a word WHEN finding the whole words THEN takes only the word`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 2,
            end = 14,
        )

        // Then
        assertEquals(3..11, range)
    }

    @Test
    fun `GIVEN the whole verse WHEN finding the whole words THEN goes from the first word to the last`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 0,
            end = text.length,
        )

        // Then
        assertEquals(0..23, range)
    }

    @Test
    fun `GIVEN an interval on the hyphen of a joined word WHEN finding the whole words THEN takes the joined word`() {
        // Given
        val text = "E disse-lhe Deus"

        // When
        val range = text.findWholeWords(
            start = 7,
            end = 8,
        )

        // Then
        assertEquals(2..10, range)
    }

    @Test
    fun `GIVEN an interval between two words WHEN finding the whole words THEN returns null`() {
        // Given
        val text = VERSE

        // When
        val range = text.findWholeWords(
            start = 12,
            end = 14,
        )

        // Then
        assertNull(range)
    }

    @Test
    fun `GIVEN an interval on a closing quote WHEN finding the whole words THEN returns null`() {
        // Given
        val text = "'amor' eterno"

        // When
        val range = text.findWholeWords(
            start = 5,
            end = 7,
        )

        // Then
        assertNull(range)
    }

    @Test
    fun `GIVEN an empty text WHEN finding the whole words THEN returns null`() {
        // Given
        val text = ""

        // When
        val range = text.findWholeWords(
            start = 0,
            end = 0,
        )

        // Then
        assertNull(range)
    }

    @Test
    fun `GIVEN texts with a letter or a digit WHEN checking for a word THEN they have one`() {
        // Given
        val texts = listOf("amor", "— é!", "(7)")

        // When
        val results = texts.map(String::hasWord)

        // Then
        assertTrue(results.all { it })
    }

    @Test
    fun `GIVEN texts without letters or digits WHEN checking for a word THEN they have none`() {
        // Given
        val texts = listOf("", "  ", "—,.", "'’-")

        // When
        val results = texts.map(String::hasWord)

        // Then
        assertTrue(results.none { it })
    }

    private companion object {
        const val VERSE = "No princípio, criou Deus"
    }
}
