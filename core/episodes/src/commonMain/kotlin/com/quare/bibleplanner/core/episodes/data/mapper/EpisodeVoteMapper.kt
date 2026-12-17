package com.quare.bibleplanner.core.episodes.data.mapper

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel

// Why: the values the episode_votes table's check accepts.
internal class EpisodeVoteMapper {
    fun toValue(vote: EpisodeVoteModel): String = when (vote) {
        EpisodeVoteModel.LIKE -> LIKE
        EpisodeVoteModel.DISLIKE -> DISLIKE
    }

    fun fromValueOrNull(value: String): EpisodeVoteModel? = when (value) {
        LIKE -> EpisodeVoteModel.LIKE
        DISLIKE -> EpisodeVoteModel.DISLIKE
        else -> null
    }

    private companion object {
        const val LIKE = "like"
        const val DISLIKE = "dislike"
    }
}
