package com.quare.bibleplanner.core.utils.locale

import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AppLanguageJvmTest {
    private val originalLocale: Locale = Locale.getDefault()

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN a pt-BR default locale WHEN reading the app language THEN returns Brazilian Portuguese`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-BR"))

        // When
        val language = readAppLanguage()

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN an es-MX default locale WHEN reading the app language THEN returns Spanish`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("es-MX"))

        // When
        val language = readAppLanguage()

        // Then
        assertEquals(Language.SPANISH, language)
    }

    @Test
    fun `GIVEN a pt-PT default locale WHEN reading the app language THEN falls back to English`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("pt-PT"))

        // When
        val language = readAppLanguage()

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN an en-US default locale WHEN reading the app language THEN returns English`() {
        // Given
        Locale.setDefault(Locale.forLanguageTag("en-US"))

        // When
        val language = readAppLanguage()

        // Then
        assertEquals(Language.ENGLISH, language)
    }
}
