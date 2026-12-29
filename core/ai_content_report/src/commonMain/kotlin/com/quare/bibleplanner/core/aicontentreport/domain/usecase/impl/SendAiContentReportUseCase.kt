package com.quare.bibleplanner.core.aicontentreport.domain.usecase.impl

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.domain.repository.AiContentReportRepository
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.SendAiContentReport

internal class SendAiContentReportUseCase(
    private val repository: AiContentReportRepository,
) : SendAiContentReport {
    override suspend fun invoke(report: AiContentReportModel): AiContentReportResult = repository.send(
        report.copy(comment = report.comment?.trim()?.ifEmpty { null }),
    )
}
