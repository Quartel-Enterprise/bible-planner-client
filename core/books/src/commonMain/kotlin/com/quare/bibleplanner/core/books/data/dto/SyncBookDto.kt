package com.quare.bibleplanner.core.books.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SyncBookDto(
    @SerialName("chapters")
    val chapters: List<SyncChapterDto>,
)
