package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
internal class StartStoreUpdateTest {
    private val longDownload = 3.hours
    private val testScope = TestScope()
    private val shownRequests = mutableListOf<StoreRequest>()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private lateinit var queue: StoreRequestQueue
    private lateinit var startStoreUpdate: StartStoreUpdate

    @BeforeTest
    fun setUp() {
        queue = StoreRequestQueue()
        startStoreUpdate = StartStoreUpdate(
            queue = queue,
            trackEvent = TrackEvent { name, params -> trackedEvents += name to params },
            scope = testScope.backgroundScope,
        )
        testScope.backgroundScope.launch { queue.requests.collect(shownRequests::add) }
        testScope.runCurrent()
    }

    @Test
    fun `GIVEN an app that has not answered WHEN starting THEN it returns right away with the update asked for`() =
        testScope.runTest {
            // When
            start()

            // Then
            assertEquals(0, currentTime)
            assertIs<StoreRequest.Update>(shownRequests.single())
        }

    @Test
    fun `GIVEN a download that goes on WHEN time goes by THEN nothing is tracked`() = testScope.runTest {
        // Given
        start()

        // When
        delay(longDownload)

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a download that goes on WHEN starting again THEN the app is not asked again`() = testScope.runTest {
        // Given
        start()

        // When
        start()

        // Then
        assertEquals(1, shownRequests.size)
    }

    @Test
    fun `GIVEN an update started twice at once WHEN the app gets the requests THEN there is only one`() =
        testScope.runTest {
            // Given
            startStoreUpdate()
            startStoreUpdate()

            // When
            runCurrent()

            // Then
            assertEquals(1, shownRequests.size)
        }

    @Test
    fun `GIVEN an update started twice WHEN its download finishes THEN the install is tracked once`() =
        testScope.runTest {
            // Given
            start()
            start()

            // When
            answerLast(StoreUpdateDownload.Downloaded)

            // Then
            assertEquals(listOf(INSTALL_STARTED to emptyMap<String, Any>()), trackedEvents.toList())
        }

    @Test
    fun `GIVEN a download of hours WHEN it finishes THEN the install is tracked`() = testScope.runTest {
        // Given
        start()
        delay(longDownload)

        // When
        answerLast(StoreUpdateDownload.Downloaded)

        // Then
        assertEquals(listOf(INSTALL_STARTED to emptyMap<String, Any>()), trackedEvents.toList())
    }

    @Test
    fun `GIVEN a download WHEN it fails THEN the failure is tracked once`() = testScope.runTest {
        // Given
        start()

        // When
        answerLast(StoreUpdateDownload.Failed)

        // Then
        assertEquals(listOf(DOWNLOAD_FAILED to emptyMap<String, Any>()), trackedEvents.toList())
    }

    @Test
    fun `GIVEN a download WHEN the person declines it THEN nothing is tracked`() = testScope.runTest {
        // Given
        start()

        // When
        answerLast(StoreUpdateDownload.Declined)

        // Then
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a download that finished WHEN starting again THEN the app is asked again`() = testScope.runTest {
        // Given
        start()
        answerLast(StoreUpdateDownload.Downloaded)

        // When
        start()

        // Then
        assertEquals(2, shownRequests.size)
    }

    @Test
    fun `GIVEN a download that failed WHEN starting again THEN the app is asked again`() = testScope.runTest {
        // Given
        start()
        answerLast(StoreUpdateDownload.Failed)

        // When
        start()

        // Then
        assertEquals(2, shownRequests.size)
    }

    @Test
    fun `GIVEN a download that was declined WHEN starting again THEN the app is asked again`() = testScope.runTest {
        // Given
        start()
        answerLast(StoreUpdateDownload.Declined)

        // When
        start()

        // Then
        assertEquals(2, shownRequests.size)
    }

    @Test
    fun `GIVEN a download that failed WHEN the next one finishes THEN each is tracked once`() = testScope.runTest {
        // Given
        start()
        answerLast(StoreUpdateDownload.Failed)
        start()

        // When
        answerLast(StoreUpdateDownload.Downloaded)

        // Then
        assertEquals(
            listOf(
                DOWNLOAD_FAILED to emptyMap<String, Any>(),
                INSTALL_STARTED to emptyMap(),
            ),
            trackedEvents.toList(),
        )
    }

    @Test
    fun `GIVEN an answer of another kind WHEN starting again THEN the app is asked again and nothing was tracked`() =
        testScope.runTest {
            // Given
            start()
            queue.answer(
                StoreAnswer.Review(
                    id = shownRequests.last().id,
                    wasShown = true,
                ),
            )
            runCurrent()

            // When
            start()

            // Then
            assertEquals(2, shownRequests.size)
            assertTrue(trackedEvents.isEmpty())
        }

    private suspend fun TestScope.start() {
        startStoreUpdate()
        runCurrent()
    }

    private fun TestScope.answerLast(result: StoreUpdateDownload) {
        queue.answer(
            StoreAnswer.Update(
                id = shownRequests.last().id,
                result = result,
            ),
        )
        runCurrent()
    }

    // The names as the analytics docs have them, so a renamed constant fails here.
    private companion object {
        const val INSTALL_STARTED = "update_install_started"
        const val DOWNLOAD_FAILED = "update_download_failed"
    }
}
