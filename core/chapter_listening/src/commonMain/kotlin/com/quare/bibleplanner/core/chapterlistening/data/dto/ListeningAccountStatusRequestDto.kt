package com.quare.bibleplanner.core.chapterlistening.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ListeningAccountStatusRequestDto(
    @SerialName("utc_offset_minutes") val utcOffsetMinutes: Int,
)
