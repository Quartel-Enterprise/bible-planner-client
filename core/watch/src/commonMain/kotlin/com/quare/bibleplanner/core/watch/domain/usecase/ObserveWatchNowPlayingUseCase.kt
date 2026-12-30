package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningChapterTitle
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveActiveListeningOwner
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.watch.domain.model.WatchListeningOriginModel
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/*
 * Why: a session that ended, failed or stopped at the free limit has nothing to go on with, and opening its screen would
 * start it over. A chapter and an episode may both be paused, so the last one heard wins while it has something to go on with.
 */
internal class ObserveWatchNowPlayingUseCase(
    private val observeActiveListeningOwner: ObserveActiveListeningOwner,
    private val chapterListeningController: ChapterListeningController,
    private val episodePlaybackController: EpisodePlaybackController,
    private val watchListeningOriginHolder: WatchListeningOriginHolder,
    private val getListeningChapterTitle: GetListeningChapterTitle,
) : ObserveWatchNowPlaying {
    override fun invoke(): Flow<WatchNowPlayingModel?> = combine(
        observeActiveListeningOwner(),
        observeListening(),
        observeEpisode(),
    ) { owner, listening, episode ->
        when (owner) {
            ListeningAudioOwner.CHAPTER -> listening ?: episode
            ListeningAudioOwner.EPISODE -> episode ?: listening
            null -> null
        }
    }.distinctUntilChanged()

    private fun observeListening(): Flow<WatchNowPlayingModel?> {
        // Why: the player's state changes on every word read, and the title only with the chapter.
        val titles = mutableMapOf<ChapterLocationModel, String>()
        return combine(
            chapterListeningController.state,
            watchListeningOriginHolder.origin,
        ) { state, origin ->
            state.session
                ?.takeIf { session -> session.status.canGoOn() }
                ?.toNowPlaying(
                    origin = origin,
                    getTitle = { chapter -> titles.getOrPut(chapter) { getListeningChapterTitle(chapter) } },
                )
        }.distinctUntilChanged()
    }

    private fun observeEpisode(): Flow<WatchNowPlayingModel?> = episodePlaybackController.state
        .map { state ->
            state.session
                ?.takeIf { session -> session.status.canGoOn() }
                ?.toNowPlaying()
        }.distinctUntilChanged()

    private suspend fun ListeningSessionModel.toNowPlaying(
        origin: WatchListeningOriginModel?,
        getTitle: suspend (ChapterLocationModel) -> String,
    ): WatchNowPlayingModel? {
        val sessionDay = day?.location
        val sessionOrigin = origin?.takeIf { sessionDay == null && it.segment == segment }
        return (sessionDay ?: sessionOrigin?.day)?.let { location ->
            WatchNowPlayingModel.Listening(
                title = getTitle(segment.chapter),
                isPlaying = isPlaying,
                day = location,
                rowIndex = sessionOrigin?.rowIndex,
            )
        }
    }

    private fun EpisodePlaybackSessionModel.toNowPlaying(): WatchNowPlayingModel = WatchNowPlayingModel.Episode(
        title = title,
        isPlaying = isPlaying,
        bookId = bookId,
        episodeNumber = episode,
    )

    private fun ListeningStatusModel.canGoOn(): Boolean = when (this) {
        ListeningStatusModel.PREPARING,
        ListeningStatusModel.PLAYING,
        ListeningStatusModel.PAUSED,
        ListeningStatusModel.INTERRUPTED,
        -> true

        ListeningStatusModel.NEEDS_CONNECTION,
        ListeningStatusModel.NEEDS_SIGN_IN,
        ListeningStatusModel.VERSION_UNAVAILABLE,
        ListeningStatusModel.AUDIO_UNAVAILABLE,
        ListeningStatusModel.NARRATION_PAUSED,
        ListeningStatusModel.LIMIT_REACHED,
        ListeningStatusModel.NEXT_LOCKED,
        ListeningStatusModel.FINISHED,
        -> false
    }

    private fun EpisodePlaybackStatusModel.canGoOn(): Boolean = when (this) {
        EpisodePlaybackStatusModel.PREPARING,
        EpisodePlaybackStatusModel.PLAYING,
        EpisodePlaybackStatusModel.PAUSED,
        EpisodePlaybackStatusModel.INTERRUPTED,
        -> true

        EpisodePlaybackStatusModel.FINISHED,
        EpisodePlaybackStatusModel.UNAVAILABLE,
        -> false
    }
}
