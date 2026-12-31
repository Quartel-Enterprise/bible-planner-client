package com.quare.bibleplanner.core.inappupdate.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ItunesLookupResponseDto(
    @SerialName("resultCount") val resultCount: Int?,
    @SerialName("results") val results: List<ItunesLookupResultDto>?,
)
