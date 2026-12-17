package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.episodes.domain.model.isNearEpisodeEnd
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.time.Duration

/*
 * Why: an episode marked as not completed keeps its place in the player, unless it has ended or stopped at its very
 * end: its save on stop would complete it again, playing on would end it within seconds, and a fresh play starts over.
 */
internal fun EpisodePlaybackController.restartIfEnded(
    bookId: BookId,
    episodeNumber: Int,
) {
    val session = state.value.session ?: return
    val isThisEpisode = session.bookId == bookId && session.episode == episodeNumber
    val isAtEnd = session.status == EpisodePlaybackStatusModel.FINISHED ||
        isNearEpisodeEnd(
            position = session.position,
            duration = session.duration,
        )
    if (isThisEpisode && isAtEnd) seekTo(Duration.ZERO)
}
