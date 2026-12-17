package com.quare.bibleplanner.core.episodes.data.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel

// Why: a tapped vote shown before the server answers; tapId tells a later tap's vote from this one's.
internal data class EpisodePendingVoteModel(
    val vote: EpisodeVoteModel?,
    val tapId: Long,
)
