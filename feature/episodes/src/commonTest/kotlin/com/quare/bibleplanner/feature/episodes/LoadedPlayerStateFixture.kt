package com.quare.bibleplanner.feature.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedControlUiModel
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

internal fun loadedPlayerState(): EpisodePlayerUiState.Loaded = EpisodePlayerUiState.Loaded(
    bookId = BookId.EXO,
    bookName = "Exodus",
    episodeNumber = 3,
    episodeCount = 10,
    finishedCount = 0,
    title = "Episode 3",
    firstChapter = 1,
    lastChapter = 4,
    status = EpisodePlayerStatus.PLAYING,
    failure = null,
    position = Duration.ZERO,
    duration = ENGLISH_DURATION_SECONDS.seconds,
    isAudioOnly = false,
    isTranscriptOpen = false,
    frame = null,
    subtitle = null,
    speakerName = null,
    transcript = emptyList(),
    currentLineNumber = null,
    timelineParts = emptyList(),
    currentTimelinePartIndex = null,
    isSubtitlesEnabled = true,
    isSpeakerNameShown = false,
    isAutoPlayNextEnabled = true,
    isTheaterModeEnabled = false,
    language = Language.PORTUGUESE_BRAZIL,
    languages = listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL),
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
    hasPreviousEpisode = true,
    episodes = emptyList(),
    isFinished = false,
    vote = null,
    download = EpisodeRowDownload.Hidden,
    countdownSeconds = null,
    shareLink = "https://www.bibleplanner.app/e/exo/3",
    shareLinkAtPosition = null,
    pendingCelebrationEpisodeCount = null,
    shortcuts = emptyList(),
    shortcutEdit = null,
)
