package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: a book whose series isn't published yet is listed as coming soon, with no progress and nothing to open.
 * unstartedAccess is null once something of the series was heard, when its row shows the progress instead.
 */
data class EpisodeBookUiModel(
    val bookId: BookId,
    val name: String,
    val coverUrl: String?,
    val listenedCount: Int,
    val episodeCount: Int,
    val percent: Int,
    val isCompleted: Boolean,
    val isComingSoon: Boolean,
    val unstartedAccess: EpisodeBookAccess?,
)
