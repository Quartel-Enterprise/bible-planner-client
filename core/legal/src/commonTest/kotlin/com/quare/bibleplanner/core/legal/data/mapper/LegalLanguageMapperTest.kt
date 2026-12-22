package com.quare.bibleplanner.core.legal.data.mapper

import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LegalLanguageMapperTest {
    private val mapper = LegalLanguageMapper()

    @Test
    fun `GIVEN every language of the app WHEN mapping THEN gives the code of the file the site has for it`() {
        // Given
        val languages = listOf(
            Language.ENGLISH,
            Language.PORTUGUESE_BRAZIL,
            Language.SPANISH,
        )

        // When
        val codes = languages.map(mapper::map)

        // Then
        assertEquals(listOf("en", "pt", "es"), codes)
    }
}
