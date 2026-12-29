package com.quare.bibleplanner.feature.reportaicontent.presentation.factory

import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportEmailTexts

internal fun interface LoadReportEmailTexts {
    suspend operator fun invoke(state: ReportAiContentUiState): ReportEmailTexts
}
