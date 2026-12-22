package com.quare.bibleplanner.core.legal.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class SavedLegalTextDto(
    @SerialName("markdown")
    val markdown: String,
    // Why: the site's ETag for the text, null when it sent none.
    @SerialName("etag")
    val etag: String?,
    // Why: when the site last confirmed the text, in epoch milliseconds.
    @SerialName("checked_at")
    val checkedAt: Long,
)
