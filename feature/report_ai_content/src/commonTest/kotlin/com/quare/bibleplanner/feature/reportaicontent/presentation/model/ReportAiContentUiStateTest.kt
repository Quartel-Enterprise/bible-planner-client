package com.quare.bibleplanner.feature.reportaicontent.presentation.model

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ReportAiContentUiStateTest {
    private lateinit var state: ReportAiContentUiState

    @Test
    fun `GIVEN no reason WHEN asking if it can be sent THEN it cannot`() {
        // Given
        prepareScenario(selectedReason = null)

        // When
        val canSend = state.canSend

        // Then
        assertFalse(canSend)
    }

    @Test
    fun `GIVEN a reason and no comment WHEN asking if it can be sent THEN it can`() {
        // Given
        prepareScenario()

        // When
        val canSend = state.canSend

        // Then
        assertTrue(canSend)
    }

    @Test
    fun `GIVEN a report being sent WHEN asking if it can be sent THEN it cannot`() {
        // Given
        prepareScenario(isSending = true)

        // When
        val canSend = state.canSend

        // Then
        assertFalse(canSend)
    }

    @Test
    fun `GIVEN the daily limit reached WHEN asking if it can be sent THEN it cannot`() {
        // Given
        prepareScenario(failure = AiContentReportFailure.LimitReached(dailyLimit = 20))

        // When
        val canSend = state.canSend

        // Then
        assertFalse(canSend)
    }

    @Test
    fun `GIVEN no connection WHEN asking if it can be sent THEN it can be tried again`() {
        // Given
        prepareScenario(failure = AiContentReportFailure.NoConnection)

        // When
        val canSend = state.canSend

        // Then
        assertTrue(canSend)
    }

    @Test
    fun `GIVEN an unavailable server WHEN asking if it can be sent THEN it can be tried again`() {
        // Given
        prepareScenario(failure = AiContentReportFailure.Unavailable)

        // When
        val canSend = state.canSend

        // Then
        assertTrue(canSend)
    }

    private fun prepareScenario(
        selectedReason: AiContentReportReason? = AiContentReportReason.WRONG,
        isSending: Boolean = false,
        failure: AiContentReportFailure? = null,
    ) {
        state = ReportAiContentUiState(
            source = AiContentSource.CHAT,
            reference = null,
            content = "The AI text",
            selectedReason = selectedReason,
            comment = "",
            isSending = isSending,
            failure = failure,
        )
    }
}
