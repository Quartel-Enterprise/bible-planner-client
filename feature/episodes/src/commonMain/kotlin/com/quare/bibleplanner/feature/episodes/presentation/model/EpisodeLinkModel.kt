package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.utils.locale.Language

// Why: an episode's share link as the address gave it, before anything checks that its book and episode exist.
data class EpisodeLinkModel(
    val bookSlug: String,
    val episodeNumber: Int,
    val startSeconds: Int?,
    val language: Language?,
)
