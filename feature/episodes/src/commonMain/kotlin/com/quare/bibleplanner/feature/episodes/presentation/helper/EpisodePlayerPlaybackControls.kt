package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.episode.EpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePictureInPictureControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerPlaybackUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlin.time.Duration.Companion.seconds

/*
 * Why: the watch page's transport and keys, and the system Picture-in-Picture window's buttons drive the same
 * player and are tracked by the state they act on, so they live together, apart from the page's ViewModel. session is the episode
 * on screen's, null while another one plays.
 */
internal class EpisodePlayerPlaybackControls(
    private val playbackController: EpisodePlaybackController,
    private val trackEvent: TrackEvent,
) {
    private val shortcutActions = EpisodePlayerShortcutActions(trackEvent)

    fun onPlayPauseClick(session: EpisodePlaybackSessionModel?) {
        session ?: return
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
            params = mapOf(AnalyticsParams.CONTROL to session.toPlayPauseControl()),
        )
        playbackController.togglePlayPause()
    }

    // Why: the transport, the keys and the window's events in one call, which keeps the page's ViewModel within its size.
    fun onEvent(
        event: EpisodePlayerPlaybackUiEvent,
        session: EpisodePlaybackSessionModel?,
        bookId: BookId,
        episodeNumber: Int,
        state: EpisodePlayerUiState,
        send: (EpisodePlayerUiEvent) -> Unit,
    ) {
        when (event) {
            EpisodePlayerUiEvent.OnPlayPauseClick -> onPlayPauseClick(session)

            EpisodePlayerUiEvent.OnSkipForwardClick -> playbackController.skipForward()

            EpisodePlayerUiEvent.OnSkipBackwardClick -> playbackController.skipBackward()

            is EpisodePlayerUiEvent.OnSkipBy -> playbackController.seekTo(
                playbackController.currentPosition + event.seconds.seconds,
            )

            is EpisodePlayerUiEvent.OnSeek -> playbackController.seekTo(event.positionSeconds.seconds)

            is EpisodePlayerUiEvent.OnShortcutPress -> shortcutActions.onShortcutPress(
                shortcut = event.shortcut,
                isRepeat = event.isRepeat,
                state = state,
                send = send,
            )

            is EpisodePlayerUiEvent.OnShortcutPercentPress -> shortcutActions.onPercentPress(
                percent = event.percent,
                state = state,
                send = send,
            )

            is EpisodePlayerUiEvent.OnPictureInPictureChange -> onPictureInPictureChange(
                isActive = event.isActive,
                isDismissed = event.isDismissed,
                session = session,
                bookId = bookId,
                episodeNumber = episodeNumber,
            )

            is EpisodePlayerUiEvent.OnPictureInPictureControlClick -> onPictureInPictureControlClick(
                control = event.control,
                session = session,
                playNext = { send(EpisodePlayerUiEvent.OnNextEpisodeClick) },
            )
        }
    }

    fun onPictureInPictureChange(
        isActive: Boolean,
        isDismissed: Boolean,
        session: EpisodePlaybackSessionModel?,
        bookId: BookId,
        episodeNumber: Int,
    ) {
        if (!isActive) {
            if (isDismissed && session?.isPlaying == true) playbackController.togglePlayPause()
            return
        }
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PIP_ENTERED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episodeNumber,
            ),
        )
    }

    // Why: next plays through the page's own next button, which keeps its paywall and countdown rules.
    fun onPictureInPictureControlClick(
        control: EpisodePictureInPictureControl,
        session: EpisodePlaybackSessionModel?,
        playNext: () -> Unit,
    ) {
        session ?: return
        val controlParam = when (control) {
            EpisodePictureInPictureControl.PLAY_PAUSE -> session.toPlayPauseControl()
            EpisodePictureInPictureControl.SKIP_BACKWARD -> EpisodePlayerControl.SKIP_BACKWARD
            EpisodePictureInPictureControl.SKIP_FORWARD -> EpisodePlayerControl.SKIP_FORWARD
            EpisodePictureInPictureControl.NEXT -> EpisodePlayerControl.NEXT
        }
        trackEvent(
            name = AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED,
            params = mapOf(AnalyticsParams.CONTROL to controlParam),
        )
        when (control) {
            EpisodePictureInPictureControl.PLAY_PAUSE -> playbackController.togglePlayPause()
            EpisodePictureInPictureControl.SKIP_BACKWARD -> playbackController.skipBackward()
            EpisodePictureInPictureControl.SKIP_FORWARD -> playbackController.skipForward()
            EpisodePictureInPictureControl.NEXT -> playNext()
        }
    }

    private fun EpisodePlaybackSessionModel.toPlayPauseControl(): String =
        if (isPlaying) EpisodePlayerControl.PAUSE else EpisodePlayerControl.PLAY
}
