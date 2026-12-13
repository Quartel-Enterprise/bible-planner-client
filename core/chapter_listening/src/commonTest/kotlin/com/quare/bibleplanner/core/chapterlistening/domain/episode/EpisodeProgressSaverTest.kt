package com.quare.bibleplanner.core.chapterlistening.domain.episode

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackSessionModel
import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodeProgressSaverTest {
    private val period = 30.seconds
    private val playingSession = EpisodePlaybackSessionModel(
        bookId = BookId.GEN,
        episode = 2,
        language = Language.ENGLISH,
        title = "In the beginning",
        seriesTitle = "Genesis",
        media = null,
        position = 12.seconds,
        duration = 10.minutes,
        status = EpisodePlaybackStatusModel.PLAYING,
        failure = null,
        hasEndedBySleepTimer = false,
    )

    private lateinit var saver: EpisodeProgressSaver
    private lateinit var progressRepository: FakeEpisodeProgressRepository
    private var session: EpisodePlaybackSessionModel? = null

    @Test
    fun `GIVEN periodic saving started WHEN 30 seconds pass THEN saves the current position`() = runTest {
        // Given
        prepareScenario()
        saver.startPeriodic()

        // When
        advanceTimeBy(period)
        runCurrent()

        // Then
        assertEquals(listOf(playingSession.toSave()), progressRepository.saves)
    }

    @Test
    fun `GIVEN periodic saving started WHEN less than 30 seconds pass THEN saves nothing`() = runTest {
        // Given
        prepareScenario()
        saver.startPeriodic()

        // When
        advanceTimeBy(period - 1.milliseconds)
        runCurrent()

        // Then
        assertTrue(progressRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN periodic saving started and the position moving WHEN 60 seconds pass THEN saves twice`() = runTest {
        // Given
        prepareScenario()
        saver.startPeriodic()
        advanceTimeBy(period)
        runCurrent()
        val moved = playingSession.copy(position = 42.seconds)
        session = moved

        // When
        advanceTimeBy(period)
        runCurrent()

        // Then
        assertEquals(
            listOf(playingSession.toSave(), moved.toSave()),
            progressRepository.saves,
        )
    }

    @Test
    fun `GIVEN periodic saving never started WHEN minutes pass THEN saves nothing`() = runTest {
        // Given
        prepareScenario()

        // When
        advanceTimeBy(5.minutes)
        runCurrent()

        // Then
        assertTrue(progressRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN periodic saving stopped WHEN 30 seconds pass THEN saves nothing`() = runTest {
        // Given
        prepareScenario()
        saver.startPeriodic()
        saver.stopPeriodic()

        // When
        advanceTimeBy(period)
        runCurrent()

        // Then
        assertTrue(progressRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN no session WHEN 30 seconds of periodic saving pass THEN saves nothing`() = runTest {
        // Given
        prepareScenario(initialSession = null)
        saver.startPeriodic()

        // When
        advanceTimeBy(period)
        runCurrent()

        // Then
        assertTrue(progressRepository.saves.isEmpty())
    }

    @Test
    fun `GIVEN a session WHEN saving now THEN saves it right away`() = runTest {
        // Given
        prepareScenario()

        // When
        saver.saveNow(playingSession)
        runCurrent()

        // Then
        assertEquals(listOf(playingSession.toSave()), progressRepository.saves)
    }

    @Test
    fun `GIVEN the last save forgotten WHEN saving the same progress THEN saves it again`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.forgetLastSaved()
        saver.saveNow(playingSession)
        runCurrent()

        // Then
        assertEquals(2, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN two saves in a row WHEN awaiting the pending ones THEN both landed in order`() = runTest {
        // Given
        prepareScenario()
        val later = playingSession.copy(position = playingSession.position + 30.seconds)
        saver.saveNow(playingSession)
        saver.saveNow(later)

        // When
        saver.awaitPending()

        // Then
        assertEquals(listOf(playingSession.toSave(), later.toSave()), progressRepository.saves)
    }

    @Test
    fun `GIVEN a finished session WHEN saving now THEN saves it as finished`() = runTest {
        // Given
        prepareScenario()
        val finished = playingSession.copy(
            position = playingSession.duration,
            status = EpisodePlaybackStatusModel.FINISHED,
        )

        // When
        saver.saveNow(finished)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                EpisodeProgressSave(
                    bookId = BookId.GEN,
                    episode = 2,
                    language = Language.ENGLISH,
                    positionSeconds = 600.0,
                    isFinished = true,
                ),
            ),
            progressRepository.saves,
        )
    }

    @Test
    fun `GIVEN a position with milliseconds WHEN saving now THEN saves the whole seconds`() = runTest {
        // Given
        prepareScenario()

        // When
        saver.saveNow(playingSession.copy(position = 12.9.seconds))
        runCurrent()

        // Then
        assertEquals(12.0, progressRepository.saves.single().positionSeconds)
    }

    @Test
    fun `GIVEN a saved session WHEN saving the same one again THEN skips the save`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.saveNow(playingSession.copy(position = playingSession.position + 400.milliseconds))
        runCurrent()

        // Then
        assertEquals(1, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN a saved session WHEN saving it again a second later THEN saves again`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.saveNow(playingSession.copy(position = playingSession.position + 1.seconds))
        runCurrent()

        // Then
        assertEquals(2, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN a saved session WHEN saving it again as finished THEN saves again`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.saveNow(playingSession.copy(status = EpisodePlaybackStatusModel.FINISHED))
        runCurrent()

        // Then
        assertEquals(listOf(false, true), progressRepository.saves.map(EpisodeProgressSave::isFinished))
    }

    @Test
    fun `GIVEN a saved session WHEN saving the same position in another language THEN saves again`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.saveNow(playingSession.copy(language = Language.PORTUGUESE_BRAZIL))
        runCurrent()

        // Then
        assertEquals(2, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN a saved session WHEN saving the same position of another episode THEN saves again`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.saveNow(playingSession.copy(episode = 3))
        runCurrent()

        // Then
        assertEquals(2, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN a saved session WHEN saving the same position of another book THEN saves again`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()

        // When
        saver.saveNow(playingSession.copy(bookId = BookId.EXO))
        runCurrent()

        // Then
        assertEquals(2, progressRepository.saves.size)
    }

    @Test
    fun `GIVEN periodic saving started 20 seconds ago WHEN saving now THEN the next periodic save waits 30 seconds`() =
        runTest {
            // Given
            prepareScenario()
            saver.startPeriodic()
            advanceTimeBy(20.seconds)
            saver.saveNow(playingSession)
            runCurrent()
            session = playingSession.copy(position = 50.seconds)
            advanceTimeBy(period - 1.milliseconds)
            runCurrent()
            val savesBeforePeriod = progressRepository.saves.size

            // When
            advanceTimeBy(1.milliseconds)
            runCurrent()

            // Then
            assertEquals(1, savesBeforePeriod)
            assertEquals(2, progressRepository.saves.size)
        }

    @Test
    fun `GIVEN periodic saving not started WHEN saving now THEN does not start periodic saving`() = runTest {
        // Given
        prepareScenario()
        saver.saveNow(playingSession)
        runCurrent()
        session = playingSession.copy(position = 50.seconds)

        // When
        advanceTimeBy(5.minutes)
        runCurrent()

        // Then
        assertEquals(1, progressRepository.saves.size)
    }

    private fun EpisodePlaybackSessionModel.toSave(): EpisodeProgressSave = EpisodeProgressSave(
        bookId = bookId,
        episode = episode,
        language = language,
        positionSeconds = position.inWholeSeconds.toDouble(),
        isFinished = status == EpisodePlaybackStatusModel.FINISHED,
    )

    private fun TestScope.prepareScenario(initialSession: EpisodePlaybackSessionModel? = playingSession) {
        session = initialSession
        progressRepository = FakeEpisodeProgressRepository(emptyMap())
        saver = EpisodeProgressSaver(
            scope = backgroundScope,
            progressRepository = progressRepository,
            readSession = { session },
        )
    }
}
