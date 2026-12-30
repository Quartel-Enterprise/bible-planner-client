package com.quare.bibleplanner.core.inappupdate.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ItunesLookupResultDto(
    @SerialName("version") val version: String?,
)
