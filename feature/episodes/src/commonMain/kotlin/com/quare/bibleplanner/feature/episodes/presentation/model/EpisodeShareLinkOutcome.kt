package com.quare.bibleplanner.feature.episodes.presentation.model

// Why: what a share link did, as the analytics event reports it.
internal enum class EpisodeShareLinkOutcome(
    val analyticsValue: String,
) {
    PLAYED("played"),
    LOCKED("locked"),
    UNAVAILABLE("unavailable"),
    FAILED("failed"),
}
