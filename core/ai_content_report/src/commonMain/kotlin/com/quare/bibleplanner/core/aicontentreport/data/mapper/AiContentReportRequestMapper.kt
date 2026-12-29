package com.quare.bibleplanner.core.aicontentreport.data.mapper

import com.quare.bibleplanner.core.aicontentreport.data.dto.AiContentReportRequestDto
import com.quare.bibleplanner.core.aicontentreport.domain.model.AiContentReportModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

internal class AiContentReportRequestMapper {
    fun map(
        report: AiContentReportModel,
        language: Language,
    ): AiContentReportRequestDto = AiContentReportRequestDto(
        source = report.source.key,
        // Why: the backend refuses a longer place, and a day of many readings may have one.
        reference = report.reference.take(MAX_REFERENCE_LENGTH),
        reason = report.reason.key,
        comment = report.comment,
        content = report.content,
        language = language.toLocaleTag(),
    )

    private companion object {
        const val MAX_REFERENCE_LENGTH = 200
    }
}
