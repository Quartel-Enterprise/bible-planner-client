package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedChangeSource
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface EpisodePlayerEvent {
    @Serializable
    @SerialName("playPause")
    data object PlayPause : EpisodePlayerEvent

    @Serializable
    @SerialName("skipBackward")
    data object SkipBackward : EpisodePlayerEvent

    @Serializable
    @SerialName("skipForward")
    data object SkipForward : EpisodePlayerEvent

    @Serializable
    @SerialName("seek")
    data class Seek(
        val positionSeconds: Double,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("retry")
    data object Retry : EpisodePlayerEvent

    @Serializable
    @SerialName("replay")
    data object Replay : EpisodePlayerEvent

    @Serializable
    @SerialName("previousEpisode")
    data object PreviousEpisode : EpisodePlayerEvent

    @Serializable
    @SerialName("nextEpisode")
    data object NextEpisode : EpisodePlayerEvent

    @Serializable
    @SerialName("cancelCountdown")
    data object CancelCountdown : EpisodePlayerEvent

    @Serializable
    @SerialName("openEpisode")
    data class OpenEpisode(
        val episodeNumber: Int,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("openLine")
    data class OpenLine(
        val lineNumber: Int,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("openPart")
    data class OpenPart(
        val lineNumber: Int,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("openReference")
    data class OpenReference(
        val reference: String,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setAudioOnly")
    data class SetAudioOnly(
        val isOn: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setTranscriptOpen")
    data class SetTranscriptOpen(
        val isOn: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setSubtitles")
    data class SetSubtitles(
        val isOn: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setSpeakerNames")
    data class SetSpeakerNames(
        val isOn: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setAutoPlay")
    data class SetAutoPlay(
        val isOn: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setTheater")
    data class SetTheater(
        val isOn: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("selectLanguage")
    data class SelectLanguage(
        val locale: String,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setSpeed")
    data class SetSpeed(
        val speed: Float,
        val source: EpisodeSpeedChangeSource,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setSleepTimer")
    data class SetSleepTimer(
        val option: ListeningSleepTimerOption,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("vote")
    data class CastVote(
        val vote: EpisodeVoteModel,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("setFinished")
    data class SetFinished(
        val episodeNumber: Int,
        val isFinished: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("download")
    data class Download(
        val episodeNumber: Int,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("cancelDownload")
    data class CancelDownload(
        val episodeNumber: Int,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("deleteDownload")
    data class DeleteDownload(
        val episodeNumber: Int,
    ) : EpisodePlayerEvent

    // Why: the app copied the link itself, so this only reports it.
    @Serializable
    @SerialName("linkCopied")
    data class LinkCopied(
        val hasStartTime: Boolean,
    ) : EpisodePlayerEvent

    // Why: a held key repeats, which only some of the shortcuts take.
    @Serializable
    @SerialName("pressShortcut")
    data class PressShortcut(
        val shortcut: EpisodePlayerShortcut,
        val isRepeat: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("pressPercent")
    data class PressPercent(
        val percent: Int,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("openShortcutList")
    data object OpenShortcutList : EpisodePlayerEvent

    @Serializable
    @SerialName("dismissShortcutList")
    data object DismissShortcutList : EpisodePlayerEvent

    @Serializable
    @SerialName("celebrated")
    data class Celebrated(
        val episodeCount: Int,
    ) : EpisodePlayerEvent

    // Why: whether the page is in view, not covered by another one; the bar under the pages steps aside for it.
    @Serializable
    @SerialName("setShown")
    data class SetShown(
        val isShown: Boolean,
    ) : EpisodePlayerEvent

    // Why: false while the window is minimized, where nothing is drawn to follow the episode.
    @Serializable
    @SerialName("setVisible")
    data class SetVisible(
        val isVisible: Boolean,
    ) : EpisodePlayerEvent

    @Serializable
    @SerialName("back")
    data object Back : EpisodePlayerEvent
}
