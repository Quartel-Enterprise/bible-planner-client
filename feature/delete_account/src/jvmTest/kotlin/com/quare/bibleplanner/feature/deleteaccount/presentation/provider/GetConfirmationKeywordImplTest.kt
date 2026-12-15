package com.quare.bibleplanner.feature.deleteaccount.presentation.provider

import kotlinx.coroutines.test.runTest
import java.util.Locale
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetConfirmationKeywordImplTest {
    private val originalLocale: Locale = Locale.getDefault()

    @AfterTest
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun `GIVEN an English app WHEN reading the confirmation keyword THEN returns DELETE`() = runTest {
        // Given
        Locale.setDefault(Locale.US)
        val getConfirmationKeyword = GetConfirmationKeywordImpl()

        // When
        val keyword = getConfirmationKeyword.invoke()

        // Then
        assertEquals("DELETE", keyword)
    }
}
