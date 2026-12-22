package com.quare.bibleplanner.feature.legal.presentation.model

import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.model.legal.LegalPage
import kotlin.test.Test
import kotlin.test.assertEquals

internal class LegalDocumentUiStateTest {
    private val document = LegalDocument(
        title = "Privacy Policy",
        updated = LegalDate(
            year = 2026,
            month = 11,
            day = 5,
        ),
        blocks = emptyList(),
    )
    private lateinit var state: LegalDocumentUiState

    @Test
    fun `GIVEN no text and no failure WHEN reading what shows THEN it is only the skeleton`() {
        // Given
        prepareScenario(
            document = null,
            hasLoadFailed = false,
        )

        // When
        val shown = state.showsSkeleton to state.showsLoadFailed

        // Then
        assertEquals(
            expected = true to false,
            actual = shown,
        )
    }

    @Test
    fun `GIVEN no text and a failure WHEN reading what shows THEN it is only the error`() {
        // Given
        prepareScenario(
            document = null,
            hasLoadFailed = true,
        )

        // When
        val shown = state.showsSkeleton to state.showsLoadFailed

        // Then
        assertEquals(
            expected = false to true,
            actual = shown,
        )
    }

    @Test
    fun `GIVEN a text WHEN reading what shows THEN it is neither the skeleton nor the error`() {
        // Given
        prepareScenario(
            document = document,
            hasLoadFailed = false,
        )

        // When
        val shown = state.showsSkeleton to state.showsLoadFailed

        // Then
        assertEquals(
            expected = false to false,
            actual = shown,
        )
    }

    @Test
    fun `GIVEN a text and a failure WHEN reading what shows THEN it is neither the skeleton nor the error`() {
        // Given
        prepareScenario(
            document = document,
            hasLoadFailed = true,
        )

        // When
        val shown = state.showsSkeleton to state.showsLoadFailed

        // Then
        assertEquals(
            expected = false to false,
            actual = shown,
        )
    }

    private fun prepareScenario(
        document: LegalDocument?,
        hasLoadFailed: Boolean,
    ) {
        state = LegalDocumentUiState(
            page = LegalPage.PRIVACY_POLICY,
            document = document,
            hasLoadFailed = hasLoadFailed,
            focusedBlockIndex = null,
        )
    }
}
