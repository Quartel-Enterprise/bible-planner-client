package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.model.book.BookId

data class EpisodesContinueUiModel(
    val bookId: BookId,
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
    val thumbnailUrl: String?,
    val progressPercent: Int,
    val kind: ContinueEpisodeKind,
    val isLocked: Boolean,
    val isFinished: Boolean,
)
