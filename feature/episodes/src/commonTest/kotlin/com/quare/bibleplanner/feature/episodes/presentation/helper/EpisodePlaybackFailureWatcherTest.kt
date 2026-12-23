package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.chapterlistening.domain.model.EpisodePlaybackStatusModel
import com.quare.bibleplanner.core.chapterlistening.testing.FakeEpisodePlaybackController
import com.quare.bibleplanner.core.chapterlistening.testing.session
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class EpisodePlaybackFailureWatcherTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var controller: FakeEpisodePlaybackController
    private lateinit var watcher: EpisodePlaybackFailureWatcher
    private val collectorScope = CoroutineScope(testDispatcher)
    private var failureCount = 0

    @BeforeTest
    fun setUp() {
        controller = FakeEpisodePlaybackController()
        watcher = EpisodePlaybackFailureWatcher(controller)
        collectorScope.launch { watcher.observeFailures().collect { failureCount++ } }
    }

    @AfterTest
    fun tearDown() {
        collectorScope.cancel()
    }

    @Test
    fun `GIVEN a watched episode WHEN it fails with no connection THEN reports the failure once`() =
        runTest(testDispatcher) {
            // Given
            watcher.watch(
                bookId = BookId.GEN,
                episodeNumber = 1,
            )

            // When
            setFailedSession(
                bookId = BookId.GEN,
                failure = EpisodeFailureModel.NO_CONNECTION,
            )
            setFailedSession(
                bookId = BookId.GEN,
                failure = EpisodeFailureModel.NO_CONNECTION,
                positionSeconds = 1,
            )

            // Then
            assertEquals(1, failureCount)
        }

    @Test
    fun `GIVEN a watched episode WHEN it is not found THEN reports the failure`() = runTest(testDispatcher) {
        // Given
        watcher.watch(
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // When
        setFailedSession(
            bookId = BookId.GEN,
            failure = EpisodeFailureModel.NOT_FOUND,
        )

        // Then
        assertEquals(1, failureCount)
    }

    @Test
    fun `GIVEN a watched episode WHEN it fails for another reason THEN reports nothing`() = runTest(testDispatcher) {
        // Given
        watcher.watch(
            bookId = BookId.GEN,
            episodeNumber = 1,
        )

        // When
        setFailedSession(
            bookId = BookId.GEN,
            failure = EpisodeFailureModel.LOGIN_REQUIRED,
        )

        // Then
        assertEquals(0, failureCount)
    }

    @Test
    fun `GIVEN an episode of another book watched WHEN this one fails THEN reports nothing`() =
        runTest(testDispatcher) {
            // Given
            watcher.watch(
                bookId = BookId.EXO,
                episodeNumber = 1,
            )

            // When
            setFailedSession(
                bookId = BookId.GEN,
                failure = EpisodeFailureModel.NO_CONNECTION,
            )

            // Then
            assertEquals(0, failureCount)
        }

    @Test
    fun `GIVEN nothing watched WHEN an episode fails THEN reports nothing`() = runTest(testDispatcher) {
        // When
        setFailedSession(
            bookId = BookId.GEN,
            failure = EpisodeFailureModel.UNAVAILABLE,
        )

        // Then
        assertEquals(0, failureCount)
    }

    private fun setFailedSession(
        bookId: BookId,
        failure: EpisodeFailureModel,
        positionSeconds: Int = 0,
    ) {
        controller.setSession(
            session(
                bookId = bookId,
                episode = 1,
                status = EpisodePlaybackStatusModel.UNAVAILABLE,
                failure = failure,
                position = positionSeconds.seconds,
            ),
        )
    }
}
