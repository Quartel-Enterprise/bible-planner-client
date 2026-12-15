package com.quare.bibleplanner.core.utils.locale

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BundledStringReadTest {
    private val originalLocale: Locale = Locale.getDefault()

    private val bundledString = BundledString(
        english = ENGLISH_TEXT,
        portugueseBrazil = PORTUGUESE_BRAZIL_TEXT,
        spanish = SPANISH_TEXT,
    )

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a pt-BR default locale WHEN reading THEN returns the Brazilian Portuguese text`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))

        // When
        val text = bundledString.read()

        // Then
        assertEquals(PORTUGUESE_BRAZIL_TEXT, text)
    }

    @Test
    fun `GIVEN an es-AR default locale WHEN reading THEN returns the Spanish text`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("es-AR"))

        // When
        val text = bundledString.read()

        // Then
        assertEquals(SPANISH_TEXT, text)
    }

    @Test
    fun `GIVEN a pt-PT default locale WHEN reading THEN falls back to the English text`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-PT"))

        // When
        val text = bundledString.read()

        // Then
        assertEquals(ENGLISH_TEXT, text)
    }

    @Test
    fun `GIVEN a read in pt-BR then a switch to Spanish WHEN reading again THEN returns the Spanish text`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))
        val firstText = bundledString.read()
        Locale.setDefault(Locale.forLanguageTag("es"))

        // When
        val text = bundledString.read()

        // Then
        assertEquals(PORTUGUESE_BRAZIL_TEXT, firstText)
        assertEquals(SPANISH_TEXT, text)
    }

    companion object {
        private const val ENGLISH_TEXT = "Hello"
        private const val PORTUGUESE_BRAZIL_TEXT = "Olá"
        private const val SPANISH_TEXT = "Hola"
    }
}
