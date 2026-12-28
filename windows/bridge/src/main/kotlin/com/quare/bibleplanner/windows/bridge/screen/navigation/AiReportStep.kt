package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames

internal enum class AiReportStep(
    val eventName: String,
) {
    Clicked(AnalyticsEventNames.AI_CONTENT_REPORT_CLICKED),
    EmailOpened(AnalyticsEventNames.AI_CONTENT_REPORT_EMAIL_OPENED),
    EmailCopied(AnalyticsEventNames.AI_CONTENT_REPORT_EMAIL_COPIED),
    Dismissed(AnalyticsEventNames.AI_CONTENT_REPORT_DISMISSED),
}
