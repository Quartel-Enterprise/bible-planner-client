package com.quare.bibleplanner.feature.chat.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ChatQuoteDto(
    @SerialName("start") val start: Int?,
    @SerialName("end") val end: Int?,
    @SerialName("reference") val reference: String?,
)
