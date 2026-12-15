package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.model.book.BookId
import kotlin.time.Duration

/*
 * Why: an episode marked as not completed while it is in the player starts over, or the player would go on from, and
 * save again, the position it was sent back from; an ended session too, or its save on stop would complete it again.
 */
internal fun EpisodePlaybackController.restartIfLoaded(
    bookId: BookId,
    episodeNumber: Int,
) {
    val session = state.value.session ?: return
    if (session.bookId == bookId && session.episode == episodeNumber) seekTo(Duration.ZERO)
}
