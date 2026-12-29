package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: the source and screen values every episodes event shares, one per surface that sends them.
internal object EpisodeAnalyticsSources {
    const val EPISODES_TAB = "episodes_tab"
    const val EPISODE_SERIES = "episode_series"
    const val EPISODE_PLAYER = "episode_player"
    const val BOOK_DETAILS = "book_details"
    const val DOWNLOADS = "downloads"
    const val DOWNLOAD = "download"
    const val EPISODE_LINK = "episode_link"
    const val EPISODES_SEARCH = "episodes_search"

    // Why: the reason of the Episodes tab's Pro continuation, beside those of EpisodeSuggestionReason.
    const val PRO_CONTINUATION_REASON = "pro_continuation"
}
