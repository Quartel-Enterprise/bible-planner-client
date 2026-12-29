package com.quare.bibleplanner.core.aicontentreport.fake

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel
import com.quare.bibleplanner.core.aicontentreport.domain.repository.AiContentReportRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeAiContentReportRepository(
    private val result: AiContentReportResult = AiContentReportResult.Sent,
) : AiContentReportRepository {
    val reported = MutableStateFlow<Set<ReportedAiContentModel>>(emptySet())
    val sentReports = mutableListOf<AiContentReportModel>()

    override suspend fun send(report: AiContentReportModel): AiContentReportResult {
        sentReports += report
        return result
    }

    override fun observeReported(): Flow<Set<ReportedAiContentModel>> = reported
}
