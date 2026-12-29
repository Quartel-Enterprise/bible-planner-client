package com.quare.bibleplanner.core.aicontentreport.domain.usecase

import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import kotlinx.coroutines.flow.Flow

// Why: the texts of a place the account reported since the app opened, for their button to say so.
fun interface ObserveReportedAiContent {
    operator fun invoke(source: AiContentSource): Flow<Set<String>>
}
