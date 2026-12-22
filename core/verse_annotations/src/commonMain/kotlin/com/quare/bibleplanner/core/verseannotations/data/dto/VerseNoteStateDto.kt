package com.quare.bibleplanner.core.verseannotations.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class VerseNoteStateDto(
    @SerialName("id") val id: String,
    @SerialName("updated_at") val updatedAt: String,
)
