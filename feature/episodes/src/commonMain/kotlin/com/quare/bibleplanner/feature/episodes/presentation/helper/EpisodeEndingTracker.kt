package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeEndingModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.scan

/*
 * Why: the episode the player saw end while it was shown. One found already ended (from the mini player or the lock
 * screen) is not, so its series is celebrated on the series screen instead; it is forgotten once it plays again.
 */
internal class EpisodeEndingTracker(
    private val bookId: BookId,
) {
    fun createEnding(
        playback: EpisodePlaybackStateModel,
        episodeNumber: Int,
    ): EpisodeEndingModel = EpisodeEndingModel(
        playback = playback,
        episodeNumber = episodeNumber,
        hasEnded = playback.session.hasEnded(
            bookId = bookId,
            episodeNumber = episodeNumber,
        ),
        endedHereEpisodeNumber = null,
    )

    fun observeEndings(
        initial: EpisodeEndingModel,
        playback: Flow<EpisodePlaybackStateModel>,
        episodeNumbers: Flow<Int>,
        isShown: () -> Boolean,
    ): Flow<EpisodeEndingModel> = combine(
        playback,
        episodeNumbers,
        ::createEnding,
    ).scan(initial) { previous, current ->
        current.copy(
            endedHereEpisodeNumber = when {
                !current.hasEnded || previous.episodeNumber != current.episodeNumber -> null
                !previous.hasEnded && isShown() -> current.episodeNumber
                else -> previous.endedHereEpisodeNumber
            },
        )
    }.drop(1)
        .distinctUntilChanged()
}

// Why: the one rule for "the player's episode ended", which its countdown and its celebration both follow.
internal fun EpisodePlaybackSessionModel?.hasEnded(
    bookId: BookId,
    episodeNumber: Int,
): Boolean = this != null &&
    this.bookId == bookId &&
    episode == episodeNumber &&
    status == EpisodePlaybackStatusModel.FINISHED
