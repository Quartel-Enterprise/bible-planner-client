package com.quare.bibleplanner.windows.bridge.screen.navigation

// Why: the names are here and not in AnalyticsEventNames, since no other app sends them.
internal enum class AiReportStep(
    val eventName: String,
) {
    Clicked("ai_content_report_clicked"),
    EmailOpened("ai_content_report_email_opened"),
    EmailCopied("ai_content_report_email_copied"),
    Dismissed("ai_content_report_dismissed"),
}
