package com.quare.bibleplanner.windows.bridge.screen.episodes

import kotlinx.serialization.Serializable

// Why: of every series, so space can be freed from any of their pages.
@Serializable
internal data class EpisodeDownloadsState(
    val episodes: List<DownloadedEpisodeState>,
    val totalBytes: Long,
)
