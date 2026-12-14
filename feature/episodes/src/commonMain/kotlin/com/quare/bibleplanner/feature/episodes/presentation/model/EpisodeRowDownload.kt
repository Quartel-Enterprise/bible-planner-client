package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: Hidden where the platform keeps no downloads (the web); a locked episode still offers it, and asks for Pro.
sealed interface EpisodeRowDownload {
    data object Hidden : EpisodeRowDownload

    data object NotDownloaded : EpisodeRowDownload

    data class Downloading(
        val percent: Int,
    ) : EpisodeRowDownload

    data object Downloaded : EpisodeRowDownload
}
