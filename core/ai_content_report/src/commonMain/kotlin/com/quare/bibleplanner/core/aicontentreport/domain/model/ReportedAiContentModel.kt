package com.quare.bibleplanner.core.aicontentreport.domain.model

import com.quare.bibleplanner.core.model.aicontent.AiContentSource

data class ReportedAiContentModel(
    val source: AiContentSource,
    val content: String,
)
