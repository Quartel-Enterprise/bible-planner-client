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
    fun `GIVEN Portuguese from Brazil WHEN converting to a language THEN returns Brazilian Portuguese`() {
        // Given
        val language = "pt"

        // When
        val result = toLanguage(
            language = language,
            country = "BR",
        )

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, result)
    }

    @Test
    fun `GIVEN Portuguese from Portugal WHEN converting to a language THEN falls back to English`() {
        // Given
        val language = "pt"

        // When
        val result = toLanguage(
            language = language,
            country = "PT",
        )

        // Then
        assertEquals(Language.ENGLISH, result)
    }

    @Test
    fun `GIVEN Portuguese without a country WHEN converting to a language THEN falls back to English`() {
        // Given
        val language = "pt"

        // When
        val result = toLanguage(
            language = language,
            country = "",
        )

        // Then
        assertEquals(Language.ENGLISH, result)
    }

    @Test
    fun `GIVEN Spanish with any region WHEN converting to a language THEN returns Spanish`() {
        // Given
        val countries = listOf("", "ES", "MX", "AR", "US")

        // When
        val results = countries.map { country ->
            toLanguage(
                language = "es",
                country = country,
            )
        }

        // Then
        assertEquals(List(countries.size) { Language.SPANISH }, results)
    }

    @Test
    fun `GIVEN English French and an empty language WHEN converting to a language THEN returns English`() {
        // Given
        val languages = listOf("en", "fr", "")

        // When
        val results = languages.map { language ->
            toLanguage(
                language = language,
                country = "BR",
            )
        }

        // Then
        assertEquals(List(languages.size) { Language.ENGLISH }, results)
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
