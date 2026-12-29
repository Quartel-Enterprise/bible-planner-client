package com.quare.bibleplanner.core.episodes.domain.resolver

import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language

private const val PARTWAY_POSITION_SECONDS = 100.0

internal fun finished(
    episode: Int,
    savedAt: Long,
): EpisodeProgressModel = progress(
    episode = episode,
    isFinished = true,
    updatedAtEpochMillis = savedAt,
)

internal fun partway(
    episode: Int,
    savedAt: Long,
): EpisodeProgressModel = progress(
    episode = episode,
    positionSeconds = PARTWAY_POSITION_SECONDS,
    updatedAtEpochMillis = savedAt,
)

internal fun fromTheStart(
    bookId: BookId,
    number: Int,
): ContinueEpisodeModel = ContinueEpisodeModel(
    bookId = bookId,
    episode = episode(number),
    kind = ContinueEpisodeKind.START,
    language = null,
)

internal fun whereItStopped(
    bookId: BookId,
    number: Int,
): ContinueEpisodeModel = ContinueEpisodeModel(
    bookId = bookId,
    episode = episode(number),
    kind = ContinueEpisodeKind.CONTINUE,
    language = Language.ENGLISH,
)

internal fun onceAgain(
    bookId: BookId,
    number: Int,
): ContinueEpisodeModel = ContinueEpisodeModel(
    bookId = bookId,
    episode = episode(number),
    kind = ContinueEpisodeKind.LISTEN_AGAIN,
    language = null,
)
