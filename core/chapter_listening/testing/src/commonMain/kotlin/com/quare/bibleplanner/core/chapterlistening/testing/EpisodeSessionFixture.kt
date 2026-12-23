package com.quare.bibleplanner.core.chapterlistening.testing

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

fun session(
    bookId: BookId,
    episode: Int,
    status: EpisodePlaybackStatusModel,
    failure: EpisodeFailureModel? = null,
    position: Duration = Duration.ZERO,
    language: Language = Language.ENGLISH,
    media: EpisodeMediaModel? = null,
    hasEndedBySleepTimer: Boolean = false,
): EpisodePlaybackSessionModel = EpisodePlaybackSessionModel(
    bookId = bookId,
    episode = episode,
    language = language,
    title = "Episode $episode",
    seriesTitle = bookId.name,
    media = media,
    position = position,
    duration = ENGLISH_DURATION_SECONDS.seconds,
    status = status,
    failure = failure,
    hasEndedBySleepTimer = hasEndedBySleepTimer,
)
