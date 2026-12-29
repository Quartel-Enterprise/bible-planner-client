package com.quare.bibleplanner.core.aicontentreport.domain.usecase.impl

import com.quare.bibleplanner.core.aicontentreport.domain.model.ReportedAiContentModel
import com.quare.bibleplanner.core.aicontentreport.domain.repository.AiContentReportRepository
import com.quare.bibleplanner.core.aicontentreport.domain.usecase.ObserveReportedAiContent
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class ObserveReportedAiContentUseCase(
    private val repository: AiContentReportRepository,
) : ObserveReportedAiContent {
    override fun invoke(source: AiContentSource): Flow<Set<String>> = repository
        .observeReported()
        .map { reported ->
            reported
                .filter { content -> content.source == source }
                .map(ReportedAiContentModel::content)
                .toSet()
        }.distinctUntilChanged()
}
