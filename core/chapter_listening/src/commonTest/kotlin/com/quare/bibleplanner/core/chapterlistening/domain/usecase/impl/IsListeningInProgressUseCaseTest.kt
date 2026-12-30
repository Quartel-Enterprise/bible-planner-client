package com.quare.bibleplanner.core.chapterlistening.domain.usecase.impl

import com.quare.bibleplanner.core.chapterlistening.domain.mapper.createListeningSession
import com.quare.bibleplanner.core.chapterlistening.domain.mapper.toWholeChapterSegment
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningSettingsModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ChapterListeningStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStateModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningModeModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningSleepTimerModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.ListeningStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class IsListeningInProgressUseCaseTest {
    private lateinit var chapterState: MutableStateFlow<ChapterListeningStateModel>
    private lateinit var episodeState: MutableStateFlow<EpisodePlaybackStateModel>
    private lateinit var useCase: IsListeningInProgressUseCase

    @Test
    fun `GIVEN nothing was ever played WHEN asking THEN nothing is in progress`() {
        // Given
        prepareScenario()

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    @Test
    fun `GIVEN only a chapter WHEN asking in each status THEN it is in progress while it plays or will by itself`() {
        // Given
        prepareScenario()

        // When
        val inProgress = ListeningStatusModel.entries.filter { status ->
            chapterState.value = createChapterState(status)
            useCase()
        }

        // Then
        assertEquals(
            listOf(
                ListeningStatusModel.PREPARING,
                ListeningStatusModel.PLAYING,
                ListeningStatusModel.INTERRUPTED,
            ),
            inProgress,
        )
    }

    @Test
    fun `GIVEN only an episode WHEN asking in each status THEN it is in progress while it plays or will by itself`() {
        // Given
        prepareScenario()

        // When
        val inProgress = EpisodePlaybackStatusModel.entries.filter { status ->
            episodeState.value = createEpisodeState(status)
            useCase()
        }

        // Then
        assertEquals(
            listOf(
                EpisodePlaybackStatusModel.PREPARING,
                EpisodePlaybackStatusModel.PLAYING,
                EpisodePlaybackStatusModel.INTERRUPTED,
            ),
            inProgress,
        )
    }

    @Test
    fun `GIVEN a paused chapter and a playing episode WHEN asking THEN listening is in progress`() {
        // Given
        prepareScenario(
            chapterStatus = ListeningStatusModel.PAUSED,
            episodeStatus = EpisodePlaybackStatusModel.PLAYING,
        )

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN a playing chapter and a paused episode WHEN asking THEN listening is in progress`() {
        // Given
        prepareScenario(
            chapterStatus = ListeningStatusModel.PLAYING,
            episodeStatus = EpisodePlaybackStatusModel.PAUSED,
        )

        // When
        val isInProgress = useCase()

        // Then
        assertTrue(isInProgress)
    }

    @Test
    fun `GIVEN a paused chapter and a paused episode WHEN asking THEN nothing is in progress`() {
        // Given
        prepareScenario(
            chapterStatus = ListeningStatusModel.PAUSED,
            episodeStatus = EpisodePlaybackStatusModel.PAUSED,
        )

        // When
        val isInProgress = useCase()

        // Then
        assertFalse(isInProgress)
    }

    private fun createChapterState(status: ListeningStatusModel?): ChapterListeningStateModel =
        ChapterListeningStateModel(
            session = status?.let {
                createListeningSession(
                    mode = ListeningModeModel.CHAPTER,
                    day = null,
                    segment = ChapterLocationModel(
                        bookId = BookId.GEN,
                        chapterNumber = 1,
                    ).toWholeChapterSegment(),
                    bibleVersionId = "ACF",
                    shouldForceCanonOrder = false,
                ).copy(status = it)
            },
            settings = ChapterListeningSettingsModel(
                speed = 1f,
                isAutoNextEnabled = true,
                isWordHighlightEnabled = true,
            ),
            sleepTimer = ListeningSleepTimerModel.Off,
        )

    private fun createEpisodeState(status: EpisodePlaybackStatusModel?): EpisodePlaybackStateModel =
        EpisodePlaybackStateModel(
            session = status?.let {
                session(
                    bookId = BookId.GEN,
                    episode = 1,
                    status = it,
                )
            },
            speed = 1f,
            sleepTimer = ListeningSleepTimerModel.Off,
        )

    private fun prepareScenario(
        chapterStatus: ListeningStatusModel? = null,
        episodeStatus: EpisodePlaybackStatusModel? = null,
    ) {
        chapterState = MutableStateFlow(createChapterState(chapterStatus))
        episodeState = MutableStateFlow(createEpisodeState(episodeStatus))
        useCase = IsListeningInProgressUseCase(
            chapterState = chapterState,
            episodeState = episodeState,
        )
    }
}
