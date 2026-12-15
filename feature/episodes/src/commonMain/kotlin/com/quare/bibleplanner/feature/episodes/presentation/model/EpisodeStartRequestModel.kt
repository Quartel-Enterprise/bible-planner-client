package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration

internal data class EpisodeStartRequestModel(
    val bookId: BookId,
    val episodeNumber: Int,
    val position: Duration?,
    val language: Language?,
)
