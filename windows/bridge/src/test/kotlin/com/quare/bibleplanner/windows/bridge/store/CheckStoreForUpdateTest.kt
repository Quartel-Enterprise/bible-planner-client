package com.quare.bibleplanner.windows.bridge.store

import com.quare.bibleplanner.core.inappupdate.domain.model.UpdateAvailability
import com.quare.bibleplanner.core.utils.version.VersionComparator
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class CheckStoreForUpdateTest {
    private val timeout = 30.seconds
    private val shownRequests = mutableListOf<StoreRequest>()
    private lateinit var queue: StoreRequestQueue
    private lateinit var checkStoreForUpdate: CheckStoreForUpdate

    @Test
    fun `GIVEN an open screen WHEN checking THEN the app gets one request to check for an update`() = runTest {
        // Given
        prepareScenario()

        // When
        check()

        // Then
        assertIs<StoreRequest.CheckForUpdate>(shownRequests.single())
    }

    @Test
    fun `GIVEN a check WHEN the Store has an update and tells its version THEN the version is its id and its name`() =
        runTest {
            // Given
            prepareScenario()
            val availability = check()

            // When
            answerLast(
                result = StoreUpdateCheck.Available,
                version = "2.18.0",
            )

            // Then
            assertEquals<UpdateAvailability>(
                UpdateAvailability.Available(
                    versionId = "2.18.0",
                    versionName = "2.18.0",
                ),
                availability.await(),
            )
        }

    @Test
    fun `GIVEN a check WHEN the Store has an update without its version THEN it is available with no name`() = runTest {
        // Given
        prepareScenario()
        val availability = check()

        // When
        answerLast(
            result = StoreUpdateCheck.Available,
            version = null,
        )

        // Then
        assertNull(assertIs<UpdateAvailability.Available>(availability.await()).versionName)
    }

    @Test
    fun `GIVEN an update without a version WHEN comparing its id THEN every real version is above it`() = runTest {
        // Given
        prepareScenario()
        val availability = check()
        answerLast(
            result = StoreUpdateCheck.Available,
            version = null,
        )
        val unknownId = assertIs<UpdateAvailability.Available>(availability.await()).versionId
        val realVersions = listOf("0.0.1", "1.0.0", "2.18.0", "2.18.0.0", "2.18.0-beta-1")

        // When
        val comparisons = realVersions.map { version ->
            VersionComparator.compare(
                v1 = version,
                v2 = unknownId,
            )
        }

        // Then
        assertTrue(comparisons.all { comparison -> comparison > 0 })
    }

    @Test
    fun `GIVEN a check WHEN the app is up to date THEN there is no update`() = runTest {
        // Given
        prepareScenario()
        val availability = check()

        // When
        answerLast(
            result = StoreUpdateCheck.UpToDate,
            version = null,
        )

        // Then
        assertEquals(UpdateAvailability.NotAvailable, availability.await())
    }

    @Test
    fun `GIVEN a check WHEN the Store fails THEN the check failed without waiting further`() = runTest {
        // Given
        prepareScenario()
        val availability = check()

        // When
        answerLast(
            result = StoreUpdateCheck.Failed,
            version = null,
        )

        // Then
        assertEquals(UpdateAvailability.CheckFailed, availability.await())
        assertEquals(0, currentTime)
    }

    @Test
    fun `GIVEN a check WHEN the app gives an answer of another kind THEN the check failed`() = runTest {
        // Given
        prepareScenario()
        val availability = check()

        // When
        queue.answer(
            StoreAnswer.Update(
                id = shownRequests.last().id,
                result = StoreUpdateDownload.Downloaded,
            ),
        )

        // Then
        assertEquals(UpdateAvailability.CheckFailed, availability.await())
    }

    @Test
    fun `GIVEN an app that never answers WHEN checking THEN the check failed after the limit`() = runTest {
        // Given
        prepareScenario()

        // When
        val availability = checkStoreForUpdate()

        // Then
        assertEquals(UpdateAvailability.CheckFailed, availability)
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN a screen that never opens WHEN checking THEN the check failed after the limit`() = runTest {
        // Given
        prepareScenario(isScreenOpen = false)

        // When
        val availability = checkStoreForUpdate()

        // Then
        assertEquals(UpdateAvailability.CheckFailed, availability)
        assertEquals(timeout.inWholeMilliseconds, currentTime)
    }

    @Test
    fun `GIVEN a check just before its limit WHEN the app answers THEN the answer counts`() = runTest {
        // Given
        prepareScenario()
        val availability = check()
        delay(timeout - 1.milliseconds)

        // When
        answerLast(
            result = StoreUpdateCheck.UpToDate,
            version = null,
        )

        // Then
        assertEquals(UpdateAvailability.NotAvailable, availability.await())
    }

    @Test
    fun `GIVEN a check that timed out WHEN checking again THEN the app is asked and its answer counts`() = runTest {
        // Given
        prepareScenario()
        checkStoreForUpdate()

        // When
        val availability = check()
        answerLast(
            result = StoreUpdateCheck.UpToDate,
            version = null,
        )

        // Then
        assertEquals(UpdateAvailability.NotAvailable, availability.await())
        assertEquals(2, shownRequests.size)
    }

    private fun TestScope.check(): Deferred<UpdateAvailability> {
        val availability = backgroundScope.async { checkStoreForUpdate() }
        runCurrent()
        return availability
    }

    private fun answerLast(
        result: StoreUpdateCheck,
        version: String?,
    ) {
        queue.answer(
            StoreAnswer.CheckForUpdate(
                id = shownRequests.last().id,
                result = result,
                version = version,
            ),
        )
    }

    private fun TestScope.prepareScenario(isScreenOpen: Boolean = true) {
        queue = StoreRequestQueue()
        checkStoreForUpdate = CheckStoreForUpdate(queue)
        if (isScreenOpen) {
            backgroundScope.launch { queue.requests.collect(shownRequests::add) }
            runCurrent()
        }
    }
}
