package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.selectedOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.findEpisodeAfterOrNull
import com.quare.bibleplanner.core.episodes.domain.model.isLocked
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.domain.resolver.findHeardLanguageOrNull
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import com.quare.bibleplanner.core.watch.presentation.episodes.toUnavailableReason
import kotlin.time.DurationUnit

internal class WatchEpisodePlayerUiStateMapper(
    private val timelineResolver: TimelineResolver,
    private val languagePicker: EpisodeLanguagePicker,
) {
    fun map(
        bookId: BookId,
        localState: WatchEpisodePlayerLocalState,
        playback: EpisodePlaybackStateModel,
        episodes: WatchEpisodesModel?,
        bookProgress: List<EpisodeProgressModel>,
        isOutputReady: Boolean,
        isSpeakerOffered: Boolean,
        outputDevice: WatchAudioDeviceModel?,
    ): WatchEpisodePlayerUiState = when (val request = localState.request) {
        WatchEpisodeRequest.Loading -> WatchEpisodePlayerUiState.Loading

        WatchEpisodeRequest.WaitingForOutput -> WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered)

        WatchEpisodeRequest.Locked -> WatchEpisodePlayerUiState.Locked

        is WatchEpisodeRequest.Failed -> WatchEpisodePlayerUiState.Unavailable(request.reason)

        WatchEpisodeRequest.Started ->
            playback.session
                ?.takeIf { session -> session.bookId == bookId && session.episode == localState.episodeNumber }
                ?.let { session ->
                    when {
                        session.status == EpisodePlaybackStatusModel.UNAVAILABLE -> session.failure.toUiState()

                        session.status == EpisodePlaybackStatusModel.FINISHED -> createFinished(
                            session = session,
                            localState = localState,
                            episodes = episodes,
                        )

                        // Why: a subscription made meanwhile gives the episode playing its screen back.
                        localState.isNextRefused && episodes?.isNextLocked(session) == true ->
                            WatchEpisodePlayerUiState.Locked

                        !session.isPlaying && !isOutputReady -> WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered)

                        session.isPlaying && session.media == null -> WatchEpisodePlayerUiState.Preparing(session.title)

                        else -> createPlayer(
                            session = session,
                            localState = localState,
                            playback = playback,
                            episodes = episodes,
                            bookProgress = bookProgress,
                            outputDevice = outputDevice,
                        )
                    }
                } ?: WatchEpisodePlayerUiState.Loading
    }

    // Why: the server has the last word on the subscription, whose last answer the watch may have kept too long.
    private fun EpisodeFailureModel?.toUiState(): WatchEpisodePlayerUiState = if (
        this == EpisodeFailureModel.PRO_REQUIRED
    ) {
        WatchEpisodePlayerUiState.Locked
    } else {
        WatchEpisodePlayerUiState.Unavailable(
            this?.toUnavailableReason() ?: WatchEpisodesUnavailableReason.UNAVAILABLE,
        )
    }

    // Why: an episode the account can't play has nothing to count down to, so the subscription is offered at once.
    private fun createFinished(
        session: EpisodePlaybackSessionModel,
        localState: WatchEpisodePlayerLocalState,
        episodes: WatchEpisodesModel?,
    ): WatchEpisodePlayerUiState = if (episodes?.isNextLocked(session) == true) {
        WatchEpisodePlayerUiState.Locked
    } else {
        WatchEpisodePlayerUiState.Finished(
            nextEpisode = episodes?.findNextEpisodeOrNull(session),
            countdownSeconds = localState.countdownSeconds,
        )
    }

    private fun WatchEpisodesModel.isNextLocked(session: EpisodePlaybackSessionModel): Boolean =
        findSeriesOrNull(session.bookId)
            ?.series
            ?.findEpisodeAfterOrNull(session.episode)
            ?.isLocked(isPro) == true

    private fun createPlayer(
        session: EpisodePlaybackSessionModel,
        localState: WatchEpisodePlayerLocalState,
        playback: EpisodePlaybackStateModel,
        episodes: WatchEpisodesModel?,
        bookProgress: List<EpisodeProgressModel>,
        outputDevice: WatchAudioDeviceModel?,
    ): WatchEpisodePlayerUiState {
        val seriesProgress = episodes?.findSeriesOrNull(session.bookId)
        val episode = seriesProgress?.findEpisodeOrNull(session.episode)
        return WatchEpisodePlayerUiState.Player(
            bookId = session.bookId,
            episodeNumber = session.episode,
            episodeCount = seriesProgress?.series?.episodeCount,
            title = session.title,
            coverUrl = episode?.languages?.get(session.language)?.thumbnailUrl,
            caption = session.media
                ?.takeIf { localState.isCaptionShown }
                ?.let { media ->
                    timelineResolver.findCueAt(
                        timeline = media.timeline,
                        seconds = session.position.toDouble(DurationUnit.SECONDS),
                    )
                }?.text,
            isPlaying = session.isPlaying,
            positionSeconds = session.position.inWholeSeconds,
            durationSeconds = session.duration.inWholeSeconds,
            progress = session.calculateProgress(),
            speed = playback.speed,
            sleepTimer = playback.sleepTimer.selectedOption,
            isCaptionShown = localState.isCaptionShown,
            isCompleted = bookProgress.any { progress ->
                progress.episode == session.episode && progress.isFinished
            },
            chapterNumber = episode?.chapters?.first,
            nextEpisode = episodes?.findNextEpisodeOrNull(session),
            outputDevice = outputDevice,
        )
    }

    private fun WatchEpisodesModel.findNextEpisodeOrNull(session: EpisodePlaybackSessionModel): WatchNextEpisodeModel? {
        val seriesProgress = findSeriesOrNull(session.bookId) ?: return null
        val episode = seriesProgress.series.findEpisodeAfterOrNull(session.episode) ?: return null
        val playbackLanguage = languagePicker.findPlaybackLanguageOrNull(
            episode = episode,
            preferredLanguage = seriesProgress.findHeardLanguageOrNull(episode.number) ?: session.language,
            appLanguage = language,
        ) ?: return null
        return WatchNextEpisodeModel(
            number = episode.number,
            title = episode.languages.getValue(playbackLanguage).title,
        )
    }

    // Why: from whole seconds, as the state's position, or it would change on every tick of the player.
    private fun EpisodePlaybackSessionModel.calculateProgress(): Float {
        val durationSeconds = duration.inWholeSeconds
        return if (durationSeconds > 0) {
            (position.inWholeSeconds.toFloat() / durationSeconds).coerceIn(0f, 1f)
        } else {
            0f
        }
    }
}
