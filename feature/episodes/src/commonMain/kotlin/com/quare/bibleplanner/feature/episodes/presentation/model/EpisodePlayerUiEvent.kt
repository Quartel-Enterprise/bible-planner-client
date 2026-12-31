package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSpeed
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

sealed interface EpisodePlayerUiEvent : UiEvent {
    // Why: whether the tap plays or pauses is only known from the player's state.
    data object OnPlayPauseClick : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
        )
    }

    data object OnSkipForwardClick : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.SKIP_FORWARD)
    }

    data object OnSkipBackwardClick : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.SKIP_BACKWARD)
    }

    // Why: the keys' skip, back when negative; a held key repeats it many times, so only its first press counts.
    data class OnSkipBy(
        val seconds: Int,
        val isRepeat: Boolean,
    ) : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = when {
            isRepeat -> EventAnalytics.NotTracked
            seconds < 0 -> createControlAnalytics(EpisodePlayerControl.SKIP_BACKWARD)
            else -> createControlAnalytics(EpisodePlayerControl.SKIP_FORWARD)
        }
    }

    // Why: seconds rather than a Duration, which reaches Swift and JavaScript as an encoded Long.
    data class OnSeek(
        val positionSeconds: Double,
    ) : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.SEEK)
    }

    // Why: isRepeat is a held key's; whether this is the shortcut's first use in the player is only known here.
    data class OnShortcutPress(
        val shortcut: EpisodePlayerShortcut,
        val isRepeat: Boolean,
    ) : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_USED,
        )
    }

    // Why: a digit's press, SEEK_TO_PERCENT, which alone says where to seek.
    data class OnShortcutPercentPress(
        val percent: Int,
    ) : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_SHORTCUT_USED,
        )
    }

    data class OnTranscriptLineClick(
        override val lineNumber: Int,
    ) : EpisodePlayerLineSeekUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.TRANSCRIPT_LINE)
    }

    // Why: a part starts where its line starts, so the tap seeks as a transcript line's does.
    data class OnTimelinePartClick(
        override val lineNumber: Int,
    ) : EpisodePlayerLineSeekUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.TIMELINE_PART)
    }

    // Why: "In this episode" opens and closes on each platform's own, so the ViewModel only tracks it.
    data class OnTimelinePartsToggle(
        val isExpanded: Boolean,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_PARTS_TOGGLED,
            params = mapOf(AnalyticsParams.IS_EXPANDED to isExpanded),
        )
    }

    // Why: the platform's player keeps its own volume (the web's), so the ViewModel only tracks it, once it is let go.
    data class OnVolumeChange(
        val percent: Int,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_VOLUME_CHANGED,
            params = mapOf(AnalyticsParams.PERCENT to percent),
        )
    }

    data class OnMuteToggle(
        val isMuted: Boolean,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_MUTE_TOGGLED,
            params = mapOf(AnalyticsParams.IS_MUTED to isMuted),
        )
    }

    data object OnRetryClick : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.RETRY)
    }

    data object OnReplayClick : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = createControlAnalytics(EpisodePlayerControl.REPLAY)
    }

    // Why: "Só áudio" in the settings; the transcript opens and closes on its own, whichever this is.
    data class OnAudioOnlyToggle(
        override val isEnabled: Boolean,
    ) : EpisodePlayerSavedSwitchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_AUDIO_ONLY_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data object OnTranscriptOpen : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_TRANSCRIPT_OPENED,
            params = emptyMap(),
        )
    }

    data object OnTranscriptClose : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_TRANSCRIPT_CLOSED,
            params = emptyMap(),
        )
    }

    // Why: off, an episode that ends shows the next one without counting down to it.
    data class OnAutoPlayNextToggle(
        override val isEnabled: Boolean,
    ) : EpisodePlayerSavedSwitchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_AUTOPLAY_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    // Why: on, the player gives the video the full width where it has two columns.
    data class OnTheaterModeToggle(
        override val isEnabled: Boolean,
    ) : EpisodePlayerSavedSwitchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_THEATER_MODE_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    // Why: a row of the series in the player; whether it is locked, and so opens the paywall, is only known here.
    data class OnEpisodeRowClick(
        val episodeNumber: Int,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
            ),
        )
    }

    /*
     * Why: the episode on screen or a row's; whether it downloads or opens the paywall, and in which language, is only
     * known to the ViewModel.
     */
    data class OnDownloadClick(
        override val episodeNumber: Int,
    ) : EpisodePlayerSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_DOWNLOAD_STARTED,
                AnalyticsEventNames.EPISODE_LOCKED,
            ),
        )
    }

    data class OnCancelDownloadClick(
        override val episodeNumber: Int,
    ) : EpisodePlayerSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_DOWNLOAD_CANCELLED,
        )
    }

    // Why: sent once the person confirms; the download's language is only known to the ViewModel.
    data class OnDeleteDownloadClick(
        override val episodeNumber: Int,
    ) : EpisodePlayerSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_DOWNLOAD_DELETED,
        )
    }

    // Why: isFinished is what the episode is marked as; it is only tracked once the mark is saved.
    data class OnFinishedToggle(
        override val episodeNumber: Int,
        val isFinished: Boolean,
    ) : EpisodePlayerSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_LISTENED_TOGGLED,
        )
    }

    /*
     * Why: the thumb tapped; the vote it leaves (that one, the other, or none) and whether it opens the login are the
     * ViewModel's.
     */
    data class OnVoteClick(
        val vote: EpisodeVoteModel,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.EPISODE_VOTED)
    }

    // Why: the platform shares or copies the link itself (the system sheet, the clipboard), so this only reports it.
    data class OnLinkShare(
        val bookId: BookId,
        val episodeNumber: Int,
        val method: EpisodeLinkShareMethod,
        val source: EpisodeLinkShareSource,
        val hasStartTime: Boolean,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_LINK_SHARED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episodeNumber,
                AnalyticsParams.SOURCE to source.analyticsValue,
                AnalyticsParams.TYPE to method.analyticsValue,
                AnalyticsParams.HAS_START_TIME to hasStartTime,
            ),
        )
    }

    data class OnSheetOpen(
        val sheet: EpisodePlayerSheet,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SHEET_OPENED,
            params = mapOf(AnalyticsParams.TYPE to sheet.key),
        )
    }

    // Why: the sheet being closed is only known from the state.
    data object OnSheetDismiss : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_SHEET_DISMISSED,
        )
    }

    data class OnSubtitlesToggle(
        override val isEnabled: Boolean,
    ) : EpisodePlayerSavedSwitchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SUBTITLES_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data class OnSpeakerNameToggle(
        override val isEnabled: Boolean,
    ) : EpisodePlayerSavedSwitchUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SPEAKER_NAME_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ENABLED to isEnabled),
        )
    }

    data class OnLanguageClick(
        val language: Language,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_LANGUAGE_CHANGED,
            params = mapOf(AnalyticsParams.LANGUAGE to language.toLocaleTag()),
        )
    }

    // Why: the slider sends this once the drag ends, so a drag counts as one change rather than one per step.
    data class OnSpeedChange(
        val speed: Float,
        val source: EpisodeSpeedChangeSource,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SPEED_CHANGED,
            params = mapOf(
                AnalyticsParams.SPEED to ListeningSpeed.toExactDouble(speed),
                AnalyticsParams.SOURCE to source.key,
            ),
        )
    }

    data class OnSleepTimerClick(
        val option: ListeningSleepTimerOption,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_SLEEP_TIMER_SET,
            params = mapOf(AnalyticsParams.OPTION to option.key),
        )
    }

    // Why: the next episode, and whether it is locked, are only known to the ViewModel; a locked one opens the paywall.
    data object OnNextEpisodeClick : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_PLAYER_NEXT_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
            ),
        )
    }

    // Why: the episode before this one, and whether it is locked, are only known to the ViewModel.
    data object OnPreviousEpisodeClick : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_PLAYER_PREVIOUS_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
            ),
        )
    }

    data object OnCountdownCancelClick : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_COUNTDOWN_CANCELLED,
            params = emptyMap(),
        )
    }

    // Why: the book and chapter are known only once the reference is read.
    data class OnReferenceClick(
        val reference: String,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PLAYER_REFERENCE_CLICKED,
        )
    }

    // Why: whether the player is on screen, which the root's mini player steps aside for; sent on each change.
    data class OnShownChange(
        val isShown: Boolean,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: audio plays on with the screen off or the app in the background, where no frame is drawn to follow it.
    data class OnVisibleChange(
        val isVisible: Boolean,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    /*
     * Why: the episode is the ViewModel's; only entering the system's window is tracked. isDismissed says the window
     * left because the person closed it rather than expanded it, which pauses the episode, as a closed video stops.
     */
    data class OnPictureInPictureChange(
        val isActive: Boolean,
        val isDismissed: Boolean,
    ) : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PIP_ENTERED,
        )
    }

    // Why: whether play/pause plays or pauses, and whether a next episode can play, are only known from the state.
    data class OnPictureInPictureControlClick(
        val control: EpisodePictureInPictureControl,
    ) : EpisodePlayerPlaybackUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_PIP_CONTROL_CLICKED,
        )
    }

    // Why: sent once the person closes the series' celebration, which only then is saved and counted as unlocked.
    data class OnSeriesCompletedShown(
        val episodeCount: Int,
    ) : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_COMPLETED,
        )
    }

    data object OnCloseClick : EpisodePlayerUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_PLAYER_CLOSED,
            params = emptyMap(),
        )
    }
}

private fun createControlAnalytics(control: String): EventAnalytics = EventAnalytics.Track.Automatic(
    name = AnalyticsEventNames.EPISODE_PLAYER_CONTROL_CLICKED,
    params = mapOf(AnalyticsParams.CONTROL to control),
)
