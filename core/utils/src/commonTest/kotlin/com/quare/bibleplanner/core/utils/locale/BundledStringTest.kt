package com.quare.bibleplanner.core.utils.locale

import kotlin.test.Test
import kotlin.test.assertEquals

internal class BundledStringTest {
    private val bundledString = BundledString(
        english = ENGLISH_TEXT,
        portugueseBrazil = PORTUGUESE_BRAZIL_TEXT,
        spanish = SPANISH_TEXT,
    )

    @Test
    fun `GIVEN English WHEN getting the text THEN returns the English text`() {
        // Given
        val language = Language.ENGLISH

        // When
        val text = bundledString.get(language)

        // Then
        assertEquals(ENGLISH_TEXT, text)
    }

    @Test
    fun `GIVEN Brazilian Portuguese WHEN getting the text THEN returns the Brazilian Portuguese text`() {
        // Given
        val language = Language.PORTUGUESE_BRAZIL

        // When
        val text = bundledString.get(language)

        // Then
        assertEquals(PORTUGUESE_BRAZIL_TEXT, text)
    }

    @Test
    fun `GIVEN Spanish WHEN getting the text THEN returns the Spanish text`() {
        // Given
        val language = Language.SPANISH

        // When
        val text = bundledString.get(language)

        // Then
        assertEquals(SPANISH_TEXT, text)
    }

    @Test
    fun `GIVEN a text with positional arguments WHEN reading it with them THEN fills each in its place`() {
        // Given
        val formatted = createSameTextInEveryLanguage(text = "%2\$d left of %1\$s")

        // When
        val text = formatted.read("Genesis", 3)

        // Then
        assertEquals("3 left of Genesis", text)
    }

    @Test
    fun `GIVEN fewer arguments than placeholders WHEN reading it THEN keeps the missing placeholder`() {
        // Given
        val formatted = createSameTextInEveryLanguage(text = "%1\$s ready, %2\$s next")

        // When
        val text = formatted.read("KJV")

        // Then
        assertEquals("KJV ready, %2\$s next", text)
    }

    private fun createSameTextInEveryLanguage(text: String): BundledString = BundledString(
        english = text,
        portugueseBrazil = text,
        spanish = text,
    )

    companion object {
        private const val ENGLISH_TEXT = "Hello"
        private const val PORTUGUESE_BRAZIL_TEXT = "Olá"
        private const val SPANISH_TEXT = "Hola"
    }
}
