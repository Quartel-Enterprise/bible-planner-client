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
        reference = report.reference.take(AiContentReportModel.MAX_REFERENCE_LENGTH),
        reason = report.reason.key,
        comment = report.comment,
        content = report.content,
        language = language.toLocaleTag(),
    )
}
