package com.quare.bibleplanner.feature.reportaicontent.presentation.factory.impl

import bibleplanner.feature.report_ai_content.generated.strings.BundledStrings
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportReason
import com.quare.bibleplanner.core.model.aicontent.AiContentSource
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.LoadReportEmailTexts
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportAiContentUiState
import com.quare.bibleplanner.feature.reportaicontent.presentation.model.ReportEmailTexts

internal class LoadReportEmailTextsImpl : LoadReportEmailTexts {
    override suspend fun invoke(state: ReportAiContentUiState): ReportEmailTexts = ReportEmailTexts(
        subject = BundledStrings.report_ai_content_email_subject.read(),
        placeLabel = BundledStrings.report_ai_content_email_place.read(),
        place = listOfNotNull(state.source.loadName(), state.reference).joinToString(PLACE_SEPARATOR),
        reasonLabel = BundledStrings.report_ai_content_email_reason.read(),
        reason = state.selectedReason?.loadName(),
        commentLabel = BundledStrings.report_ai_content_email_comment.read(),
        contentLabel = BundledStrings.report_ai_content_email_text.read(),
    )

    private suspend fun AiContentSource.loadName(): String = when (this) {
        AiContentSource.CHAT -> BundledStrings.report_ai_content_source_chat
        AiContentSource.DAY_STUDY -> BundledStrings.report_ai_content_source_day_study
        AiContentSource.CHAPTER_STUDY -> BundledStrings.report_ai_content_source_chapter_study
    }.read()

    private suspend fun AiContentReportReason.loadName(): String = when (this) {
        AiContentReportReason.OFFENSIVE -> BundledStrings.report_ai_content_reason_offensive
        AiContentReportReason.WRONG -> BundledStrings.report_ai_content_reason_wrong
        AiContentReportReason.OTHER -> BundledStrings.report_ai_content_reason_other
    }.read()

    private companion object {
        const val PLACE_SEPARATOR = ", "
    }
}
