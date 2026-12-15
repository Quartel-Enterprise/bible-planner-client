package com.quare.bibleplanner.core.utils.locale

import kotlin.test.Test
import kotlin.test.assertEquals

internal class BrowserLanguageTest {
    @Test
    fun `GIVEN Portuguese from Portugal WHEN resolving THEN returns Brazilian Portuguese`() {
        // Given
        val tags = listOf("pt-PT")

        // When
        val language = resolveBrowserLanguage(tags)

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN an upper case Spanish tag WHEN resolving THEN returns Spanish`() {
        // Given
        val tags = listOf("ES-mx")

        // When
        val language = resolveBrowserLanguage(tags)

        // Then
        assertEquals(Language.SPANISH, language)
    }

    @Test
    fun `GIVEN a language the app lacks before one it has WHEN resolving THEN returns the one it has`() {
        // Given
        val tags = listOf("fr-FR", "es")

        // When
        val language = resolveBrowserLanguage(tags)

        // Then
        assertEquals(Language.SPANISH, language)
    }

    @Test
    fun `GIVEN only languages the app lacks WHEN resolving THEN falls back to English`() {
        // Given
        val tags = listOf("fr-FR", "de")

        // When
        val language = resolveBrowserLanguage(tags)

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN Portuguese from Portugal WHEN resolving the device language THEN falls back to English`() {
        // Given
        val tag = "pt-PT"

        // When
        val language = resolveDeviceLanguage(tag)

        // Then
        assertEquals(Language.ENGLISH, language)
    }

    @Test
    fun `GIVEN a lower case Brazilian Portuguese tag WHEN resolving the device language THEN returns it`() {
        // Given
        val tag = "pt-br"

        // When
        val language = resolveDeviceLanguage(tag)

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN a Spanish tag with no country WHEN resolving the device language THEN returns Spanish`() {
        // Given
        val tag = "es"

        // When
        val language = resolveDeviceLanguage(tag)

        // Then
        assertEquals(Language.SPANISH, language)
    }
}
