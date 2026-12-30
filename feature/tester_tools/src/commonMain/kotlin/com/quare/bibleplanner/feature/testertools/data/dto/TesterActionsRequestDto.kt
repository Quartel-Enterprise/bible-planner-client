package com.quare.bibleplanner.feature.testertools.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class TesterActionsRequestDto(
    @SerialName("action") val action: String,
    @SerialName("quota") val quota: String?,
    @SerialName("utc_offset_minutes") val utcOffsetMinutes: Int,
)
