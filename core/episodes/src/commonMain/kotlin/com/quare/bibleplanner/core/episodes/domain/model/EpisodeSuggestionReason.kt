package com.quare.bibleplanner.core.episodes.domain.model

// Why: the Episodes tab titles its first card after it, and the card's tap is told apart by it.
enum class EpisodeSuggestionReason(
    val analyticsValue: String,
) {
    CONTINUE("continue"),
    START("start"),
    READING_PLAN("reading_plan"),
    UP_NEXT("up_next"),
    LISTEN_AGAIN("listen_again"),
}
