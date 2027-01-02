package com.quare.bibleplanner.windows.bridge.screen.episodes

import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.episodes.domain.model.ActiveSceneModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.model.SceneMotionModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelineSceneModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiAction
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTimelinePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class EpisodePlayerStateMapperTest {
    private val mapper = EpisodePlayerMapper()
    private val loaded = createLoadedPlayerState()

    @Test
    fun `GIVEN a loading player WHEN mapping its state THEN is neither stopped nor loaded`() {
        // Given
        val state = EpisodePlayerUiState.Loading(isTheaterModeEnabled = false)

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            EpisodePlayerState(
                stopped = null,
                loaded = null,
                isTheaterOn = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN stopped episodes with and without a title WHEN mapping their state THEN each is only stopped`() {
        // Given
        val titles = listOf("The flood", null)
        val states = titles.map { title ->
            EpisodePlayerUiState.Stopped(
                bookName = "Genesis",
                episodeNumber = 3,
                title = title,
                isTheaterModeEnabled = false,
            )
        }

        // When
        val mapped = states.map(mapper::mapState)

        // Then
        assertEquals(
            titles.map { title ->
                EpisodePlayerState(
                    stopped = StoppedEpisodeState(
                        bookName = "Genesis",
                        episodeNumber = 3,
                        title = title,
                    ),
                    loaded = null,
                    isTheaterOn = false,
                )
            },
            mapped,
        )
    }

    @Test
    fun `GIVEN the theater on and off in every state WHEN mapping THEN each says whether it is on`() {
        // Given
        val states = listOf(true, false).flatMap { isOn ->
            listOf(
                EpisodePlayerUiState.Loading(isTheaterModeEnabled = isOn),
                EpisodePlayerUiState.Stopped(
                    bookName = "Genesis",
                    episodeNumber = 3,
                    title = null,
                    isTheaterModeEnabled = isOn,
                ),
                loaded.copy(isTheaterModeEnabled = isOn),
            )
        }

        // When
        val mapped = states.map { state -> mapper.mapState(state).isTheaterOn }

        // Then
        assertEquals(listOf(true, true, true, false, false, false), mapped)
    }

    @Test
    fun `GIVEN a loaded episode with everything WHEN mapping its state THEN keeps what the page shows`() {
        // Given
        val state = loaded.copy(
            episodeCount = 16,
            firstChapter = 3,
            lastChapter = 5,
            status = EpisodePlayerStatus.ENDED,
            duration = 900_500.milliseconds,
            isAudioOnly = true,
            isTranscriptOpen = true,
            frame = emptyFrame,
            transcript = listOf(
                EpisodeTranscriptLineUiModel(
                    number = 7,
                    speakerId = "ana",
                    speakerName = "Ana",
                    start = 12_500.milliseconds,
                    text = "A line",
                ),
            ),
            timelineParts = listOf(
                EpisodeTimelinePartUiModel(
                    lineNumber = 8,
                    title = "The garden",
                    start = 13_250.milliseconds,
                ),
            ),
            isSubtitlesEnabled = true,
            isSpeakerNameShown = false,
            isAutoPlayNextEnabled = true,
            language = Language.PORTUGUESE_BRAZIL,
            languages = listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL, Language.SPANISH),
            speed = 1.25f,
            speedControl = loaded.speedControl.copy(presets = listOf(1f, 1.25f)),
            sleepTimer = EpisodeSleepTimerUiModel(
                selectedOption = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                options = listOf(ListeningSleepTimerOption.OFF, ListeningSleepTimerOption.FIFTEEN_MINUTES),
                remaining = 10.minutes,
            ),
            nextEpisode = EpisodeNextUiModel(
                number = 3,
                title = "The flood",
                firstChapter = 6,
                lastChapter = 9,
                durationMinutes = 20,
                isLocked = true,
            ),
            hasPreviousEpisode = true,
            episodes = listOf(
                EpisodeRowUiModel(
                    number = 2,
                    title = "The fall",
                    thumbnailUrl = "https://example.com/2.webp",
                    firstChapter = 3,
                    lastChapter = 5,
                    durationMinutes = 15,
                    progressPercent = 60,
                    isFinished = false,
                    isLocked = false,
                    playback = EpisodeRowPlayback.PLAYING,
                    download = EpisodeRowDownload.Downloading(percent = 30),
                ),
            ),
            isFinished = true,
            vote = EpisodeVoteModel.LIKE,
            download = EpisodeRowDownload.Downloading(percent = 30),
            countdownSeconds = 5,
            pendingCelebrationEpisodeCount = 16,
            shortcuts = listOf(
                EpisodePlayerShortcutUiModel(
                    shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
                    keys = listOf("space", "p"),
                ),
                EpisodePlayerShortcutUiModel(
                    shortcut = EpisodePlayerShortcut.SKIP_FORWARD,
                    keys = listOf("l"),
                ),
            ),
            openSheet = EpisodePlayerSheet.SHORTCUTS,
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            EpisodePlayerState(
                stopped = null,
                loaded = LoadedEpisodePlayerState(
                    bookName = "Genesis",
                    episodeNumber = 2,
                    episodeCount = 16,
                    title = "The fall",
                    firstChapter = 3,
                    lastChapter = 5,
                    status = EpisodePlayerStatus.ENDED,
                    isOffline = false,
                    hasPicture = true,
                    durationSeconds = 900.5,
                    isAudioOnly = true,
                    isTranscriptOpen = true,
                    transcript = listOf(
                        TranscriptLineState(
                            number = 7,
                            speakerName = "Ana",
                            startSeconds = 12.5,
                            text = "A line",
                        ),
                    ),
                    parts = listOf(
                        EpisodePartState(
                            lineNumber = 8,
                            title = "The garden",
                            startSeconds = 13.25,
                        ),
                    ),
                    episodes = listOf(
                        EpisodeState(
                            number = 2,
                            title = "The fall",
                            imageUrl = "https://example.com/2.webp",
                            firstChapter = 3,
                            lastChapter = 5,
                            minutes = 15,
                            percent = 60,
                            isFinished = false,
                            isLocked = false,
                            playback = EpisodeRowPlayback.PLAYING,
                            download = EpisodeDownloadStatus.Downloading,
                            downloadPercent = 30,
                        ),
                    ),
                    isFinished = true,
                    vote = EpisodeVoteModel.LIKE,
                    download = EpisodeDownloadStatus.Downloading,
                    downloadPercent = 30,
                    shareLink = "https://example.com/e/gen/2",
                    hasPrevious = true,
                    next = NextEpisodeState(
                        number = 3,
                        title = "The flood",
                        isLocked = true,
                    ),
                    countdownSeconds = 5,
                    celebratedCount = 16,
                    settings = PlayerSettingsState(
                        areSubtitlesOn = true,
                        areSpeakerNamesOn = false,
                        isAutoPlayOn = true,
                        language = "pt-BR",
                        languages = listOf("en", "pt-BR", "es"),
                        speed = 1.25f,
                        speeds = listOf(1f, 1.25f),
                        sleepTimer = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                        sleepTimerOptions = listOf(
                            ListeningSleepTimerOption.OFF,
                            ListeningSleepTimerOption.FIFTEEN_MINUTES,
                        ),
                    ),
                    shortcuts = listOf(
                        PlayerShortcutState(
                            shortcut = EpisodePlayerShortcut.PLAY_PAUSE,
                            keys = listOf("space", "p"),
                            skippedSeconds = null,
                        ),
                        PlayerShortcutState(
                            shortcut = EpisodePlayerShortcut.SKIP_FORWARD,
                            keys = listOf("l"),
                            skippedSeconds = 10,
                        ),
                    ),
                    isShortcutListOpen = true,
                ),
                isTheaterOn = false,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN an episode whose files and series did not load WHEN mapping its state THEN has nothing of them`() {
        // Given
        val state = loaded

        // When
        val mapped = mapper.mapState(state).loaded

        // Then
        assertEquals(false, mapped?.hasPicture)
        assertEquals(emptyList(), mapped?.episodes)
        assertNull(mapped?.episodeCount)
        assertNull(mapped?.next)
        assertNull(mapped?.countdownSeconds)
        assertNull(mapped?.celebratedCount)
        assertNull(mapped?.vote)
    }

    @Test
    fun `GIVEN every failure and none WHEN mapping their state THEN only no connection is offline`() {
        // Given
        val failures = EpisodeFailureModel.entries + null
        val states = failures.map { failure -> loaded.copy(failure = failure) }

        // When
        val offline = failures.zip(states.map { state -> mapper.mapState(state).loaded?.isOffline })

        // Then
        assertEquals(
            failures.map { failure -> failure to (failure == EpisodeFailureModel.NO_CONNECTION) },
            offline,
        )
    }

    @Test
    fun `GIVEN every sheet and none WHEN mapping their state THEN the list of shortcuts is open only on its own`() {
        // Given
        val sheets = EpisodePlayerSheet.entries + null
        val states = sheets.map { sheet -> loaded.copy(openSheet = sheet) }

        // When
        val open = sheets.zip(states.map { state -> mapper.mapState(state).loaded?.isShortcutListOpen })

        // Then
        assertEquals(sheets.map { sheet -> sheet to (sheet == EpisodePlayerSheet.SHORTCUTS) }, open)
    }

    @Test
    fun `GIVEN every download WHEN mapping its state THEN has its status and a percent only while downloading`() {
        // Given
        val states = listOf(
            EpisodeRowDownload.Hidden,
            EpisodeRowDownload.NotDownloaded,
            EpisodeRowDownload.Downloading(percent = 30),
            EpisodeRowDownload.Downloaded,
        ).map { download -> loaded.copy(download = download) }

        // When
        val downloads = states
            .mapNotNull { state -> mapper.mapState(state).loaded }
            .map { mapped -> mapped.download to mapped.downloadPercent }

        // Then
        assertEquals(
            listOf(
                EpisodeDownloadStatus.Unavailable to 0,
                EpisodeDownloadStatus.None to 0,
                EpisodeDownloadStatus.Downloading to 30,
                EpisodeDownloadStatus.Downloaded to 0,
            ),
            downloads,
        )
    }

    @Test
    fun `GIVEN an episode that only moved on WHEN mapping its state THEN it is the same as before`() {
        // Given
        val sleepTimer = loaded.sleepTimer.copy(selectedOption = ListeningSleepTimerOption.FIFTEEN_MINUTES)
        val before = loaded.copy(
            frame = emptyFrame,
            sleepTimer = sleepTimer.copy(remaining = 15.minutes),
        )
        val after = before.copy(
            position = 12.seconds,
            frame = emptyFrame.copy(
                scenes = listOf(
                    ActiveSceneModel(
                        scene = TimelineSceneModel(
                            imageUrl = "https://example.com/a.webp?grant=1",
                            imageCacheKey = "a.webp",
                            motion = SceneMotionModel.PAN,
                            fromSeconds = 10.0,
                            toSeconds = 20.0,
                        ),
                        progress = 0.2,
                    ),
                ),
                speakerId = "ana",
                lineNumber = 7,
            ),
            subtitle = EpisodeSubtitleUiModel(
                text = "A line",
                speakerName = "Ana",
            ),
            speakerName = "Ana",
            currentLineNumber = 7,
            currentTimelinePartIndex = 1,
            sleepTimer = sleepTimer.copy(remaining = 14.minutes),
            shareLinkAtPosition = "https://example.com/e/gen/2?t=12",
        )

        // When
        val states = listOf(before, after).map(mapper::mapState)

        // Then
        assertEquals(states.first(), states.last())
    }

    @Test
    fun `GIVEN failed downloads WHEN mapping the action THEN says if the storage is full`() {
        // Given
        val actions = listOf(true, false).map(EpisodePlayerUiAction::ShowDownloadFailure)

        // When
        val notices = actions.map(mapper::mapAction)

        // Then
        assertEquals(
            listOf<EpisodeNotice>(
                EpisodeNotice.DownloadFailed(isStorageFull = true),
                EpisodeNotice.DownloadFailed(isStorageFull = false),
            ),
            notices,
        )
    }
}
