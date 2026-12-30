package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class SnapshotPullerTest {
    private val trackedEvents = mutableListOf<String>()
    private val appliedNames = mutableListOf<String>()
    private lateinit var puller: SnapshotPuller

    @Test
    fun `GIVEN all pulls succeed WHEN pulling THEN tracks a single sync_completed`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(name = "first"),
            ScriptedSynchronizer(name = "second"),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_COMPLETED), trackedEvents)
    }

    @Test
    fun `GIVEN one fetch fails WHEN pulling THEN tracks a single sync_failed`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(name = "first"),
            ScriptedSynchronizer(
                name = "second",
                shouldFailFetch = true,
            ),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    @Test
    fun `GIVEN one apply fails WHEN pulling THEN tracks a single sync_failed`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "first",
                shouldFailApply = true,
            ),
            ScriptedSynchronizer(name = "second"),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    @Test
    fun `GIVEN every fetch fails WHEN pulling THEN tracks a single sync_failed`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "first",
                shouldFailFetch = true,
            ),
            ScriptedSynchronizer(
                name = "second",
                shouldFailFetch = true,
            ),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    @Test
    fun `GIVEN an early fetch failure WHEN pulling THEN the remaining snapshots are still applied`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "failing",
                shouldFailFetch = true,
            ),
            ScriptedSynchronizer(name = "succeeding"),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(listOf("succeeding"), appliedNames)
    }

    @Test
    fun `GIVEN an early apply failure WHEN pulling THEN the remaining snapshots are still applied`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "failing",
                shouldFailApply = true,
            ),
            ScriptedSynchronizer(name = "succeeding"),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(listOf("succeeding"), appliedNames)
    }

    @Test
    fun `GIVEN slow fetches WHEN pulling THEN they run concurrently`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "first",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            ),
            ScriptedSynchronizer(
                name = "second",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            ),
            ScriptedSynchronizer(
                name = "third",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            ),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertEquals(FETCH_DELAY_MILLIS, currentTime)
        assertEquals(listOf("first", "second", "third"), appliedNames)
    }

    @Test
    fun `GIVEN fetches finishing out of order WHEN pulling THEN snapshots are applied in registration order`() =
        runTest {
            // Given
            prepareScenario(
                ScriptedSynchronizer(
                    name = "chapters",
                    fetchDelayMillis = FETCH_DELAY_MILLIS * 2,
                ),
                ScriptedSynchronizer(
                    name = "verses",
                    fetchDelayMillis = FETCH_DELAY_MILLIS,
                ),
            )

            // When
            puller.fetchAndApplyAll()

            // Then
            assertEquals(listOf("chapters", "verses"), appliedNames)
        }

    @Test
    fun `GIVEN a pull WHEN applying THEN every fetch completes before the first apply`() = runTest {
        // Given
        val events = mutableListOf<String>()
        prepareScenario(
            ScriptedSynchronizer(
                name = "first",
                events = events,
            ),
            ScriptedSynchronizer(
                name = "second",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
                events = events,
            ),
        )

        // When
        puller.fetchAndApplyAll()

        // Then
        assertTrue(events.indexOf("fetched:second") < events.indexOf("applied:first"))
    }

    @Test
    fun `GIVEN every fetch and apply succeed WHEN pulling THEN returns true`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(name = "first"),
            ScriptedSynchronizer(name = "second"),
        )

        // When
        val isComplete = puller.fetchAndApplyAll()

        // Then
        assertTrue(isComplete)
    }

    @Test
    fun `GIVEN one fetch fails WHEN pulling THEN returns false and still applies the rest`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "failing",
                shouldFailFetch = true,
            ),
            ScriptedSynchronizer(name = "succeeding"),
        )

        // When
        val isComplete = puller.fetchAndApplyAll()

        // Then
        assertFalse(isComplete)
        assertEquals(listOf("succeeding"), appliedNames)
    }

    @Test
    fun `GIVEN one apply fails WHEN pulling THEN returns false and still applies the rest`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "failing",
                shouldFailApply = true,
            ),
            ScriptedSynchronizer(name = "succeeding"),
        )

        // When
        val isComplete = puller.fetchAndApplyAll()

        // Then
        assertFalse(isComplete)
        assertEquals(listOf("succeeding"), appliedNames)
    }

    @Test
    fun `GIVEN no datasets WHEN pulling THEN returns true`() = runTest {
        // Given
        prepareScenario()

        // When
        val isComplete = puller.fetchAndApplyAll()

        // Then
        assertTrue(isComplete)
    }

    @Test
    fun `GIVEN a fetch the caller does not trust WHEN pulling THEN applies nothing and tracks a single sync_failed`() =
        runTest {
            // Given
            prepareScenario(
                ScriptedSynchronizer(name = "first"),
                ScriptedSynchronizer(name = "second"),
            )

            // When
            val isComplete = puller.fetchAndApplyAll(isFetchTrusted = { false })

            // Then
            assertFalse(isComplete)
            assertEquals(emptyList(), appliedNames)
            assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
        }

    // A timeout is a cancellation, so it doesn't fail the way another error of the dataset does.
    @Test
    fun `GIVEN a fetch that times out WHEN pulling THEN applies the rest and tracks a single sync_failed`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "timing-out",
                shouldTimeOutFetch = true,
            ),
            ScriptedSynchronizer(name = "succeeding"),
        )

        // When
        val isComplete = puller.fetchAndApplyAll()

        // Then
        assertFalse(isComplete)
        assertEquals(listOf("succeeding"), appliedNames)
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    @Test
    fun `GIVEN an apply that times out WHEN pulling THEN applies the rest and tracks a single sync_failed`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "timing-out",
                shouldTimeOutApply = true,
            ),
            ScriptedSynchronizer(name = "succeeding"),
        )

        // When
        val isComplete = puller.fetchAndApplyAll()

        // Then
        assertFalse(isComplete)
        assertEquals(listOf("succeeding"), appliedNames)
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    @Test
    fun `GIVEN the time limit of the caller WHEN it ends during a pull THEN it is not a failed dataset`() = runTest {
        // Given
        prepareScenario(
            ScriptedSynchronizer(
                name = "slow",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            ),
        )

        // When
        val isComplete = withTimeoutOrNull(FETCH_DELAY_MILLIS / 2) { puller.fetchAndApplyAll() }

        // Then
        assertNull(isComplete)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a pull still fetching WHEN another starts THEN they take turns`() = runTest {
        // Given
        val events = mutableListOf<String>()
        prepareScenario(
            ScriptedSynchronizer(
                name = "only",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
                events = events,
            ),
        )

        // When
        List(2) { launch { puller.fetchAndApplyAll() } }.joinAll()

        // Then
        assertEquals(listOf("fetched:only", "applied:only", "fetched:only", "applied:only"), events)
        assertEquals(FETCH_DELAY_MILLIS * 2, currentTime)
    }

    @Test
    fun `GIVEN a pull still fetching WHEN the local data is cleared THEN nothing lands after it`() = runTest {
        // Given
        val events = mutableListOf<String>()
        prepareScenario(
            ScriptedSynchronizer(
                name = "only",
                fetchDelayMillis = FETCH_DELAY_MILLIS,
                events = events,
            ),
        )
        launch { puller.fetchAndApplyAll() }
        runCurrent()

        // When
        puller.clearLocal()

        // Then
        assertEquals(listOf("fetched:only", "applied:only", "cleared:only"), events)
    }

    @Test
    fun `GIVEN two snapshots WHEN pulling THEN each one writes through the database transaction it is handed`() =
        runTest {
            // Given
            val events = mutableListOf<String>()
            prepareScenario(
                ScriptedSynchronizer(
                    name = "first",
                    events = events,
                ),
                ScriptedSynchronizer(
                    name = "second",
                    events = events,
                ),
                events = events,
            )

            // When
            puller.fetchAndApplyAll()

            // Then
            assertEquals(
                listOf(
                    "fetched:first",
                    "fetched:second",
                    "transaction began",
                    "applied:first",
                    "transaction ended",
                    "transaction began",
                    "applied:second",
                    "transaction ended",
                ),
                events,
            )
        }

    private fun prepareScenario(
        vararg synchronizers: ScriptedSynchronizer,
        events: MutableList<String> = mutableListOf(),
    ) {
        synchronizers.forEach { it.appliedNames = appliedNames }
        puller = SnapshotPuller(
            synchronizers = synchronizers.toList(),
            runInTransaction = { block ->
                events += "transaction began"
                block()
                events += "transaction ended"
            },
            trackEvent = { name, _ -> trackedEvents += name },
        )
    }

    private companion object {
        const val FETCH_DELAY_MILLIS = 1_000L
    }
}

private class ScriptedSynchronizer(
    private val name: String,
    private val shouldFailFetch: Boolean = false,
    private val shouldFailApply: Boolean = false,
    private val shouldTimeOutFetch: Boolean = false,
    private val shouldTimeOutApply: Boolean = false,
    private val fetchDelayMillis: Long = 0L,
    private val events: MutableList<String> = mutableListOf(),
) : Synchronizer {
    var appliedNames: MutableList<String> = mutableListOf()

    override suspend fun seed(now: Long) {}

    override suspend fun runPushLoop() {}

    override suspend fun pushPendingOnce() {}

    override suspend fun observeRealtime() {}

    override suspend fun fetchSnapshot(): FetchedSnapshot {
        delay(fetchDelayMillis)
        if (shouldTimeOutFetch) {
            timeOut()
        }
        if (shouldFailFetch) {
            error("fetch failed")
        }
        events += "fetched:$name"
        return FetchedSnapshot { runInTransaction ->
            runInTransaction {
                if (shouldTimeOutApply) {
                    timeOut()
                }
                if (shouldFailApply) {
                    error("apply failed")
                }
                events += "applied:$name"
                appliedNames += name
            }
        }
    }

    override suspend fun clearLocal() {
        events += "cleared:$name"
    }

    private suspend fun timeOut() {
        withTimeout(TIMEOUT_MILLIS) { awaitCancellation() }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 1_000L
    }
}
