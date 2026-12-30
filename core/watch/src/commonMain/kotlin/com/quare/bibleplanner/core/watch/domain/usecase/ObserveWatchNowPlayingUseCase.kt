package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.chapterlistening.domain.audio.ListeningAudioOwner
import com.quare.bibleplanner.core.chapterlistening.domain.controller.ChapterListeningController
import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.GetListeningChapterTitle
import com.quare.bibleplanner.core.chapterlistening.domain.usecase.ObserveListeningAudioOwner
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.core.watch.domain.model.WatchListeningOriginModel
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/*
 * Why: opening the screen of a session that ended or stopped at the free limit would start it over. A chapter that lost
 * its connection stays, for its screen to try again. A chapter and an episode may both be paused, so the last one heard
 * wins while it has something to go on with. With neither holding the audio the episode wins, as in the phone's mini player.
 */
internal class ObserveWatchNowPlayingUseCase(
    private val observeListeningAudioOwner: ObserveListeningAudioOwner,
    private val chapterListeningController: ChapterListeningController,
    private val episodePlaybackController: EpisodePlaybackController,
    private val watchListeningOriginHolder: WatchListeningOriginHolder,
    private val getListeningChapterTitle: GetListeningChapterTitle,
) : ObserveWatchNowPlaying {
    override fun invoke(): Flow<WatchNowPlayingModel?> = combine(
        observeListeningAudioOwner(),
        observeListening(),
        observeEpisode(),
    ) { owner, listening, episode ->
        if (owner == ListeningAudioOwner.CHAPTER) listening ?: episode else episode ?: listening
    }.distinctUntilChanged()

    private fun observeListening(): Flow<WatchNowPlayingModel?> {
        val titles = mutableMapOf<ChapterLocationModel, String>()
        return combine(
            chapterListeningController.state
                .map { state -> state.session?.takeUnless(ListeningSessionModel::isOver) }
                .distinctUntilChanged(::isSamePlayback),
            watchListeningOriginHolder.origin,
        ) { session, origin ->
            session
                ?.toNowPlaying(
                    origin = origin,
                    getTitle = { chapter -> titles.getOrPut(chapter) { getListeningChapterTitle(chapter) } },
                )
        }.distinctUntilChanged()
    }

    // Why: the session changes on every word read, and only these say what is playing and which screen shows it.
    private fun isSamePlayback(
        old: ListeningSessionModel?,
        new: ListeningSessionModel?,
    ): Boolean = old?.segment == new?.segment && old?.day == new?.day && old?.isPlaying == new?.isPlaying

    private fun observeEpisode(): Flow<WatchNowPlayingModel?> = episodePlaybackController.state
        .map { state ->
            state.session
                ?.takeIf { session -> session.status.isLoaded }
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
}
