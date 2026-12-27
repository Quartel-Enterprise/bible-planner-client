package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: language is a tag, such as "pt-BR", since an episode can be here in more than one.
@Serializable
internal data class DownloadedEpisodeState(
    val bookId: String,
    val bookName: String,
    val episodeNumber: Int,
    val language: String,
    val bytes: Long,
)
