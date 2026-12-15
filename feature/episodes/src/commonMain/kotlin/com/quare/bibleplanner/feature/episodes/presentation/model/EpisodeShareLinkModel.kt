package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

// Why: a share link whose address read well; whether its episode is published is the series' to say.
internal data class EpisodeShareLinkModel(
    val bookId: BookId,
    val episodeNumber: Int,
    val startSeconds: Int?,
    val language: Language?,
)
