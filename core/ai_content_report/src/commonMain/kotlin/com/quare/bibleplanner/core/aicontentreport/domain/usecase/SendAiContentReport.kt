package com.quare.bibleplanner.core.aicontentreport.domain.usecase

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult

fun interface SendAiContentReport {
    suspend operator fun invoke(report: AiContentReportModel): AiContentReportResult
}
