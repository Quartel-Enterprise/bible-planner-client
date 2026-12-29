package com.quare.bibleplanner.core.aicontentreport.domain.model

sealed interface AiContentReportResult {
    data object Sent : AiContentReportResult

    data class Failed(
        val failure: AiContentReportFailure,
    ) : AiContentReportResult
}
