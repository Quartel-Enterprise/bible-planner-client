package com.quare.bibleplanner.feature.episodes.presentation.helper

// Why: the parts of an episode's share link, which EpisodeShareLinkBuilder writes and EpisodeShareLinkParser reads.
internal object EpisodeShareLinkFormat {
    const val SITE = "https://www.bibleplanner.app"
    const val EPISODE_PATH = "/e/"
    const val START_PARAMETER = "t"
    const val LANGUAGE_PARAMETER = "lang"
}
