package com.quare.bibleplanner.core.books.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersesShareContentModelTest {
    @Test
    fun `GIVEN a passage WHEN reading its share text THEN heads it with its reference and the version short name`() {
        // Given
        val content = VersesShareContentModel(
            text = "[1] No princípio, Deus criou os céus e a terra.\n[2] A terra era sem forma e vazia.",
            reference = "Gênesis 1:1-2",
            versionAbbreviation = "A21",
        )

        // When
        val shareText = content.shareText

        // Then
        assertEquals(
            expected = "Gênesis 1:1-2 A21\n" +
                "[1] No princípio, Deus criou os céus e a terra.\n" +
                "[2] A terra era sem forma e vazia.",
            actual = shareText,
        )
    }

    @Test
    fun `GIVEN a phrase of the passage WHEN taking it THEN shares it alone with the same reference`() {
        // Given
        val content = VersesShareContentModel(
            text = "No princípio, Deus criou os céus e a terra.",
            reference = "Gênesis 1:1",
            versionAbbreviation = "A21",
        )

        // When
        val phraseContent = content.withPhrase("Deus criou")

        // Then
        assertEquals(
            expected = "Gênesis 1:1 A21\nDeus criou",
            actual = phraseContent.shareText,
        )
    }

    @Test
    fun `GIVEN whole verses WHEN taking no phrase THEN keeps their text`() {
        // Given
        val content = VersesShareContentModel(
            text = "No princípio, Deus criou os céus e a terra.",
            reference = "Gênesis 1:1",
            versionAbbreviation = "A21",
        )

        // When
        val wholeContent = content.withPhrase(null)

        // Then
        assertEquals(
            expected = content,
            actual = wholeContent,
        )
    }
}
