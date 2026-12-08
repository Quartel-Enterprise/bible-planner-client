package com.quare.bibleplanner.core.chapterlistening.domain.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration

// Why: a null start resumes where the person stopped, or from the start once the episode was heard to the end.
data class EpisodePlaybackRequestModel(
    val bookId: BookId,
    val episode: Int,
    val language: Language,
    val title: String,
    val seriesTitle: String,
    val duration: Duration,
    val startPosition: Duration?,
)
