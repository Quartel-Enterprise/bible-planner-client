package com.quare.bibleplanner.feature.reportaicontent.presentation.model

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportFailure
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.model.aicontent.AiContentSource

data class ReportAiContentUiState(
    val source: AiContentSource,
    // Why: null for a chat about no reading.
    val reference: String?,
    val content: String,
    val selectedReason: AiContentReportReason?,
    val comment: String,
    val isSending: Boolean,
    val failure: AiContentReportFailure?,
) {
    val reasons: List<AiContentReportReason> = AiContentReportReason.entries

    val canSend: Boolean = selectedReason != null && !isSending && failure !is AiContentReportFailure.LimitReached

    // Why: the field stops typing at it, so the comment sent is never shorter than the one on screen.
    companion object {
        const val MAX_COMMENT_LENGTH = 1_000
    }
}
