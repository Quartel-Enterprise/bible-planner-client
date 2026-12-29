package com.quare.bibleplanner.core.aicontentreport.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class AiContentReportRequestDto(
    @SerialName("source") val source: String,
    @SerialName("reference") val reference: String,
    @SerialName("reason") val reason: String,
    @SerialName("comment") val comment: String?,
    @SerialName("content") val content: String,
    @SerialName("language") val language: String,
)
