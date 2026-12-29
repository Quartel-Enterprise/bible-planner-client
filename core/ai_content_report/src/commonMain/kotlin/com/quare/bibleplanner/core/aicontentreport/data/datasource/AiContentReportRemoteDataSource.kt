package com.quare.bibleplanner.core.aicontentreport.data.datasource

import com.quare.bibleplanner.core.aicontentreport.data.dto.AiContentReportRequestDto

internal fun interface AiContentReportRemoteDataSource {
    suspend fun send(request: AiContentReportRequestDto)
}
