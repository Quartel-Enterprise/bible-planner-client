package com.quare.bibleplanner.core.aicontentreport.domain.model

import com.quare.bibleplanner.core.model.aicontent.AiContentSource

data class AiContentReportModel(
    val source: AiContentSource,
    val reference: String,
    val content: String,
    val reason: AiContentReportReason,
    val comment: String?,
)
