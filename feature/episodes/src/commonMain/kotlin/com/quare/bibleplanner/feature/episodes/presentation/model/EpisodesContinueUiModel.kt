package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSuggestionReason
import com.quare.bibleplanner.core.model.book.BookId

/*
 * Why: isTabIntroduced is false until something was heard, while the card comes with a line on what the episodes are.
 * isFree only marks a free episode for someone without Pro, who has others to pay for.
 */
data class EpisodesContinueUiModel(
    val bookId: BookId,
    val bookName: String,
    val episodeNumber: Int,
    val title: String,
    val thumbnailUrl: String?,
    val progressPercent: Int,
    val durationMinutes: Int,
    val kind: ContinueEpisodeKind,
    val reason: EpisodeSuggestionReason,
    val isTabIntroduced: Boolean,
    val isFree: Boolean,
    val isLocked: Boolean,
    val isFinished: Boolean,
    val proContinuation: EpisodesProContinuationUiModel?,
)
