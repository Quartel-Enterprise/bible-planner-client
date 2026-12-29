package com.quare.bibleplanner.feature.reportaicontent.presentation.factory.impl

import bibleplanner.feature.report_ai_content.generated.strings.BundledStrings
import com.quare.bibleplanner.feature.reportaicontent.presentation.factory.LoadReportReference

internal class LoadReportReferenceImpl : LoadReportReference {
    override suspend fun invoke(reference: String?): String =
        reference?.ifBlank { null } ?: BundledStrings.report_ai_content_no_reading.read()
}
