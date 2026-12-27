package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.TimelineFrameModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedControlUiModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes

internal val emptyFrame = TimelineFrameModel(
    scenes = emptyList(),
    elements = emptyList(),
    cue = null,
    speakerId = null,
    lineNumber = null,
)

internal fun createLoadedPlayerState(): EpisodePlayerUiState.Loaded = EpisodePlayerUiState.Loaded(
    bookId = BookId.GEN,
    bookName = "Genesis",
    episodeNumber = 2,
    episodeCount = null,
    finishedCount = null,
    title = "The fall",
    firstChapter = null,
    lastChapter = null,
    status = EpisodePlayerStatus.PLAYING,
    failure = null,
    position = Duration.ZERO,
    duration = 15.minutes,
    isAudioOnly = false,
    isTranscriptOpen = false,
    frame = null,
    subtitle = null,
    speakerName = null,
    transcript = emptyList(),
    currentLineNumber = null,
    timelineParts = emptyList(),
    currentTimelinePartIndex = null,
    isSubtitlesEnabled = false,
    isSpeakerNameShown = false,
    isAutoPlayNextEnabled = false,
    isTheaterModeEnabled = false,
    language = Language.ENGLISH,
    languages = listOf(Language.ENGLISH),
    speed = 1f,
    speedControl = EpisodeSpeedControlUiModel(
        presets = listOf(1f),
        min = 0.25f,
        max = 2f,
        step = 0.05f,
        slower = 0.95f,
        faster = 1.05f,
    ),
    sleepTimer = EpisodeSleepTimerUiModel(
        selectedOption = ListeningSleepTimerOption.OFF,
        options = ListeningSleepTimerOption.entries,
        remaining = null,
    ),
    openSheet = null,
    nextEpisode = null,
    hasPreviousEpisode = false,
    episodes = emptyList(),
    isFinished = false,
    vote = null,
    download = EpisodeRowDownload.NotDownloaded,
    countdownSeconds = null,
    shareLink = "https://example.com/e/gen/2",
    shareLinkAtPosition = null,
    pendingCelebrationEpisodeCount = null,
    shortcuts = emptyList(),
    shortcutEdit = null,
)
