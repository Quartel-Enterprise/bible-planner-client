package com.quare.bibleplanner.core.covers.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/*
 * Why: what the device has whole, written last, so a download cut short is never read. The books are named by their
 * files' slug.
 */
@Serializable
internal data class SavedCoversDto(
    @SerialName("version") val version: String,
    @SerialName("checked_at") val checkedAt: Long,
    @SerialName("has_book_covers") val hasBookCovers: Boolean,
    @SerialName("has_series_covers") val hasSeriesCovers: Boolean,
    @SerialName("header_books") val headerBooks: List<String>,
)
