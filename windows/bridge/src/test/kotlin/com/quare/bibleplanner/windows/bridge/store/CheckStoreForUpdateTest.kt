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
    fun `GIVEN a check WHEN its update comes without a version THEN it has the running one as id and no name`() =
        runTest {
            // Given
            prepareScenario()
            val availability = check()

            // When
            answerLast(
                result = StoreUpdateCheck.Available,
                version = null,
            )

            // Then
            assertEquals<UpdateAvailability>(
                UpdateAvailability.Available(
                    versionId = RUNNING_VERSION,
                    versionName = null,
                ),
                availability.await(),
            )
        }

    @Test
    fun `GIVEN an update without a version WHEN the updated app finds another THEN its id is newer`() = runTest {
        // Given
        prepareScenario()
        val previousId = getIdOfUpdateWithoutVersion()
        prepareScenario(runningVersion = NEXT_VERSION)

        // When
        val id = getIdOfUpdateWithoutVersion()

        // Then
        assertTrue(
            VersionComparator.compare(
                v1 = id,
                v2 = previousId,
            ) > 0,
        )
    }

    @Test
    fun `GIVEN an update without a version WHEN the same app finds it again THEN its id is the same`() = runTest {
        // Given
        prepareScenario()
        val previousId = getIdOfUpdateWithoutVersion()

        // When
        val id = getIdOfUpdateWithoutVersion()

        // Then
        assertEquals(previousId, id)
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

    private suspend fun TestScope.getIdOfUpdateWithoutVersion(): String {
        val availability = check()
        answerLast(
            result = StoreUpdateCheck.Available,
            version = null,
        )
        return assertIs<UpdateAvailability.Available>(availability.await()).versionId
    }

    private fun TestScope.prepareScenario(
        isScreenOpen: Boolean = true,
        runningVersion: String = RUNNING_VERSION,
    ) {
        queue = StoreRequestQueue()
        checkStoreForUpdate = CheckStoreForUpdate(
            queue = queue,
            runningVersion = runningVersion,
        )
        if (isScreenOpen) {
            backgroundScope.launch { queue.requests.collect(shownRequests::add) }
            runCurrent()
        }
    }

    private companion object {
        const val RUNNING_VERSION = "2.17.0"
        const val NEXT_VERSION = "2.18.0"
    }
}
