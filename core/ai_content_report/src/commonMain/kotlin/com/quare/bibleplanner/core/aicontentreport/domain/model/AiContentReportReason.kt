package com.quare.bibleplanner.core.aicontentreport.domain.model

// Why: key is what the backend and the analytics call it.
enum class AiContentReportReason(
    val key: String,
) {
    OFFENSIVE("offensive"),
    WRONG("wrong"),
    OTHER("other"),
}
