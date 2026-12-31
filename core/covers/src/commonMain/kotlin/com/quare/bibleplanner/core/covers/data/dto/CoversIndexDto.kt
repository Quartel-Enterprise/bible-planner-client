package com.quare.bibleplanner.core.covers.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class CoversIndexDto(
    @SerialName("books") val books: List<BookCoverVersesDto>,
)
