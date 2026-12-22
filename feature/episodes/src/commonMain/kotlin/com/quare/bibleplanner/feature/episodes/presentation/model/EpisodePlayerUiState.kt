package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlin.time.Duration

sealed interface EpisodePlayerUiState {
    /*
     * Why: the video over the full width where the player has two columns; one column ignores it. Every state has it, so
     * the page opens in its layout rather than change it once the episode loads.
     */
    val isTheaterModeEnabled: Boolean

    data class Loading(
        override val isTheaterModeEnabled: Boolean,
    ) : EpisodePlayerUiState

    /*
     * Why: the episode no longer plays (stopped from the notification, an account change, a paywall the person left)
     * or its series couldn't load, so the screen offers to play it again instead of waiting forever. title is null
     * until the series loads.
     */
    data class Stopped(
        val bookName: String,
        val episodeNumber: Int,
        val title: String?,
        override val isTheaterModeEnabled: Boolean,
    ) : EpisodePlayerUiState

    /*
     * Why: frame is null until the episode's files load, episodeCount and finishedCount until the series does, and
     * episodes is empty until then; countdownSeconds counts down to the next episode once this one ends, and is null
     * when none plays on by itself (none, locked, cancelled, or autoplay off). speakerName is the
     * corner's speaker indicator, null while isSpeakerNameShown is off. isFinished and download are the episode on
     * screen's, as its row in episodes shows them. shareLink is the episode's link in the app's language, and
     * shareLinkAtPosition the same link starting at the position, null at the episode's start and once it ended.
     */
    data class Loaded(
        val bookId: BookId,
        val bookName: String,
        val episodeNumber: Int,
        val episodeCount: Int?,
        val finishedCount: Int?,
        val title: String,
        val firstChapter: Int?,
        val lastChapter: Int?,
        val status: EpisodePlayerStatus,
        val failure: EpisodeFailureModel?,
        val position: Duration,
        val duration: Duration,
        val isAudioOnly: Boolean,
        val isTranscriptOpen: Boolean,
        val frame: TimelineFrameModel?,
        val subtitle: EpisodeSubtitleUiModel?,
        val speakerName: String?,
        val transcript: List<EpisodeTranscriptLineUiModel>,
        val currentLineNumber: Int?,
        // Why: the episode's named parts, empty when its file names none; the current one is null before the first starts.
        val timelineParts: List<EpisodeTimelinePartUiModel>,
        val currentTimelinePartIndex: Int?,
        val isSubtitlesEnabled: Boolean,
        val isSpeakerNameShown: Boolean,
        val isAutoPlayNextEnabled: Boolean,
        override val isTheaterModeEnabled: Boolean,
        val language: Language,
        val languages: List<Language>,
        val speed: Float,
        val speedControl: EpisodeSpeedControlUiModel,
        val sleepTimer: EpisodeSleepTimerUiModel,
        val openSheet: EpisodePlayerSheet?,
        val nextEpisode: EpisodeNextUiModel?,
        // Why: the stage's previous button greys out on the series' first episode, as a playlist's does.
        val hasPreviousEpisode: Boolean,
        val episodes: List<EpisodeRowUiModel>,
        val isFinished: Boolean,
        // Why: the person's thumbs up or down on the episode on screen; null with none, signed out, or not known yet.
        val vote: EpisodeVoteModel?,
        val download: EpisodeRowDownload,
        val countdownSeconds: Int?,
        val shareLink: String,
        val shareLinkAtPosition: String?,
        // Why: the episode count to celebrate once this episode completed the series, until the person closes it.
        val pendingCelebrationEpisodeCount: Int?,
        // Why: every shortcut with its keys; each platform offers and lists the ones it can do in the layout on screen.
        val shortcuts: List<EpisodePlayerShortcutUiModel>,
        // Why: the key being changed in the shortcuts' list, null while none is.
        val shortcutEdit: EpisodePlayerShortcutEditUiModel?,
    ) : EpisodePlayerUiState {
        val isAnyShortcutChanged: Boolean
            get() = shortcuts.any(EpisodePlayerShortcutUiModel::isChanged)
    }
}
