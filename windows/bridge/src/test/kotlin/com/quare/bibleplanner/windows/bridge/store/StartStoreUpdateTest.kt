package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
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
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class StartStoreUpdateTest {
    private val longDownload = 3.hours
    private val longWait = 5.hours
    private val aFewSeconds = 5.seconds
    private val testScope = TestScope()
    private val shownRequests = mutableListOf<StoreRequest>()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private val appForegroundStateHolder = AppForegroundStateHolder()
    private var isWorkInProgress = false
    private lateinit var queue: StoreRequestQueue
    private lateinit var startStoreUpdate: StartStoreUpdate

    @BeforeTest
    fun setUp() {
        queue = StoreRequestQueue()
        startStoreUpdate = StartStoreUpdate(
            queue = queue,
            isBackgroundWorkInProgress = { isWorkInProgress },
            appForegroundStateHolder = appForegroundStateHolder,
            trackEvent = { name, params -> trackedEvents += name to params },
            scope = testScope.backgroundScope,
        )
        appForegroundStateHolder.onForegrounded()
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
    fun `GIVEN a download WHEN it fails THEN the failure is tracked once and nothing is installed`() =
        testScope.runTest {
            // Given
            start()

            // When
            answerLast(StoreUpdateDownload.Failed)
            delay(longWait)

            // Then
            assertEquals(listOf(DOWNLOAD_FAILED to emptyMap<String, Any>()), trackedEvents.toList())
            assertOnlyTheUpdateWasAskedFor()
        }

    @Test
    fun `GIVEN a download WHEN the person declines it THEN nothing is tracked or installed`() = testScope.runTest {
        // Given
        start()

        // When
        answerLast(StoreUpdateDownload.Declined)
        delay(longWait)

        // Then
        assertTrue(trackedEvents.isEmpty())
        assertOnlyTheUpdateWasAskedFor()
    }

    @Test
    fun `GIVEN a window in view and no work WHEN the download ends THEN the install is asked for right away`() =
        testScope.runTest {
            // Given
            start()

            // When
            answerLast(StoreUpdateDownload.Downloaded)

            // Then
            assertTheInstallWasAskedForOnce()
            assertEquals(0, currentTime)
        }

    @Test
    fun `GIVEN a minimized window WHEN hours go by after the download THEN nothing is asked for or tracked`() =
        testScope.runTest {
            // Given
            start()
            appForegroundStateHolder.onBackgrounded()
            answerLast(StoreUpdateDownload.Downloaded)

            // When
            delay(longWait)

            // Then
            assertOnlyTheUpdateWasAskedFor()
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN work in progress WHEN hours go by after the download THEN nothing is asked for or tracked`() =
        testScope.runTest {
            // Given
            start()
            isWorkInProgress = true
            answerLast(StoreUpdateDownload.Downloaded)

            // When
            delay(longWait)

            // Then
            assertOnlyTheUpdateWasAskedFor()
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an update waiting for the window WHEN it comes back to view THEN the install is asked for`() =
        testScope.runTest {
            // Given
            start()
            appForegroundStateHolder.onBackgrounded()
            answerLast(StoreUpdateDownload.Downloaded)
            delay(longWait)

            // When
            appForegroundStateHolder.onForegrounded()
            delay(aFewSeconds)

            // Then
            assertTheInstallWasAskedForOnce()
        }

    @Test
    fun `GIVEN an update waiting for work to end WHEN it ends THEN the install is asked for`() = testScope.runTest {
        // Given
        start()
        isWorkInProgress = true
        answerLast(StoreUpdateDownload.Downloaded)
        delay(longWait)

        // When
        isWorkInProgress = false
        delay(aFewSeconds)

        // Then
        assertTheInstallWasAskedForOnce()
    }

    // Waiting for one condition and then for the other would install in the next two.
    @Test
    fun `GIVEN an update waiting for work to end WHEN it ends with the window minimized THEN it still waits`() =
        testScope.runTest {
            // Given
            start()
            isWorkInProgress = true
            answerLast(StoreUpdateDownload.Downloaded)
            delay(aFewSeconds)

            // When
            appForegroundStateHolder.onBackgrounded()
            isWorkInProgress = false
            delay(longWait)

            // Then
            assertOnlyTheUpdateWasAskedFor()
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an update waiting for the window WHEN it comes back with work in progress THEN it still waits`() =
        testScope.runTest {
            // Given
            start()
            appForegroundStateHolder.onBackgrounded()
            answerLast(StoreUpdateDownload.Downloaded)
            delay(aFewSeconds)

            // When
            isWorkInProgress = true
            appForegroundStateHolder.onForegrounded()
            delay(longWait)

            // Then
            assertOnlyTheUpdateWasAskedFor()
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a downloaded update that waits WHEN starting again THEN the app is not asked again`() =
        testScope.runTest {
            // Given
            start()
            appForegroundStateHolder.onBackgrounded()
            answerLast(StoreUpdateDownload.Downloaded)

            // When
            start()

            // Then
            assertOnlyTheUpdateWasAskedFor()
        }

    @Test
    fun `GIVEN an update started again while it waited WHEN the window is back THEN one install is asked for`() =
        testScope.runTest {
            // Given
            start()
            appForegroundStateHolder.onBackgrounded()
            answerLast(StoreUpdateDownload.Downloaded)
            start()

            // When
            appForegroundStateHolder.onForegrounded()
            delay(longWait)

            // Then
            assertTheInstallWasAskedForOnce()
        }

    @Test
    fun `GIVEN an install asked for WHEN starting again hours later THEN nothing else is asked for or tracked`() =
        testScope.runTest {
            // Given
            start()
            answerLast(StoreUpdateDownload.Downloaded)
            delay(longWait)

            // When
            start()

            // Then
            assertTheInstallWasAskedForOnce()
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

    private fun assertOnlyTheUpdateWasAskedFor() {
        assertIs<StoreRequest.Update>(shownRequests.single())
    }

    private fun assertTheInstallWasAskedForOnce() {
        assertEquals(
            listOf(StoreRequest.Update::class, StoreRequest.Install::class),
            shownRequests.map { request -> request::class },
        )
        assertEquals(listOf(INSTALL_STARTED to emptyMap<String, Any>()), trackedEvents.toList())
    }

    // The names as the analytics docs have them, so a renamed constant fails here.
    private companion object {
        const val INSTALL_STARTED = "update_install_started"
        const val DOWNLOAD_FAILED = "update_download_failed"
    }
}
