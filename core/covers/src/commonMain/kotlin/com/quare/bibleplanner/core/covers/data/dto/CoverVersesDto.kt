package com.quare.bibleplanner.core.covers.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CoverVersesDto(
    @SerialName("chapter") val chapter: Int,
    @SerialName("startVerse") val startVerse: Int,
    @SerialName("endVerse") val endVerse: Int,
)
