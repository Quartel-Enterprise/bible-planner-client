package com.quare.bibleplanner.core.aicontentreport.domain.repository

import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportResult
import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel
import kotlinx.coroutines.flow.Flow

internal interface AiContentReportRepository {
    suspend fun send(report: AiContentReportModel): AiContentReportResult

    fun observeReported(): Flow<Set<ReportedAiContentModel>>
}
