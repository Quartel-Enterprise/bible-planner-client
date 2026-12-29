package com.quare.bibleplanner.feature.reportaicontent.presentation.model

internal data class ReportEmailTexts(
    val subject: String,
    val placeLabel: String,
    val place: String,
    val reasonLabel: String,
    val reason: String?,
    val commentLabel: String,
    val contentLabel: String,
)
