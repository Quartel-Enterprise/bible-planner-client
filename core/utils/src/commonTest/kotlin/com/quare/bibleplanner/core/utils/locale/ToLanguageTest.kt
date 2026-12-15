package com.quare.bibleplanner.core.utils.locale

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ToLanguageTest {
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
}
