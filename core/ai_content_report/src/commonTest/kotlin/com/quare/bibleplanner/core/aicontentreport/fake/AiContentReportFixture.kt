package com.quare.bibleplanner.core.aicontentreport.fake

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.model.aicontent.AiContentSource

internal fun createReport(
    source: AiContentSource = AiContentSource.CHAT,
    reference: String = "Genesis 1",
    content: String = "The answer",
    reason: AiContentReportReason = AiContentReportReason.WRONG,
    comment: String? = null,
): AiContentReportModel = AiContentReportModel(
    source = source,
    reference = reference,
    content = content,
    reason = reason,
    comment = comment,
)
