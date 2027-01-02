package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.episodes.domain.model.ActiveElementModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineElementModel
import com.quare.bibleplanner.core.utils.locale.toLanguageOrNull
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareMethod
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLinkShareSource
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTimelinePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel

internal class EpisodePlayerMapper {
    // Why: the state comes ten times a second with the same lists, which the shared mapper keeps too.
    private val transcript = LastMappedList<EpisodeTranscriptLineUiModel, TranscriptLineState> { line ->
        TranscriptLineState(
            number = line.number,
            speakerName = line.speakerName,
            startSeconds = line.start.inWholeMilliseconds / MILLIS_PER_SECOND,
            text = line.text,
        )
    }
    private val parts = LastMappedList<EpisodeTimelinePartUiModel, EpisodePartState> { part ->
        EpisodePartState(
            lineNumber = part.lineNumber,
            title = part.title,
            startSeconds = part.start.inWholeMilliseconds / MILLIS_PER_SECOND,
        )
    }
    private val episodes = LastMappedList(EpisodeRowUiModel::toState)

    fun mapState(state: EpisodePlayerUiState): EpisodePlayerState = EpisodePlayerState(
        stopped = (state as? EpisodePlayerUiState.Stopped)?.let { stopped ->
            StoppedEpisodeState(
                bookName = stopped.bookName,
                episodeNumber = stopped.episodeNumber,
                title = stopped.title,
            )
        },
        loaded = (state as? EpisodePlayerUiState.Loaded)?.let(::mapLoaded),
        isTheaterOn = state.isTheaterModeEnabled,
    )

    fun mapFrameOrNull(state: EpisodePlayerUiState): PlayerFrameState? =
        (state as? EpisodePlayerUiState.Loaded)?.let { loaded ->
            PlayerFrameState(
                positionSeconds = loaded.position.inWholeMilliseconds / MILLIS_PER_SECOND,
                scenes = loaded.frame?.scenes.orEmpty().map { active ->
                    StageSceneState(
                        key = "${active.scene.imageCacheKey}@${active.scene.fromSeconds}",
                        imageUrl = active.scene.imageUrl,
                        motion = active.scene.motion,
                        progress = active.progress,
                    )
                },
                elements = loaded.frame
                    ?.elements
                    .orEmpty()
                    .map(::mapElement),
                subtitle = loaded.subtitle?.let(::mapSubtitle),
                speakerName = loaded.speakerName,
                lineNumber = loaded.currentLineNumber,
                partIndex = loaded.currentTimelinePartIndex,
                sleepTimerSeconds = loaded.sleepTimer.remaining?.inWholeSeconds,
                shareLinkAtPosition = loaded.shareLinkAtPosition,
            )
        }

    fun mapAction(action: EpisodePlayerUiAction): EpisodeNotice = when (action) {
        is EpisodePlayerUiAction.ShowDownloadFailure -> EpisodeNotice.DownloadFailed(isStorageFull = action.isNoStorage)
    }

    // Why: null for what the state no longer allows: a link of an episode that stopped, or a language it doesn't have.
    fun mapEventOrNull(
        event: EpisodePlayerEvent,
        state: EpisodePlayerUiState,
    ): EpisodePlayerUiEvent? = when (event) {
        EpisodePlayerEvent.PlayPause -> EpisodePlayerUiEvent.OnPlayPauseClick

        EpisodePlayerEvent.SkipBackward -> EpisodePlayerUiEvent.OnSkipBackwardClick

        EpisodePlayerEvent.SkipForward -> EpisodePlayerUiEvent.OnSkipForwardClick

        is EpisodePlayerEvent.Seek -> EpisodePlayerUiEvent.OnSeek(event.positionSeconds)

        EpisodePlayerEvent.Retry -> EpisodePlayerUiEvent.OnRetryClick

        EpisodePlayerEvent.Replay -> EpisodePlayerUiEvent.OnReplayClick

        EpisodePlayerEvent.PreviousEpisode -> EpisodePlayerUiEvent.OnPreviousEpisodeClick

        EpisodePlayerEvent.NextEpisode -> EpisodePlayerUiEvent.OnNextEpisodeClick

        EpisodePlayerEvent.CancelCountdown -> EpisodePlayerUiEvent.OnCountdownCancelClick

        is EpisodePlayerEvent.OpenEpisode -> EpisodePlayerUiEvent.OnEpisodeRowClick(event.episodeNumber)

        is EpisodePlayerEvent.OpenLine -> EpisodePlayerUiEvent.OnTranscriptLineClick(event.lineNumber)

        is EpisodePlayerEvent.OpenPart -> EpisodePlayerUiEvent.OnTimelinePartClick(event.lineNumber)

        is EpisodePlayerEvent.OpenReference -> EpisodePlayerUiEvent.OnReferenceClick(event.reference)

        is EpisodePlayerEvent.SetAudioOnly -> EpisodePlayerUiEvent.OnAudioOnlyToggle(event.isOn)

        is EpisodePlayerEvent.SetTranscriptOpen ->
            if (event.isOn) EpisodePlayerUiEvent.OnTranscriptOpen else EpisodePlayerUiEvent.OnTranscriptClose

        is EpisodePlayerEvent.SetSubtitles -> EpisodePlayerUiEvent.OnSubtitlesToggle(event.isOn)

        is EpisodePlayerEvent.SetSpeakerNames -> EpisodePlayerUiEvent.OnSpeakerNameToggle(event.isOn)

        is EpisodePlayerEvent.SetAutoPlay -> EpisodePlayerUiEvent.OnAutoPlayNextToggle(event.isOn)

        is EpisodePlayerEvent.SetTheater -> EpisodePlayerUiEvent.OnTheaterModeToggle(event.isOn)

        is EpisodePlayerEvent.SelectLanguage -> event.locale.toLanguageOrNull()?.let(
            EpisodePlayerUiEvent::OnLanguageClick,
        )

        is EpisodePlayerEvent.SetSpeed -> EpisodePlayerUiEvent.OnSpeedChange(
            speed = event.speed,
            source = event.source,
        )

        is EpisodePlayerEvent.SetSleepTimer -> EpisodePlayerUiEvent.OnSleepTimerClick(event.option)

        is EpisodePlayerEvent.CastVote -> EpisodePlayerUiEvent.OnVoteClick(event.vote)

        is EpisodePlayerEvent.SetFinished -> EpisodePlayerUiEvent.OnFinishedToggle(
            episodeNumber = event.episodeNumber,
            isFinished = event.isFinished,
        )

        is EpisodePlayerEvent.Download -> EpisodePlayerUiEvent.OnDownloadClick(event.episodeNumber)

        is EpisodePlayerEvent.CancelDownload -> EpisodePlayerUiEvent.OnCancelDownloadClick(event.episodeNumber)

        is EpisodePlayerEvent.DeleteDownload -> EpisodePlayerUiEvent.OnDeleteDownloadClick(event.episodeNumber)

        is EpisodePlayerEvent.LinkCopied -> (state as? EpisodePlayerUiState.Loaded)?.let { loaded ->
            EpisodePlayerUiEvent.OnLinkShare(
                bookId = loaded.bookId,
                episodeNumber = loaded.episodeNumber,
                method = EpisodeLinkShareMethod.CLIPBOARD,
                source = EpisodeLinkShareSource.SHARE_BUTTON,
                hasStartTime = event.hasStartTime,
            )
        }

        is EpisodePlayerEvent.PressShortcut -> EpisodePlayerUiEvent.OnShortcutPress(
            shortcut = event.shortcut,
            isRepeat = event.isRepeat,
        )

        is EpisodePlayerEvent.PressPercent -> EpisodePlayerUiEvent.OnShortcutPercentPress(event.percent)

        EpisodePlayerEvent.OpenShortcutList -> EpisodePlayerUiEvent.OnSheetOpen(EpisodePlayerSheet.SHORTCUTS)

        EpisodePlayerEvent.DismissShortcutList -> EpisodePlayerUiEvent.OnSheetDismiss

        is EpisodePlayerEvent.Celebrated -> EpisodePlayerUiEvent.OnSeriesCompletedShown(event.episodeCount)

        is EpisodePlayerEvent.SetShown -> EpisodePlayerUiEvent.OnShownChange(event.isShown)

        is EpisodePlayerEvent.SetVisible -> EpisodePlayerUiEvent.OnVisibleChange(event.isVisible)

        EpisodePlayerEvent.Back -> EpisodePlayerUiEvent.OnCloseClick
    }

    private fun mapLoaded(state: EpisodePlayerUiState.Loaded): LoadedEpisodePlayerState = LoadedEpisodePlayerState(
        bookName = state.bookName,
        episodeNumber = state.episodeNumber,
        episodeCount = state.episodeCount,
        title = state.title,
        firstChapter = state.firstChapter,
        lastChapter = state.lastChapter,
        status = state.status,
        isOffline = state.failure == EpisodeFailureModel.NO_CONNECTION,
        hasPicture = state.frame != null,
        durationSeconds = state.duration.inWholeMilliseconds / MILLIS_PER_SECOND,
        isAudioOnly = state.isAudioOnly,
        isTranscriptOpen = state.isTranscriptOpen,
        transcript = transcript.getMapped(state.transcript),
        parts = parts.getMapped(state.timelineParts),
        episodes = episodes.getMapped(state.episodes),
        isFinished = state.isFinished,
        vote = state.vote,
        download = state.download.toStatus(),
        downloadPercent = state.download.toPercent(),
        shareLink = state.shareLink,
        hasPrevious = state.hasPreviousEpisode,
        next = state.nextEpisode?.let { next ->
            NextEpisodeState(
                number = next.number,
                title = next.title,
                isLocked = next.isLocked,
            )
        },
        countdownSeconds = state.countdownSeconds,
        celebratedCount = state.pendingCelebrationEpisodeCount,
        settings = PlayerSettingsState(
            areSubtitlesOn = state.isSubtitlesEnabled,
            areSpeakerNamesOn = state.isSpeakerNameShown,
            isAutoPlayOn = state.isAutoPlayNextEnabled,
            language = state.language.toLocaleTag(),
            languages = state.languages.map { language -> language.toLocaleTag() },
            speed = state.speed,
            speeds = state.speedControl.presets,
            sleepTimer = state.sleepTimer.selectedOption,
            sleepTimerOptions = state.sleepTimer.options,
        ),
        shortcuts = state.shortcuts.map { shortcut ->
            PlayerShortcutState(
                shortcut = shortcut.shortcut,
                keys = shortcut.keys,
                skippedSeconds = shortcut.shortcut.skippedSeconds,
            )
        },
        isShortcutListOpen = state.openSheet == EpisodePlayerSheet.SHORTCUTS,
    )

    private fun mapSubtitle(subtitle: EpisodeSubtitleUiModel): StageSubtitleState = StageSubtitleState(
        text = subtitle.text,
        speakerName = subtitle.speakerName,
    )

    private fun mapElement(active: ActiveElementModel): StageElementState {
        val empty = StageElementState(
            kind = StageElementKind.Title,
            kicker = null,
            text = null,
            reference = null,
            rows = emptyList(),
            highlightedColumns = emptyList(),
            items = emptyList(),
        )
        return when (val element = active.element) {
            is TimelineElementModel.Title -> empty.copy(
                kicker = element.kicker,
                text = element.title,
                reference = element.reference,
            )

            is TimelineElementModel.Quote -> empty.copy(
                kind = StageElementKind.Quote,
                text = element.text,
                reference = element.reference,
            )

            is TimelineElementModel.Grid -> empty.copy(
                kind = StageElementKind.Grid,
                rows = element.rows.take(active.visibleParts).map { row ->
                    StageRowState(
                        label = row.label,
                        cells = row.cells.map { cell ->
                            StageItemState(
                                text = cell.text,
                                caption = cell.kicker,
                            )
                        },
                    )
                },
                highlightedColumns = active.highlightedColumns.sorted(),
            )

            is TimelineElementModel.ItemList -> empty.copy(
                kind = StageElementKind.List,
                text = element.heading,
                items = element.items.take(active.visibleParts).map { item ->
                    StageItemState(
                        text = item.text,
                        caption = item.caption,
                    )
                },
            )

            is TimelineElementModel.EndCard -> empty.copy(
                kind = StageElementKind.EndCard,
                text = element.title,
                kicker = element.subtitle,
            )
        }
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1000.0
    }
}
