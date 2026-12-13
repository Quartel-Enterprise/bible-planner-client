package com.quare.bibleplanner.core.chapterlistening.domain.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration

/*
 * Why: a null start resumes where the person stopped, or from the start once the episode was heard to the end.
 * [media] is the episode's files when the caller already fetched them (a language switch), so they aren't fetched
 * twice; [shouldPlay] false loads the episode paused, as a switch made while it was paused.
 */
data class EpisodePlaybackRequestModel(
    val bookId: BookId,
    val episode: Int,
    val language: Language,
    val title: String,
    val seriesTitle: String,
    val duration: Duration,
    val startPosition: Duration?,
    val media: EpisodeMediaModel?,
    val shouldPlay: Boolean,
)
