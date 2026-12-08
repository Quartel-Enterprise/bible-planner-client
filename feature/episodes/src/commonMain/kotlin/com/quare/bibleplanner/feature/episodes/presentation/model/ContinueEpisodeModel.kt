package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

internal data class ContinueEpisodeModel(
    val bookId: BookId,
    val episode: EpisodeModel,
    val kind: ContinueEpisodeKind,
    // Why: an episode heard partway resumes in the language it was heard in, where its position was saved.
    val language: Language?,
)
