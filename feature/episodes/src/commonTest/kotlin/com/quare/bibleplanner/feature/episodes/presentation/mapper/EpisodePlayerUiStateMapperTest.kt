package com.quare.bibleplanner.feature.episodes.presentation.mapper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadKeyModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeDownloadsModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeMediaModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeVoteModel
import com.quare.bibleplanner.core.episodes.domain.model.TimelinePartModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.SeriesProgressSummarizer
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.testing.ENGLISH_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.PORTUGUESE_DURATION_SECONDS
import com.quare.bibleplanner.core.episodes.testing.cue
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import com.quare.bibleplanner.core.episodes.testing.line
import com.quare.bibleplanner.core.episodes.testing.media
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.timeline
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.episodes.domain.model.BookSeriesModel
import com.quare.bibleplanner.feature.episodes.presentation.helper.EpisodeShareLinkBuilder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeLocaleModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeNextUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerInputModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerLocalStateModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerSheet
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcut
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutEditUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutRefusal
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerShortcutUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowDownload
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowPlayback
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeRowUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSleepTimerUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSpeedControlUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeSubtitleUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTimelinePartUiModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeTranscriptLineUiModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

internal class EpisodePlayerUiStateMapperTest {
    private val resolver = TimelineResolver()
    private val speedOptions = listOf(0.75f, 1f, 1.25f, 1.5f, 1.75f, 2f)
    private val stageTimeline = timeline(
        lines = listOf(
            line(
                number = 1,
                speakerId = "guide",
                startSeconds = 0.0,
                endSeconds = 4.0,
            ),
            line(
                number = 2,
                speakerId = "curious",
                startSeconds = 5.0,
                endSeconds = 9.0,
            ),
            line(
                number = 3,
                speakerId = "narrator",
                startSeconds = 10.0,
                endSeconds = 14.0,
            ),
        ),
        cues = listOf(
            cue(
                startSeconds = 0.0,
                endSeconds = 4.0,
                speakerId = "guide",
            ),
            cue(
                startSeconds = 5.0,
                endSeconds = 9.0,
                speakerId = "curious",
            ),
            cue(
                startSeconds = 10.0,
                endSeconds = 14.0,
                speakerId = null,
            ),
        ),
    )
    private val partedTimeline = stageTimeline.copy(
        parts = listOf(
            TimelinePartModel(
                title = "The call",
                lineNumber = 2,
                startSeconds = 5.0,
            ),
            TimelinePartModel(
                title = "The promise",
                lineNumber = 3,
                startSeconds = 10.0,
            ),
        ),
    )
    private val genesisInput = input(isPro = false)
    private lateinit var mapper: EpisodePlayerUiStateMapper

    @BeforeTest
    fun setUp() {
        mapper = EpisodePlayerUiStateMapper(
            timelineResolver = resolver,
            languagePicker = EpisodeLanguagePicker(),
            rowMapper = EpisodeRowMapper(EpisodeLanguagePicker()),
            progressSummarizer = SeriesProgressSummarizer(),
            shareLinkBuilder = EpisodeShareLinkBuilder { bookId -> bookId.name.lowercase() },
        )
    }

    @Test
    fun `GIVEN nothing in the player WHEN mapping THEN shows Loading`() {
        // Given
        val playback = playback(session = null)

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
    }

    @Test
    fun `GIVEN the playback checked WHEN nothing is in the player THEN offers to play the episode again`() {
        // Given
        val playback = playback(session = null)

        // When
        val state = map(
            playback = playback,
            local = local(hasCheckedPlayback = true),
        )

        // Then
        assertEquals(
            EpisodePlayerUiState.Stopped(
                bookName = "Genesis",
                episodeNumber = 1,
                title = "Episode 1",
                isTheaterModeEnabled = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN theater mode on WHEN the episode loads THEN Loading has it on`() {
        // Given
        val local = local(isTheaterModeEnabled = true)

        // When
        val state = map(
            playback = playback(session = null),
            local = local,
        )

        // Then
        assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = true), state)
    }

    @Test
    fun `GIVEN theater mode on WHEN the episode is stopped THEN Stopped has it on`() {
        // Given
        val local = local(
            hasCheckedPlayback = true,
            isTheaterModeEnabled = true,
        )

        // When
        val state = map(
            playback = playback(session = null),
            local = local,
        )

        // Then
        val stopped = assertIs<EpisodePlayerUiState.Stopped>(state)
        assertTrue(stopped.isTheaterModeEnabled)
    }

    @Test
    fun `GIVEN the playback checked WHEN another episode of the book is in the player THEN shows it stopped`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 3,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(
            playback = playback,
            local = local(hasCheckedPlayback = true),
        )

        // Then
        assertIs<EpisodePlayerUiState.Stopped>(state)
    }

    @Test
    fun `GIVEN the series failed WHEN nothing is in the player THEN offers to play the episode without a title`() {
        // Given
        val playback = playback(session = null)

        // When
        val state = map(
            playback = playback,
            input = input(
                isPro = false,
                bookSeries = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE),
            ),
        )

        // Then
        assertEquals(
            EpisodePlayerUiState.Stopped(
                bookName = "Genesis",
                episodeNumber = 1,
                title = null,
                isTheaterModeEnabled = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN the playback not checked and no input WHEN nothing is in the player THEN shows Loading`() {
        // Given
        val playback = playback(session = null)

        // When
        val state = map(
            playback = playback,
            input = null,
            local = local(hasCheckedPlayback = true),
        )

        // Then
        assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
    }

    @Test
    fun `GIVEN an episode of another book in the player WHEN mapping THEN shows Loading`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.EXO,
                episode = 1,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
    }

    @Test
    fun `GIVEN another episode of the book in the player WHEN mapping THEN shows Loading`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 2,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(EpisodePlayerUiState.Loading(isTheaterModeEnabled = false), state)
    }

    @Test
    fun `GIVEN the series not loaded WHEN mapping THEN shows the session without series details`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 1,
                status = EpisodePlaybackStatusModel.PAUSED,
            ),
        )

        // When
        val state = map(
            playback = playback,
            position = 42.seconds,
            input = null,
        )

        // Then
        assertEquals(
            EpisodePlayerUiState.Loaded(
                bookId = BookId.GEN,
                bookName = BookId.GEN.name,
                episodeNumber = 1,
                episodeCount = null,
                finishedCount = null,
                title = "Episode 1",
                firstChapter = null,
                lastChapter = null,
                status = EpisodePlayerStatus.PAUSED,
                failure = null,
                position = 42.seconds,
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
                language = Language.ENGLISH,
                languages = listOf(Language.ENGLISH),
                speed = 1f,
                speedControl = EpisodeSpeedControlUiModel(
                    presets = speedOptions,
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
                download = EpisodeRowDownload.Hidden,
                countdownSeconds = null,
                shareLink = "https://www.bibleplanner.app/e/gen/1?lang=en",
                shareLinkAtPosition = "https://www.bibleplanner.app/e/gen/1?t=42&lang=en",
                pendingCelebrationEpisodeCount = null,
                shortcuts = EpisodePlayerShortcut.entries.map { shortcut ->
                    EpisodePlayerShortcutUiModel(
                        shortcut = shortcut,
                        keys = shortcut.defaultKeys,
                    )
                },
                shortcutEdit = null,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN chosen keys and a key being changed WHEN mapping THEN the loaded state carries both`() {
        // Given
        val shortcuts = listOf(
            EpisodePlayerShortcutUiModel(
                shortcut = EpisodePlayerShortcut.FULL_SCREEN,
                keys = listOf("x"),
            ),
        )
        val shortcutEdit = EpisodePlayerShortcutEditUiModel(
            shortcut = EpisodePlayerShortcut.FULL_SCREEN,
            key = "x",
            refusal = EpisodePlayerShortcutRefusal.Unsupported,
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            local = local().copy(
                shortcuts = shortcuts,
                shortcutEdit = shortcutEdit,
            ),
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(shortcuts, loaded.shortcuts)
        assertEquals(shortcutEdit, loaded.shortcutEdit)
    }

    @Test
    fun `GIVEN a dislike on the episode WHEN mapping THEN shows the dislike`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(
            playback = playback,
            vote = EpisodeVoteModel.DISLIKE,
        )

        // Then
        assertEquals(EpisodeVoteModel.DISLIKE, assertIs<EpisodePlayerUiState.Loaded>(state).vote)
    }

    @Test
    fun `GIVEN the series loaded WHEN mapping THEN shows the episode count and the chapter range`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(playback = playback)

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(3, loaded.episodeCount)
        assertEquals(1, loaded.firstChapter)
        assertEquals(3, loaded.lastChapter)
    }

    @Test
    fun `GIVEN the series loaded WHEN mapping THEN lists the recorded languages in the app order`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(
            listOf(Language.ENGLISH, Language.PORTUGUESE_BRAZIL, Language.SPANISH),
            assertIs<EpisodePlayerUiState.Loaded>(state).languages,
        )
    }

    @Test
    fun `GIVEN the session in another language WHEN mapping THEN the current language is the one of the session`() {
        // Given
        val playback = playback(session = genesisSession(language = Language.SPANISH))

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(Language.SPANISH, assertIs<EpisodePlayerUiState.Loaded>(state).language)
    }

    @Test
    fun `GIVEN every session status WHEN mapping THEN shows the matching player status`() {
        // Given
        val statuses = EpisodePlaybackStatusModel.entries

        // When
        val playerStatuses = statuses.associateWith { status ->
            (map(playback = playback(session = genesisSession(status = status))) as EpisodePlayerUiState.Loaded).status
        }

        // Then
        assertEquals(
            mapOf(
                EpisodePlaybackStatusModel.PREPARING to EpisodePlayerStatus.LOADING,
                EpisodePlaybackStatusModel.PLAYING to EpisodePlayerStatus.PLAYING,
                EpisodePlaybackStatusModel.PAUSED to EpisodePlayerStatus.PAUSED,
                EpisodePlaybackStatusModel.INTERRUPTED to EpisodePlayerStatus.PAUSED,
                EpisodePlaybackStatusModel.FINISHED to EpisodePlayerStatus.ENDED,
                EpisodePlaybackStatusModel.UNAVAILABLE to EpisodePlayerStatus.FAILED,
            ),
            playerStatuses,
        )
    }

    @Test
    fun `GIVEN an ended episode WHEN mapping THEN offers no link at its position`() {
        // Given
        val playback = playback(session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED))

        // When
        val state = map(
            playback = playback,
            position = 42.seconds,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals("https://www.bibleplanner.app/e/gen/1?lang=en", loaded.shareLink)
        assertNull(loaded.shareLinkAtPosition)
    }

    @Test
    fun `GIVEN a failed session WHEN mapping THEN shows its failure`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 1,
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = EpisodeFailureModel.NO_CONNECTION,
            ),
        )

        // When
        val state = map(playback = playback)

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(EpisodePlayerStatus.FAILED, loaded.status)
        assertEquals(EpisodeFailureModel.NO_CONNECTION, loaded.failure)
    }

    @Test
    fun `GIVEN a speed set in the player WHEN mapping THEN shows it with the presets and its neighbour steps`() {
        // Given
        val playback = playback(
            session = genesisSession(),
            speed = 1.5f,
        )

        // When
        val state = map(playback = playback)

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(1.5f, loaded.speed)
        assertEquals(speedOptions, loaded.speedControl.presets)
        assertEquals(1.45f, loaded.speedControl.slower)
        assertEquals(1.55f, loaded.speedControl.faster)
    }

    @Test
    fun `GIVEN a speed set in the player WHEN mapping THEN the control spans 0_25x to 2x in steps of 0_05`() {
        // Given
        val playback = playback(
            session = genesisSession(),
            speed = 1.5f,
        )

        // When
        val state = map(playback = playback)

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(0.25f, loaded.speedControl.min)
        assertEquals(2f, loaded.speedControl.max)
        assertEquals(0.05f, loaded.speedControl.step)
    }

    @Test
    fun `GIVEN the slowest speed WHEN mapping THEN offers no slower step and the next faster one`() {
        // Given
        val playback = playback(
            session = genesisSession(),
            speed = 0.25f,
        )

        // When
        val state = map(playback = playback)

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertNull(loaded.speedControl.slower)
        assertEquals(0.3f, loaded.speedControl.faster)
    }

    @Test
    fun `GIVEN the fastest speed WHEN mapping THEN offers no faster step and the next slower one`() {
        // Given
        val playback = playback(
            session = genesisSession(),
            speed = 2f,
        )

        // When
        val state = map(playback = playback)

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(1.95f, loaded.speedControl.slower)
        assertNull(loaded.speedControl.faster)
    }

    @Test
    fun `GIVEN a sleep timer counting down WHEN mapping THEN shows its option and the time left`() {
        // Given
        val playback = playback(
            session = genesisSession(),
            sleepTimer = ListeningSleepTimerModel.Countdown(
                option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                remaining = 7.minutes,
            ),
        )

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(
            EpisodeSleepTimerUiModel(
                selectedOption = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                options = ListeningSleepTimerOption.entries,
                remaining = 7.minutes,
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).sleepTimer,
        )
    }

    @Test
    fun `GIVEN a sleep timer at the end of the episode WHEN mapping THEN shows end of chapter without time`() {
        // Given
        val playback = playback(
            session = genesisSession(),
            sleepTimer = ListeningSleepTimerModel.EndOfChapter,
        )

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(
            EpisodeSleepTimerUiModel(
                selectedOption = ListeningSleepTimerOption.END_OF_CHAPTER,
                options = ListeningSleepTimerOption.entries,
                remaining = null,
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).sleepTimer,
        )
    }

    @Test
    fun `GIVEN the episode files not loaded yet WHEN mapping THEN shows no frame no subtitle and no transcript`() {
        // Given
        val playback = playback(session = genesisSession(media = null))

        // When
        val state = map(
            playback = playback,
            position = 6.seconds,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertNull(loaded.frame)
        assertNull(loaded.subtitle)
        assertNull(loaded.speakerName)
        assertNull(loaded.currentLineNumber)
        assertTrue(loaded.transcript.isEmpty())
    }

    @Test
    fun `GIVEN the files loaded and the speaker shown WHEN mapping THEN shows the frame with its speaker and line`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(
            playback = playback,
            position = 6.seconds,
            local = local(isSpeakerNameShown = true),
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(
            resolver.getFrameAt(
                timeline = stageTimeline,
                seconds = 6.0,
            ),
            loaded.frame,
        )
        assertEquals("Curious", loaded.speakerName)
        assertEquals(2, loaded.currentLineNumber)
    }

    @Test
    fun `GIVEN the episode files loaded WHEN mapping THEN lists the transcript with each speaker name`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(
            listOf(
                EpisodeTranscriptLineUiModel(
                    number = 1,
                    speakerId = "guide",
                    speakerName = "Guide",
                    start = Duration.ZERO,
                    text = "Line 1",
                ),
                EpisodeTranscriptLineUiModel(
                    number = 2,
                    speakerId = "curious",
                    speakerName = "Curious",
                    start = 5.seconds,
                    text = "Line 2",
                ),
                EpisodeTranscriptLineUiModel(
                    number = 3,
                    speakerId = "narrator",
                    speakerName = "narrator",
                    start = 10.seconds,
                    text = "Line 3",
                ),
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).transcript,
        )
    }

    @Test
    fun `GIVEN subtitles on by default WHEN mapping THEN shows the cue text without the speaker name`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(
            playback = playback,
            position = 6.seconds,
        )

        // Then
        assertEquals(
            EpisodeSubtitleUiModel(
                text = "Cue at 5.0",
                speakerName = null,
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).subtitle,
        )
    }

    @Test
    fun `GIVEN the speaker name turned on WHEN mapping THEN shows it before the cue text`() {
        // Given
        val local = local(isSpeakerNameShown = true)

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            position = 6.seconds,
            local = local,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(
            EpisodeSubtitleUiModel(
                text = "Cue at 5.0",
                speakerName = "Curious",
            ),
            loaded.subtitle,
        )
        assertTrue(loaded.isSpeakerNameShown)
    }

    @Test
    fun `GIVEN the speaker name turned on and a cue without a speaker WHEN mapping THEN shows the cue text alone`() {
        // Given
        val local = local(isSpeakerNameShown = true)

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            position = 11.seconds,
            local = local,
        )

        // Then
        assertEquals(
            EpisodeSubtitleUiModel(
                text = "Cue at 10.0",
                speakerName = null,
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).subtitle,
        )
    }

    @Test
    fun `GIVEN subtitles turned off WHEN mapping THEN shows no subtitle`() {
        // Given
        val local = local(isSubtitlesEnabled = false)

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            position = 6.seconds,
            local = local,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertNull(loaded.subtitle)
        assertEquals(false, loaded.isSubtitlesEnabled)
    }

    @Test
    fun `GIVEN the screen local state WHEN mapping THEN shows its audio only transcript open sheet and countdown`() {
        // Given
        val local = local(
            isAudioOnly = true,
            isTranscriptOpen = true,
            isAutoPlayNextEnabled = false,
            isTheaterModeEnabled = true,
            openSheet = EpisodePlayerSheet.SPEED,
            countdownSeconds = 3,
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            local = local,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertTrue(loaded.isAudioOnly)
        assertTrue(loaded.isTranscriptOpen)
        assertEquals(false, loaded.isAutoPlayNextEnabled)
        assertTrue(loaded.isTheaterModeEnabled)
        assertEquals(EpisodePlayerSheet.SPEED, loaded.openSheet)
        assertEquals(3, loaded.countdownSeconds)
    }

    @Test
    fun `GIVEN a free user and a Pro next episode WHEN mapping THEN shows the next episode locked`() {
        // Given
        val playback = playback(session = genesisSession(language = Language.PORTUGUESE_BRAZIL))

        // When
        val state = map(
            playback = playback,
            input = input(isPro = false),
        )

        // Then
        assertEquals(
            EpisodeNextUiModel(
                number = 3,
                title = "Episodio 3",
                firstChapter = 4,
                lastChapter = 6,
                durationMinutes = PORTUGUESE_DURATION_SECONDS / 60,
                isLocked = true,
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode,
        )
    }

    @Test
    fun `GIVEN a Pro user WHEN mapping THEN shows the next episode unlocked`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(
            playback = playback,
            input = input(isPro = true),
        )

        // Then
        assertEquals(false, assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode?.isLocked)
    }

    @Test
    fun `GIVEN a next episode heard partway in Portuguese WHEN mapping in English THEN reads it in Portuguese`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(
            playback = playback,
            input = input(
                isPro = true,
                progress = listOf(
                    progress(
                        episode = 3,
                        language = Language.PORTUGUESE_BRAZIL,
                        positionSeconds = 700.0,
                    ),
                ),
            ),
        )

        // Then
        assertEquals("Episodio 3", assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode?.title)
    }

    @Test
    fun `GIVEN a next episode not recorded in the session language WHEN mapping THEN reads it in English`() {
        // Given
        val playback = playback(session = genesisSession(language = Language.SPANISH))

        // When
        val state = map(playback = playback)

        // Then
        val next = assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode
        assertEquals("Episode 3", next?.title)
        assertEquals(ENGLISH_DURATION_SECONDS / 60, next?.durationMinutes)
    }

    @Test
    fun `GIVEN a next episode not recorded in the session language WHEN mapping THEN reads it in the app language`() {
        // Given
        val playback = playback(session = genesisSession(language = Language.SPANISH))

        // When
        val state = map(
            playback = playback,
            input = input(
                isPro = false,
                appLanguage = Language.PORTUGUESE_BRAZIL,
            ),
        )

        // Then
        val next = assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode
        assertEquals("Episodio 3", next?.title)
        assertEquals(PORTUGUESE_DURATION_SECONDS / 60, next?.durationMinutes)
    }

    @Test
    fun `GIVEN the introduction playing WHEN mapping THEN the next one is the lowest numbered episode after it`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(
            playback = playback,
            local = local(episodeNumber = 0),
        )

        // Then
        assertEquals(1, assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode?.number)
    }

    @Test
    fun `GIVEN the last episode playing WHEN mapping THEN shows no next episode`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 3,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(
            playback = playback,
            local = local(episodeNumber = 3),
        )

        // Then
        assertNull(assertIs<EpisodePlayerUiState.Loaded>(state).nextEpisode)
    }

    @Test
    fun `GIVEN an episode after the introduction playing WHEN mapping THEN shows a previous episode`() {
        // Given
        val playback = playback(genesisSession())

        // When
        val state = map(playback = playback)

        // Then
        assertTrue(assertIs<EpisodePlayerUiState.Loaded>(state).hasPreviousEpisode)
    }

    @Test
    fun `GIVEN the introduction playing WHEN mapping THEN shows no previous episode`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 0,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(
            playback = playback,
            local = local(episodeNumber = 0),
        )

        // Then
        assertFalse(assertIs<EpisodePlayerUiState.Loaded>(state).hasPreviousEpisode)
    }

    @Test
    fun `GIVEN an episode after a skipped number playing WHEN mapping THEN shows a previous episode`() {
        // Given
        val playback = playback(
            session = session(
                bookId = BookId.GEN,
                episode = 3,
                status = EpisodePlaybackStatusModel.PLAYING,
            ),
        )

        // When
        val state = map(
            playback = playback,
            local = local(episodeNumber = 3),
        )

        // Then
        assertTrue(assertIs<EpisodePlayerUiState.Loaded>(state).hasPreviousEpisode)
    }

    @Test
    fun `GIVEN the first episode of a series without an introduction WHEN mapping THEN shows no previous episode`() {
        // Given
        val playback = playback(genesisSession())
        val input = input(
            isPro = true,
            bookSeries = BookSeriesModel.Loaded(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(episode(1), episode(2)),
                ),
            ),
        )

        // When
        val state = map(
            playback = playback,
            input = input,
        )

        // Then
        assertFalse(assertIs<EpisodePlayerUiState.Loaded>(state).hasPreviousEpisode)
    }

    @Test
    fun `GIVEN the series loading WHEN mapping THEN shows no previous episode`() {
        // Given
        val playback = playback(genesisSession())
        val input = input(
            isPro = true,
            bookSeries = BookSeriesModel.Loading,
        )

        // When
        val state = map(
            playback = playback,
            input = input,
        )

        // Then
        assertFalse(assertIs<EpisodePlayerUiState.Loaded>(state).hasPreviousEpisode)
    }

    @Test
    fun `GIVEN the series loading WHEN it loads THEN shows the previous episode`() {
        // Given
        val playback = playback(genesisSession())
        map(
            playback = playback,
            input = input(
                isPro = true,
                bookSeries = BookSeriesModel.Loading,
            ),
        )

        // When
        val state = map(
            playback = playback,
            input = input(isPro = true),
        )

        // Then
        assertTrue(assertIs<EpisodePlayerUiState.Loaded>(state).hasPreviousEpisode)
    }

    @Test
    fun `GIVEN a series listed out of order WHEN mapping THEN shows every episode of it as a row by number`() {
        // Given
        val input = input(
            isPro = true,
            bookSeries = BookSeriesModel.Loaded(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(
                        episode(3),
                        episode(0),
                        episode(1),
                    ),
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(
            listOf(0, 1, 3),
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.map { row -> row.number },
        )
    }

    @Test
    fun `GIVEN the app in Portuguese and the episode playing WHEN mapping THEN its row shows it as the series does`() {
        // Given
        val input = input(
            isPro = true,
            appLanguage = Language.PORTUGUESE_BRAZIL,
            progress = listOf(
                progress(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    positionSeconds = PORTUGUESE_DURATION_SECONDS / 2.0,
                ),
            ),
            downloads = supportedDownloads(
                downloaded = listOf(
                    downloadKey(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)),
            input = input,
        )

        // Then
        assertEquals(
            EpisodeRowUiModel(
                number = 1,
                title = "Episodio 1",
                thumbnailUrl = null,
                firstChapter = 1,
                lastChapter = 3,
                durationMinutes = 20,
                progressPercent = 50,
                isFinished = false,
                isLocked = false,
                playback = EpisodeRowPlayback.PLAYING,
                download = EpisodeRowDownload.Downloaded,
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.single { row -> row.number == 1 },
        )
    }

    @Test
    fun `GIVEN the episode playing WHEN mapping THEN only its row shows the playback`() {
        // Given
        val playback = playback(session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED))

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(
            listOf(EpisodeRowPlayback.NONE, EpisodeRowPlayback.PAUSED, EpisodeRowPlayback.NONE),
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.map { row -> row.playback },
        )
    }

    @Test
    fun `GIVEN a free user WHEN mapping THEN locks every row but the introduction`() {
        // Given
        val input = input(isPro = false)

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(
            listOf(false, true, true),
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.map { row -> row.isLocked },
        )
    }

    @Test
    fun `GIVEN a Pro user WHEN mapping THEN locks no row`() {
        // Given
        val input = input(isPro = true)

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(
            listOf(false, false, false),
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.map { row -> row.isLocked },
        )
    }

    @Test
    fun `GIVEN a series with a repeated episode WHEN mapping THEN lists each episode once in order`() {
        // Given
        val input = input(
            isPro = true,
            bookSeries = BookSeriesModel.Loaded(
                seriesProgress(
                    bookId = BookId.GEN,
                    progress = emptyList(),
                    episodes = listOf(
                        episode(
                            number = 1,
                            chapters = 1..1,
                        ),
                        episode(
                            number = 0,
                            chapters = null,
                        ),
                        episode(
                            number = 1,
                            chapters = 1..1,
                        ),
                    ),
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(
            listOf(0, 1),
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.map { row -> row.number },
        )
    }

    @Test
    fun `GIVEN episodes finished in and out of the series WHEN mapping THEN counts only the published ones`() {
        // Given
        val input = input(
            isPro = true,
            progress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
                progress(
                    episode = 3,
                    language = Language.PORTUGUESE_BRAZIL,
                    isFinished = true,
                ),
                progress(
                    episode = 7,
                    isFinished = true,
                ),
                progress(
                    episode = 1,
                    positionSeconds = 30.0,
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(2, assertIs<EpisodePlayerUiState.Loaded>(state).finishedCount)
    }

    @Test
    fun `GIVEN the series loaded with nothing finished WHEN mapping THEN counts no finished episode`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(0, assertIs<EpisodePlayerUiState.Loaded>(state).finishedCount)
    }

    @Test
    fun `GIVEN the series failed WHEN mapping the playing episode THEN shows no rows and no finished count`() {
        // Given
        val input = input(
            isPro = true,
            bookSeries = BookSeriesModel.Failed(EpisodeFailureModel.UNAVAILABLE),
            downloads = supportedDownloads(),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertTrue(loaded.episodes.isEmpty())
        assertNull(loaded.finishedCount)
        assertEquals(false, loaded.isFinished)
        assertEquals(EpisodeRowDownload.Hidden, loaded.download)
    }

    @Test
    fun `GIVEN the episode on screen heard to the end WHEN mapping THEN shows it finished`() {
        // Given
        val input = input(
            isPro = true,
            progress = listOf(
                progress(
                    episode = 1,
                    language = Language.PORTUGUESE_BRAZIL,
                    isFinished = true,
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertTrue(assertIs<EpisodePlayerUiState.Loaded>(state).isFinished)
    }

    @Test
    fun `GIVEN another episode heard to the end WHEN mapping THEN shows the one on screen not finished`() {
        // Given
        val input = input(
            isPro = true,
            progress = listOf(
                progress(
                    episode = 3,
                    isFinished = true,
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(false, assertIs<EpisodePlayerUiState.Loaded>(state).isFinished)
    }

    @Test
    fun `GIVEN the episode on screen downloading in the row language WHEN mapping THEN shows its percent`() {
        // Given
        val input = input(
            isPro = true,
            downloads = supportedDownloads(
                progressByKey = mapOf(
                    downloadKey(
                        episode = 1,
                        language = Language.ENGLISH,
                    ) to 0.42f,
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(EpisodeRowDownload.Downloading(42), assertIs<EpisodePlayerUiState.Loaded>(state).download)
    }

    @Test
    fun `GIVEN the episode on screen downloaded in another language WHEN mapping THEN shows it not downloaded`() {
        // Given
        val input = input(
            isPro = true,
            downloads = supportedDownloads(
                downloaded = listOf(
                    downloadKey(
                        episode = 1,
                        language = Language.PORTUGUESE_BRAZIL,
                    ),
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        assertEquals(EpisodeRowDownload.NotDownloaded, assertIs<EpisodePlayerUiState.Loaded>(state).download)
    }

    @Test
    fun `GIVEN a platform that keeps no downloads WHEN mapping THEN hides the download of the episode and rows`() {
        // Given
        val input = input(isPro = true)

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = input,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(EpisodeRowDownload.Hidden, loaded.download)
        assertTrue(loaded.episodes.all { row -> row.download == EpisodeRowDownload.Hidden })
    }

    @Test
    fun `GIVEN the rows shown WHEN only the position moves THEN keeps the same rows`() {
        // Given
        val input = input(isPro = true)
        val first = map(
            playback = playback(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)),
            position = 5.seconds,
            input = input,
        )

        // When
        val next = map(
            playback = playback(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING).copy(position = 6.seconds),
            ),
            position = 6.seconds,
            input = input,
        )

        // Then
        assertSame(
            assertIs<EpisodePlayerUiState.Loaded>(first).episodes,
            assertIs<EpisodePlayerUiState.Loaded>(next).episodes,
        )
    }

    @Test
    fun `GIVEN the rows shown WHEN the episode pauses THEN its row shows it paused`() {
        // Given
        val input = input(isPro = true)
        map(
            playback = playback(session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)),
            input = input,
        )

        // When
        val state = map(
            playback = playback(session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED)),
            input = input,
        )

        // Then
        assertEquals(
            EpisodeRowPlayback.PAUSED,
            assertIs<EpisodePlayerUiState.Loaded>(state).episodes.single { row -> row.number == 1 }.playback,
        )
    }

    @Test
    fun `GIVEN the rows shown WHEN the saved progress changes THEN shows the episode finished`() {
        // Given
        map(
            playback = playback(session = genesisSession()),
            input = input(isPro = true),
        )
        val finishedInput = input(
            isPro = true,
            progress = listOf(
                progress(
                    episode = 1,
                    isFinished = true,
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(session = genesisSession()),
            input = finishedInput,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertTrue(loaded.isFinished)
        assertEquals(1, loaded.finishedCount)
    }

    @Test
    fun `GIVEN the speaker name hidden WHEN a frame has a speaker THEN shows no speaker indicator`() {
        // Given
        val playback = playback(session = genesisSession())

        // When
        val state = map(
            playback = playback,
            position = 6.seconds,
            local = local(isSpeakerNameShown = false),
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(2, loaded.currentLineNumber)
        assertNull(loaded.speakerName)
    }

    @Test
    fun `GIVEN a timeline with parts WHEN mapping THEN lists each part with its line title and start`() {
        // Given
        val playback = playback(session = genesisSession(media = media(partedTimeline)))

        // When
        val state = map(playback = playback)

        // Then
        assertEquals(
            listOf(
                EpisodeTimelinePartUiModel(
                    lineNumber = 2,
                    title = "The call",
                    start = 5.seconds,
                ),
                EpisodeTimelinePartUiModel(
                    lineNumber = 3,
                    title = "The promise",
                    start = 10.seconds,
                ),
            ),
            assertIs<EpisodePlayerUiState.Loaded>(state).timelineParts,
        )
    }

    @Test
    fun `GIVEN a timeline without parts WHEN mapping THEN lists no part and none is current`() {
        // Given
        val playback = playback(session = genesisSession(media = media(stageTimeline)))

        // When
        val state = map(
            playback = playback,
            position = 12.seconds,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertTrue(loaded.timelineParts.isEmpty())
        assertNull(loaded.currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN the episode files not loaded yet WHEN mapping THEN lists no part and none is current`() {
        // Given
        val playback = playback(session = genesisSession(media = null))

        // When
        val state = map(
            playback = playback,
            position = 12.seconds,
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertTrue(loaded.timelineParts.isEmpty())
        assertNull(loaded.currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN a first part starting after 0 WHEN the position is before it THEN no part is current`() {
        // Given
        val playback = playback(session = genesisSession(media = media(partedTimeline)))

        // When
        val state = map(
            playback = playback,
            position = 2.seconds,
        )

        // Then
        assertNull(assertIs<EpisodePlayerUiState.Loaded>(state).currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN a timeline with parts WHEN the position is exactly at the first part start THEN it is current`() {
        // Given
        val playback = playback(session = genesisSession(media = media(partedTimeline)))

        // When
        val state = map(
            playback = playback,
            position = 5.seconds,
        )

        // Then
        assertEquals(0, assertIs<EpisodePlayerUiState.Loaded>(state).currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN a timeline with parts WHEN the position is between two parts THEN the earlier one is current`() {
        // Given
        val playback = playback(session = genesisSession(media = media(partedTimeline)))

        // When
        val state = map(
            playback = playback,
            position = 9.5.seconds,
        )

        // Then
        assertEquals(0, assertIs<EpisodePlayerUiState.Loaded>(state).currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN a timeline with parts WHEN the position is exactly at the second part start THEN it is current`() {
        // Given
        val playback = playback(session = genesisSession(media = media(partedTimeline)))

        // When
        val state = map(
            playback = playback,
            position = 10.seconds,
        )

        // Then
        assertEquals(1, assertIs<EpisodePlayerUiState.Loaded>(state).currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN a timeline with parts WHEN the position is past the last part start THEN the last one is current`() {
        // Given
        val playback = playback(session = genesisSession(media = media(partedTimeline)))

        // When
        val state = map(
            playback = playback,
            position = 13.seconds,
        )

        // Then
        assertEquals(1, assertIs<EpisodePlayerUiState.Loaded>(state).currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN the parts shown WHEN only the position moves THEN keeps the same parts list`() {
        // Given
        val media = media(partedTimeline)
        val first = map(
            playback = playback(session = genesisSession(media = media)),
            position = 5.seconds,
        )

        // When
        val next = map(
            playback = playback(session = genesisSession(media = media)),
            position = 11.seconds,
        )

        // Then
        val firstLoaded = assertIs<EpisodePlayerUiState.Loaded>(first)
        val nextLoaded = assertIs<EpisodePlayerUiState.Loaded>(next)
        assertSame(firstLoaded.timelineParts, nextLoaded.timelineParts)
        assertEquals(1, nextLoaded.currentTimelinePartIndex)
    }

    @Test
    fun `GIVEN the parts shown WHEN the timeline changes THEN lists the parts of the new timeline`() {
        // Given
        map(playback = playback(session = genesisSession(media = media(partedTimeline))))
        val portugueseTimeline = stageTimeline.copy(
            parts = listOf(
                TimelinePartModel(
                    title = "O chamado",
                    lineNumber = 1,
                    startSeconds = 0.0,
                ),
            ),
        )

        // When
        val state = map(
            playback = playback(
                session = genesisSession(
                    language = Language.PORTUGUESE_BRAZIL,
                    media = media(portugueseTimeline),
                ),
            ),
        )

        // Then
        val loaded = assertIs<EpisodePlayerUiState.Loaded>(state)
        assertEquals(
            listOf(
                EpisodeTimelinePartUiModel(
                    lineNumber = 1,
                    title = "O chamado",
                    start = Duration.ZERO,
                ),
            ),
            loaded.timelineParts,
        )
        assertEquals(0, loaded.currentTimelinePartIndex)
    }

    private fun map(
        playback: EpisodePlaybackStateModel,
        position: Duration = Duration.ZERO,
        input: EpisodePlayerInputModel? = genesisInput,
        local: EpisodePlayerLocalStateModel = local(),
        vote: EpisodeVoteModel? = null,
        pendingCelebrationEpisodeCount: Int? = null,
    ): EpisodePlayerUiState = mapper.toUiState(
        bookId = BookId.GEN,
        playback = playback,
        position = position,
        input = input,
        local = local,
        vote = vote,
        pendingCelebrationEpisodeCount = pendingCelebrationEpisodeCount,
    )

    private fun genesisSession(
        status: EpisodePlaybackStatusModel = EpisodePlaybackStatusModel.PAUSED,
        language: Language = Language.ENGLISH,
        media: EpisodeMediaModel? = media(stageTimeline),
    ): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = 1,
        status = status,
        language = language,
        media = media,
    )
}

private fun playback(
    session: EpisodePlaybackSessionModel?,
    speed: Float = 1f,
    sleepTimer: ListeningSleepTimerModel = ListeningSleepTimerModel.Off,
): EpisodePlaybackStateModel = EpisodePlaybackStateModel(
    session = session,
    speed = speed,
    sleepTimer = sleepTimer,
)

private fun downloadKey(
    episode: Int,
    language: Language,
): EpisodeDownloadKeyModel = EpisodeDownloadKeyModel(
    bookId = BookId.GEN,
    episode = episode,
    language = language,
)

private fun supportedDownloads(
    downloaded: List<EpisodeDownloadKeyModel> = emptyList(),
    progressByKey: Map<EpisodeDownloadKeyModel, Float> = emptyMap(),
): EpisodeDownloadsModel = EpisodeDownloadsModel(
    isSupported = true,
    downloads = downloaded.map { key ->
        EpisodeDownloadModel(
            key = key,
            version = 1,
            sizeBytes = 1,
            downloadedAtEpochMillis = 0,
        )
    },
    progressByKey = progressByKey,
)

private fun local(
    episodeNumber: Int = 1,
    isAudioOnly: Boolean = false,
    isTranscriptOpen: Boolean = false,
    isSubtitlesEnabled: Boolean = true,
    isSpeakerNameShown: Boolean = false,
    isAutoPlayNextEnabled: Boolean = true,
    isTheaterModeEnabled: Boolean = false,
    openSheet: EpisodePlayerSheet? = null,
    countdownSeconds: Int? = null,
    hasCheckedPlayback: Boolean = false,
): EpisodePlayerLocalStateModel = EpisodePlayerLocalStateModel(
    episodeNumber = episodeNumber,
    isAudioOnly = isAudioOnly,
    isTranscriptOpen = isTranscriptOpen,
    isSubtitlesEnabled = isSubtitlesEnabled,
    isSpeakerNameShown = isSpeakerNameShown,
    isAutoPlayNextEnabled = isAutoPlayNextEnabled,
    isTheaterModeEnabled = isTheaterModeEnabled,
    openSheet = openSheet,
    countdownSeconds = countdownSeconds,
    hasCheckedPlayback = hasCheckedPlayback,
    celebratedHereEpisodeCount = null,
    shortcuts = EpisodePlayerShortcut.entries.map { shortcut ->
        EpisodePlayerShortcutUiModel(
            shortcut = shortcut,
            keys = shortcut.defaultKeys,
        )
    },
    shortcutEdit = null,
)

private fun input(
    isPro: Boolean,
    bookSeries: BookSeriesModel? = null,
    appLanguage: Language = Language.ENGLISH,
    progress: List<EpisodeProgressModel> = emptyList(),
    downloads: EpisodeDownloadsModel = EpisodeDownloadsModel(
        isSupported = false,
        downloads = emptyList(),
        progressByKey = emptyMap(),
    ),
): EpisodePlayerInputModel = EpisodePlayerInputModel(
    bookSeries = bookSeries ?: BookSeriesModel.Loaded(
        seriesProgress(
            bookId = BookId.GEN,
            progress = progress,
            episodes = listOf(
                episode(
                    number = 0,
                    chapters = null,
                ),
                episode(
                    number = 1,
                    chapters = 1..3,
                    languages = mapOf(
                        Language.SPANISH to languageDetails(
                            title = "Episodio 1 es",
                            durationSeconds = ENGLISH_DURATION_SECONDS,
                        ),
                        Language.PORTUGUESE_BRAZIL to languageDetails(
                            title = "Episodio 1",
                            durationSeconds = PORTUGUESE_DURATION_SECONDS,
                        ),
                        Language.ENGLISH to languageDetails(
                            title = "Episode 1",
                            durationSeconds = ENGLISH_DURATION_SECONDS,
                        ),
                    ),
                ),
                episode(
                    number = 3,
                    chapters = 4..6,
                ),
            ),
        ),
    ),
    locale = EpisodeLocaleModel(
        language = appLanguage,
        bookNames = mapOf(BookId.GEN to "Genesis"),
    ),
    isPro = isPro,
    celebratedEpisodeCount = null,
    downloads = downloads,
)
