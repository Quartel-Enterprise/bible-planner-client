package com.quare.bibleplanner.core.utils.locale

import kotlin.test.Test
import kotlin.test.assertEquals

internal class AppliedLanguageTest {
    private var fallbackLanguage = Language.ENGLISH
    private val appliedLanguage = AppliedLanguage(readFallback = { fallbackLanguage })

    @Test
    fun `GIVEN no language applied WHEN reading THEN returns the fallback language`() {
        // Given
        fallbackLanguage = Language.SPANISH

        // When
        val language = appliedLanguage.read()

        // Then
        assertEquals(Language.SPANISH, language)
    }

    @Test
    fun `GIVEN a language applied WHEN reading THEN returns it instead of the fallback`() {
        // Given
        appliedLanguage.apply(Language.PORTUGUESE_BRAZIL)

        // When
        val language = appliedLanguage.read()

        // Then
        assertEquals(Language.PORTUGUESE_BRAZIL, language)
    }

    @Test
    fun `GIVEN a language applied twice WHEN reading THEN returns the latest one`() {
        // Given
        appliedLanguage.apply(Language.PORTUGUESE_BRAZIL)
        appliedLanguage.apply(Language.SPANISH)

        // When
        val language = appliedLanguage.read()

        // Then
        assertEquals(Language.SPANISH, language)
    }
}
