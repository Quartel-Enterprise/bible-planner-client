package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel

// Why: a tap still being handled; tapId tells a later tap of the same episode from this one.
internal data class EpisodeVoteTapModel(
    val tapId: Long,
    val vote: EpisodeVoteModel?,
)
