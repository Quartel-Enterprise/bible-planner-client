package com.quare.bibleplanner.core.aicontentreport.domain.model

import com.quare.bibleplanner.core.model.aicontent.AiContentSource

data class AiContentReportModel(
    val source: AiContentSource,
    val reference: String,
    val content: String,
    val reason: AiContentReportReason,
    val comment: String?,
) {
    companion object {
        // Why: the backend refuses a longer place, and a day of many readings may have one.
        const val MAX_REFERENCE_LENGTH = 200
    }
}
