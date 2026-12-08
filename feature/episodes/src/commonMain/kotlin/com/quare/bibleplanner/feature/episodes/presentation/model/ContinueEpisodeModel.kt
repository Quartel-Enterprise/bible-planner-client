package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.model.book.BookId

internal data class ContinueEpisodeModel(
    val bookId: BookId,
    val episode: EpisodeModel,
    val kind: ContinueEpisodeKind,
)
