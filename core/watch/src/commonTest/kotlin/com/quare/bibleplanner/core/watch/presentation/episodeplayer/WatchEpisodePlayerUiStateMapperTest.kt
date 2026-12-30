package com.quare.bibleplanner.core.watch.presentation.episodeplayer

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerOption
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.resolver.EpisodeLanguagePicker
import com.quare.bibleplanner.core.episodes.domain.resolver.TimelineResolver
import com.quare.bibleplanner.core.episodes.testing.cue
import com.quare.bibleplanner.core.episodes.testing.episode
import com.quare.bibleplanner.core.episodes.testing.illustratedEpisode
import com.quare.bibleplanner.core.episodes.testing.languageDetails
import com.quare.bibleplanner.core.episodes.testing.media
import com.quare.bibleplanner.core.episodes.testing.progress
import com.quare.bibleplanner.core.episodes.testing.seriesProgress
import com.quare.bibleplanner.core.episodes.testing.thumbnailUrl
import com.quare.bibleplanner.core.episodes.testing.timeline
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchAudioDeviceModel
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import com.quare.bibleplanner.core.watch.fake.failedWatchEpisodes
import com.quare.bibleplanner.core.watch.fake.headphones
import com.quare.bibleplanner.core.watch.fake.watchEpisodes
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUnavailableReason
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The screen is on episode 1 of Genesis, which has the introduction (episode 0, no chapter), episode 1 (chapters 1 to
 * 3) and episode 2. Someone speaks from 60 to 65 seconds and nobody after it.
 */
internal class WatchEpisodePlayerUiStateMapperTest {
    private val episodeMedia = media(
        timeline(
            lines = emptyList(),
            cues = listOf(
                cue(
                    startSeconds = 60.0,
                    endSeconds = 65.0,
                    speakerId = "guide",
                ),
            ),
        ),
    )
    private val mapper = WatchEpisodePlayerUiStateMapper(
        timelineResolver = TimelineResolver(),
        languagePicker = EpisodeLanguagePicker(),
    )

    @Test
    fun `GIVEN an episode being asked for WHEN mapping THEN shows it loading`() {
        // Given
        val request = WatchEpisodeRequest.Loading

        // When
        val state = map(
            session = null,
            request = request,
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.Loading, state)
    }

    @Test
    fun `GIVEN a watch with a speaker WHEN waiting for an output THEN offers the speaker`() {
        // Given
        val request = WatchEpisodeRequest.WaitingForOutput

        // When
        val state = map(
            session = null,
            request = request,
            isSpeakerOffered = true,
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered = true), state)
    }

    @Test
    fun `GIVEN a watch that does not offer its speaker WHEN waiting for an output THEN does not offer it`() {
        // Given
        val request = WatchEpisodeRequest.WaitingForOutput

        // When
        val state = map(
            session = null,
            request = request,
            isSpeakerOffered = false,
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered = false), state)
    }

    @Test
    fun `GIVEN a refused episode WHEN mapping THEN shows it locked`() {
        // Given
        val request = WatchEpisodeRequest.Locked

        // When
        val state = map(
            session = null,
            request = request,
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.Locked, state)
    }

    @Test
    fun `GIVEN a request that failed WHEN mapping THEN shows its reason`() {
        // Given
        val request = WatchEpisodeRequest.Failed(WatchEpisodesUnavailableReason.NO_CONNECTION)

        // When
        val state = map(
            session = null,
            request = request,
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.Unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), state)
    }

    @Test
    fun `GIVEN a started episode with no session yet WHEN mapping THEN shows it loading`() {
        // Given
        val session = null

        // When
        val state = map(session)

        // Then
        assertEquals(WatchEpisodePlayerUiState.Loading, state)
    }

    @Test
    fun `GIVEN the player still on another episode WHEN mapping THEN shows this one loading`() {
        // Given
        val session = genesisSession(
            episode = 2,
            status = EpisodePlaybackStatusModel.PLAYING,
        )

        // When
        val state = map(session)

        // Then
        assertEquals(WatchEpisodePlayerUiState.Loading, state)
    }

    @Test
    fun `GIVEN the server refuses it for not being Pro WHEN mapping THEN shows it locked`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.UNAVAILABLE,
            failure = EpisodeFailureModel.PRO_REQUIRED,
        )

        // When
        val state = map(session)

        // Then
        assertEquals(WatchEpisodePlayerUiState.Locked, state)
    }

    @Test
    fun `GIVEN an episode that lost the connection WHEN mapping THEN says so`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.UNAVAILABLE,
            failure = EpisodeFailureModel.NO_CONNECTION,
        )

        // When
        val state = map(session)

        // Then
        assertEquals(WatchEpisodePlayerUiState.Unavailable(WatchEpisodesUnavailableReason.NO_CONNECTION), state)
    }

    @Test
    fun `GIVEN an episode that failed for no known reason WHEN mapping THEN shows it unavailable`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.UNAVAILABLE)

        // When
        val state = map(session)

        // Then
        assertEquals(WatchEpisodePlayerUiState.Unavailable(WatchEpisodesUnavailableReason.UNAVAILABLE), state)
    }

    @Test
    fun `GIVEN an episode whose files are being fetched WHEN mapping THEN shows it preparing with its title`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PREPARING).copy(media = null)

        // When
        val state = map(session)

        // Then
        assertEquals(WatchEpisodePlayerUiState.Preparing("Episode 1"), state)
    }

    @Test
    fun `GIVEN an episode playing WHEN mapping THEN shows all the player`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.PLAYING,
            position = 61.9.seconds,
        )

        // When
        val state = map(
            session = session,
            speed = 1.5f,
            sleepTimer = ListeningSleepTimerModel.Countdown(
                option = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                remaining = 3.minutes,
            ),
        )

        // Then
        assertEquals(
            WatchEpisodePlayerUiState.Player(
                bookId = BookId.GEN,
                episodeNumber = 1,
                episodeCount = 3,
                title = "Episode 1",
                coverUrl = null,
                caption = "Cue at 60.0",
                isPlaying = true,
                positionSeconds = 61,
                durationSeconds = 600,
                progress = 61f / 600,
                speed = 1.5f,
                sleepTimer = ListeningSleepTimerOption.FIFTEEN_MINUTES,
                isCaptionShown = true,
                isCompleted = false,
                chapterNumber = 1,
                nextEpisode = WatchNextEpisodeModel(
                    number = 2,
                    title = "Episode 2",
                ),
                outputDevice = null,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN an episode whose duration is not known yet WHEN mapping THEN its progress is empty`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.PLAYING,
            position = 5.seconds,
        ).copy(duration = Duration.ZERO)

        // When
        val state = mapToPlayer(session)

        // Then
        assertEquals(0f, state.progress)
    }

    @Test
    fun `GIVEN a position past the duration WHEN mapping THEN its progress is full`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.PLAYING,
            position = 11.minutes,
        )

        // When
        val state = mapToPlayer(session)

        // Then
        assertEquals(1f, state.progress)
    }

    @Test
    fun `GIVEN an episode heard in another language than the app WHEN mapping THEN its cover is in the one heard`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
            .copy(language = Language.PORTUGUESE_BRAZIL)
        val episodes = watchEpisodes(
            series = listOf(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(illustratedEpisode(1)),
                ),
            ),
            language = Language.ENGLISH,
        )

        // When
        val state = mapToPlayer(
            session = session,
            episodes = episodes,
        )

        // Then
        assertEquals(
            thumbnailUrl(
                episode = 1,
                language = Language.PORTUGUESE_BRAZIL,
            ),
            state.coverUrl,
        )
    }

    @Test
    fun `GIVEN captions switched off WHEN someone speaks THEN shows no caption`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.PLAYING,
            position = 61.seconds,
        )

        // When
        val state = mapToPlayer(
            session = session,
            isCaptionShown = false,
        )

        // Then
        assertNull(state.caption)
        assertEquals(false, state.isCaptionShown)
    }

    @Test
    fun `GIVEN captions switched on WHEN nobody speaks THEN shows no caption`() {
        // Given
        val session = genesisSession(
            status = EpisodePlaybackStatusModel.PLAYING,
            position = 90.seconds,
        )

        // When
        val state = mapToPlayer(session)

        // Then
        assertNull(state.caption)
        assertEquals(true, state.isCaptionShown)
    }

    @Test
    fun `GIVEN an episode completed in another language WHEN mapping THEN shows it completed`() {
        // Given
        val progress = progress(
            episode = 1,
            language = Language.PORTUGUESE_BRAZIL,
            isFinished = true,
        )

        // When
        val state = mapToPlayer(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            bookProgress = listOf(progress),
        )

        // Then
        assertEquals(true, state.isCompleted)
    }

    @Test
    fun `GIVEN only another episode completed WHEN mapping THEN this one is not`() {
        // Given
        val progress = progress(
            episode = 2,
            isFinished = true,
        )

        // When
        val state = mapToPlayer(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            bookProgress = listOf(progress),
        )

        // Then
        assertEquals(false, state.isCompleted)
    }

    @Test
    fun `GIVEN an introduction that talks about no chapter WHEN mapping THEN there is none to read`() {
        // Given
        val session = genesisSession(
            episode = 0,
            status = EpisodePlaybackStatusModel.PLAYING,
        )

        // When
        val state = mapToPlayer(
            session = session,
            episodeNumber = 0,
        )

        // Then
        assertNull(state.chapterNumber)
    }

    @Test
    fun `GIVEN no catalog WHEN an episode plays THEN shows the player without what only the series tells`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)

        // When
        val state = mapToPlayer(
            session = session,
            episodes = null,
        )

        // Then
        assertEquals("Episode 1", state.title)
        assertNull(state.episodeCount)
        assertNull(state.coverUrl)
        assertNull(state.chapterNumber)
        assertEquals(false, state.isCompleted)
    }

    @Test
    fun `GIVEN a free account WHEN an episode plays before one that needs Pro THEN still names it`() {
        // Given
        val episodes = genesisEpisodes(isPro = false)

        // When
        val state = mapToPlayer(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            episodes = episodes,
        )

        // Then
        assertEquals(
            WatchNextEpisodeModel(
                number = 2,
                title = "Episode 2",
            ),
            state.nextEpisode,
        )
    }

    @Test
    fun `GIVEN the next episode heard partway in another language WHEN one plays THEN names it in that one`() {
        // Given
        val episodes = watchEpisodes(
            series = listOf(
                seriesProgress(
                    bookId = BookId.GEN,
                    episodes = listOf(episode(1), episode(2)),
                    progress = listOf(
                        progress(
                            episode = 2,
                            language = Language.PORTUGUESE_BRAZIL,
                            positionSeconds = 60.0,
                        ),
                    ),
                ),
            ),
        )

        // When
        val state = mapToPlayer(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            episodes = episodes,
        )

        // Then
        assertEquals("Episodio 2", state.nextEpisode?.title)
    }

    @Test
    fun `GIVEN an episode playing in another language than the app WHEN mapping THEN names the next in that one`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
            .copy(language = Language.PORTUGUESE_BRAZIL)

        // When
        val state = mapToPlayer(session)

        // Then
        assertEquals("Episodio 2", state.nextEpisode?.title)
    }

    @Test
    fun `GIVEN a next episode not recorded in the language playing WHEN mapping THEN names it in the app language`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING)
            .copy(language = Language.PORTUGUESE_BRAZIL)
        val nextEpisode = episode(
            number = 2,
            languages = listOf(Language.ENGLISH, Language.SPANISH).associateWith { language ->
                languageDetails(
                    title = "Episode 2 in ${language.name}",
                    durationSeconds = 600,
                )
            },
        )

        // When
        val state = mapToPlayer(
            session = session,
            episodes = watchEpisodes(
                series = listOf(
                    seriesProgress(
                        bookId = BookId.GEN,
                        episodes = listOf(episode(1), nextEpisode),
                    ),
                ),
                language = Language.SPANISH,
            ),
        )

        // Then
        assertEquals("Episode 2 in SPANISH", state.nextEpisode?.title)
    }

    @Test
    fun `GIVEN the last episode WHEN it plays THEN there is no next`() {
        // Given
        val session = genesisSession(
            episode = 2,
            status = EpisodePlaybackStatusModel.PLAYING,
        )

        // When
        val state = mapToPlayer(
            session = session,
            episodeNumber = 2,
        )

        // Then
        assertNull(state.nextEpisode)
    }

    @Test
    fun `GIVEN series that could not be read WHEN an episode plays THEN there is no next`() {
        // Given
        val unreadSeries = listOf(null, failedWatchEpisodes(EpisodeFailureModel.NO_CONNECTION))

        // When
        val states = unreadSeries.map { episodes ->
            mapToPlayer(
                session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
                episodes = episodes,
            )
        }

        // Then
        assertEquals(
            List(2) { null },
            states.map(WatchEpisodePlayerUiState.Player::nextEpisode),
        )
    }

    @Test
    fun `GIVEN a device the system names WHEN an episode plays THEN shows where the sound comes out`() {
        // Given
        val device = headphones

        // When
        val state = map(
            session = genesisSession(status = EpisodePlaybackStatusModel.PLAYING),
            outputDevice = device,
        )

        // Then
        assertEquals(headphones, assertIs<WatchEpisodePlayerUiState.Player>(state).outputDevice)
    }

    @Test
    fun `GIVEN a paused episode with an output WHEN mapping THEN shows the player paused`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED)

        // When
        val state = mapToPlayer(session)

        // Then
        assertEquals(false, state.isPlaying)
    }

    @Test
    fun `GIVEN a paused episode WHEN the output is gone THEN asks for one`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.PAUSED)

        // When
        val state = map(
            session = session,
            isOutputReady = false,
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.NoOutput(isSpeakerOffered = true), state)
    }

    @Test
    fun `GIVEN an episode that ended WHEN mapping THEN shows the next in its language with the countdown`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED)
            .copy(language = Language.PORTUGUESE_BRAZIL)

        // When
        val state = map(
            session = session,
            episodes = genesisEpisodes(isPro = true),
            countdownSeconds = 4,
        )

        // Then
        assertEquals(
            WatchEpisodePlayerUiState.Finished(
                nextEpisode = WatchNextEpisodeModel(
                    number = 2,
                    title = "Episodio 2",
                ),
                countdownSeconds = 4,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN a free account WHEN an episode ended before one that needs Pro THEN shows it locked`() {
        // Given
        val session = genesisSession(status = EpisodePlaybackStatusModel.FINISHED)

        // When
        val state = map(
            session = session,
            episodes = genesisEpisodes(isPro = false),
        )

        // Then
        assertEquals(WatchEpisodePlayerUiState.Locked, state)
    }

    @Test
    fun `GIVEN the last episode WHEN it ended THEN there is no next`() {
        // Given
        val session = genesisSession(
            episode = 2,
            status = EpisodePlaybackStatusModel.FINISHED,
        )

        // When
        val state = map(
            session = session,
            episodeNumber = 2,
        )

        // Then
        assertEquals(
            WatchEpisodePlayerUiState.Finished(
                nextEpisode = null,
                countdownSeconds = null,
            ),
            state,
        )
    }

    private fun mapToPlayer(
        session: EpisodePlaybackSessionModel,
        episodeNumber: Int = 1,
        episodes: WatchEpisodesModel? = genesisEpisodes(),
        bookProgress: List<EpisodeProgressModel> = emptyList(),
        isCaptionShown: Boolean = true,
    ): WatchEpisodePlayerUiState.Player = assertIs<WatchEpisodePlayerUiState.Player>(
        map(
            session = session,
            episodeNumber = episodeNumber,
            episodes = episodes,
            bookProgress = bookProgress,
            isCaptionShown = isCaptionShown,
        ),
    )

    private fun map(
        session: EpisodePlaybackSessionModel?,
        request: WatchEpisodeRequest = WatchEpisodeRequest.Started,
        episodeNumber: Int = 1,
        episodes: WatchEpisodesModel? = genesisEpisodes(),
        bookProgress: List<EpisodeProgressModel> = emptyList(),
        isCaptionShown: Boolean = true,
        countdownSeconds: Int? = null,
        speed: Float = 1f,
        sleepTimer: ListeningSleepTimerModel = ListeningSleepTimerModel.Off,
        isOutputReady: Boolean = true,
        isSpeakerOffered: Boolean = true,
        outputDevice: WatchAudioDeviceModel? = null,
    ): WatchEpisodePlayerUiState = mapper.map(
        bookId = BookId.GEN,
        localState = WatchEpisodePlayerLocalState(
            episodeNumber = episodeNumber,
            request = request,
            isCaptionShown = isCaptionShown,
            countdownSeconds = countdownSeconds,
            isNextRefused = false,
        ),
        playback = EpisodePlaybackStateModel(
            session = session,
            speed = speed,
            sleepTimer = sleepTimer,
        ),
        episodes = episodes,
        bookProgress = bookProgress,
        isOutputReady = isOutputReady,
        isSpeakerOffered = isSpeakerOffered,
        outputDevice = outputDevice,
    )

    private fun genesisSession(
        status: EpisodePlaybackStatusModel,
        episode: Int = 1,
        failure: EpisodeFailureModel? = null,
        position: Duration = Duration.ZERO,
    ): EpisodePlaybackSessionModel = session(
        bookId = BookId.GEN,
        episode = episode,
        status = status,
        failure = failure,
        position = position,
        media = episodeMedia,
    )

    private fun genesisEpisodes(
        language: Language = Language.ENGLISH,
        isPro: Boolean = false,
    ): WatchEpisodesModel = watchEpisodes(
        series = listOf(
            seriesProgress(
                bookId = BookId.GEN,
                episodes = listOf(
                    episode(
                        number = 0,
                        chapters = null,
                    ),
                    episode(
                        number = 1,
                        chapters = 1..3,
                    ),
                    episode(2),
                ),
                progress = emptyList(),
            ),
        ),
        language = language,
        isPro = isPro,
    )
}
