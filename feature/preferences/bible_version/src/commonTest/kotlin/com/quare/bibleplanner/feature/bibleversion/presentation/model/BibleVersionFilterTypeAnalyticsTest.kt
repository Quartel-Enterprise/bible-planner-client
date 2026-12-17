package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BibleVersionFilterTypeAnalyticsTest {
    @Test
    fun `GIVEN the downloaded filter WHEN mapping to analytics THEN returns downloaded`() {
        // Given
        val filterType = BibleVersionFilterType.Downloaded

        // When
        val value = filterType.toAnalyticsValue()

        // Then
        assertEquals("downloaded", value)
    }

    @Test
    fun `GIVEN a language filter WHEN mapping to analytics THEN returns language`() {
        // Given
        val filterType = BibleVersionFilterType.ByLanguage(Language.SPANISH)

        // When
        val value = filterType.toAnalyticsValue()

        // Then
        assertEquals("language", value)
    }
}
