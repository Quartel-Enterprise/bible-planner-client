package com.quare.bibleplanner.core.episodes.domain.model

// Why: the thumbs on an episode's watch page; no vote at all is null, not a third value.
enum class EpisodeVoteModel {
    LIKE,
    DISLIKE,
}
