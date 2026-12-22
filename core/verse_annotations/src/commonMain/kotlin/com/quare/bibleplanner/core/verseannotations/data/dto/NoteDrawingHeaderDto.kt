package com.quare.bibleplanner.core.verseannotations.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Why: these two fields stay in every version of the format, so a drawing from a newer app is still kept and matched.
@Serializable
internal data class NoteDrawingHeaderDto(
    @SerialName("version") val version: Int,
    @SerialName("updated_at") val updatedAtEpochMillis: Long,
)
