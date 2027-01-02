package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.transform

// Why: only an episode started from a screen reports its failure to play there, once, so each screen holds its own.
internal class EpisodePlaybackFailureWatcher(
    private val playbackController: EpisodePlaybackController,
) {
    private val failuresShown = setOf(
        EpisodeFailureModel.NO_CONNECTION,
        EpisodeFailureModel.NO_ANSWER,
        EpisodeFailureModel.SLOW_NETWORK,
        EpisodeFailureModel.CAPTIVE_PORTAL,
        EpisodeFailureModel.WRONG_CLOCK,
        EpisodeFailureModel.SERVER_TROUBLE,
        EpisodeFailureModel.UNAVAILABLE,
        EpisodeFailureModel.NOT_FOUND,
        EpisodeFailureModel.APP_CHECK_REJECTED,
    )
    private var startedBookId: BookId? = null
    private var startedEpisodeNumber: Int? = null

    fun watch(
        bookId: BookId,
        episodeNumber: Int,
    ) {
        startedBookId = bookId
        startedEpisodeNumber = episodeNumber
    }

    fun observeFailures(): Flow<Unit> = playbackController.state.transform { playbackState ->
        val session = playbackState.session
        if (session != null && isFailureOfStartedEpisode(session)) {
            startedBookId = null
            startedEpisodeNumber = null
            emit(Unit)
        }
    }

    private fun isFailureOfStartedEpisode(session: EpisodePlaybackSessionModel): Boolean =
        session.bookId == startedBookId && session.episode == startedEpisodeNumber && session.failure in failuresShown
}
