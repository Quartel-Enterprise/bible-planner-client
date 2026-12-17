package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.time.Duration

/*
 * Why: an episode marked as not completed keeps its place in the player, unless it has ended: its save on stop would
 * complete it again, and playing it again starts over anyway.
 */
internal fun EpisodePlaybackController.restartIfEnded(
    bookId: BookId,
    episodeNumber: Int,
) {
    val session = state.value.session ?: return
    val isThisEpisode = session.bookId == bookId && session.episode == episodeNumber
    if (isThisEpisode && session.status == EpisodePlaybackStatusModel.FINISHED) seekTo(Duration.ZERO)
}
