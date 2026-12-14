package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/*
 * Why: the episode the player saw end while it was shown. One found already ended (from the mini player or the lock
 * screen) is not, so its series is celebrated on the series screen instead; it is forgotten once it plays again.
 */
internal class EpisodeEndingTracker(
    private val bookId: BookId,
) {
    private var lastEnding: EpisodeEndingModel? = null

    fun observeEndings(
        playback: Flow<EpisodePlaybackStateModel>,
        episodeNumbers: Flow<Int>,
    ): Flow<EpisodeEndingModel> = combine(
        playback,
        episodeNumbers,
    ) { state, episodeNumber ->
        EpisodeEndingModel(
            episodeNumber = episodeNumber,
            hasEnded = state.session.hasEnded(
                bookId = bookId,
                episodeNumber = episodeNumber,
            ),
        )
    }.distinctUntilChanged()

    fun findEndedHereEpisodeOrNull(
        ending: EpisodeEndingModel,
        isShown: Boolean,
        endedHereEpisodeNumber: Int?,
    ): Int? {
        val previous = lastEnding
        lastEnding = ending
        return when {
            !ending.hasEnded -> null
            isShown && previous == ending.copy(hasEnded = false) -> ending.episodeNumber
            else -> endedHereEpisodeNumber
        }
    }
}

// Why: the one rule for "the player's episode ended", which its countdown and its celebration both follow.
internal fun EpisodePlaybackSessionModel?.hasEnded(
    bookId: BookId,
    episodeNumber: Int,
): Boolean = this != null &&
    this.bookId == bookId &&
    episode == episodeNumber &&
    status == EpisodePlaybackStatusModel.FINISHED
