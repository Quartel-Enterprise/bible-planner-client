package com.quare.bibleplanner.core.covers.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class BookCoverVersesDto(
    @SerialName("book") val book: String,
    @SerialName("scene") val scene: List<CoverVersesDto>,
    @SerialName("finale") val finale: List<CoverVersesDto>,
)
