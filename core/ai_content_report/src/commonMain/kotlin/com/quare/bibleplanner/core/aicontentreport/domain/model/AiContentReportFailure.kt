package com.quare.bibleplanner.core.aicontentreport.domain.model

sealed interface AiContentReportFailure {
    data object NoConnection : AiContentReportFailure

    data class LimitReached(
        val dailyLimit: Int,
    ) : AiContentReportFailure

    data object SessionEnded : AiContentReportFailure

    data object Unavailable : AiContentReportFailure
}
