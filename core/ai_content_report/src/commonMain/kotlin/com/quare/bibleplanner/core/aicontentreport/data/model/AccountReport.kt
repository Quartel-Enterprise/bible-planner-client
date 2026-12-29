package com.quare.bibleplanner.core.aicontentreport.data.model

import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel

internal data class AccountReport(
    val userId: String,
    val content: ReportedAiContentModel,
)
