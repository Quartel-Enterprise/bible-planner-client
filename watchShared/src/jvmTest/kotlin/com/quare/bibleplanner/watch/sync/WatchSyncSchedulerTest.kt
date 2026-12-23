package com.quare.bibleplanner.watch.sync

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class WatchSyncSchedulerTest {
    private val firstRetryDelay = 30.seconds
    private val isOnline = MutableStateFlow(true)
    private var syncCount = 0
    private var sync: suspend () -> SyncOnceResult = { SyncOnceResult.COMPLETED }
    private lateinit var scheduler: WatchSyncScheduler

    @Test
    fun `GIVEN no request WHEN the app starts THEN nothing syncs`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(0, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a connection WHEN a sync is requested THEN it runs once and nothing is pending`() = runTest {
        // Given
        prepareScenario()

        // When
        scheduler()
        runCurrent()

        // Then
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN no connection WHEN a sync is requested THEN it waits for the network`() = runTest {
        // Given
        isOnline.value = false
        prepareScenario()

        // When
        scheduler()
        runCurrent()
        val countOffline = syncCount
        val isPendingOffline = scheduler.isPending
        isOnline.value = true
        runCurrent()

        // Then
        assertEquals(0, countOffline)
        assertTrue(isPendingOffline)
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync that fails WHEN time passes THEN it tries again until one completes`() = runTest {
        // Given
        sync = { if (syncCount < 3) SyncOnceResult.FAILED else SyncOnceResult.COMPLETED }
        prepareScenario()

        // When
        scheduler()
        runCurrent()
        val isPendingAfterFailure = scheduler.isPending
        advanceTimeBy(10.minutes)

        // Then
        assertTrue(isPendingAfterFailure)
        assertEquals(3, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync that throws WHEN time passes THEN it tries again`() = runTest {
        // Given
        sync = { if (syncCount == 1) error("sync failed") else SyncOnceResult.COMPLETED }
        prepareScenario()

        // When
        scheduler()
        advanceTimeBy(10.minutes)

        // Then
        assertEquals(2, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN nobody signed in WHEN a sync is requested THEN it never tries again`() = runTest {
        // Given
        sync = { SyncOnceResult.NOT_SIGNED_IN }
        prepareScenario()

        // When
        scheduler()
        advanceTimeBy(10.minutes)

        // Then
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN an app that just started WHEN no sync ended yet THEN marks may still be unsent`() = runTest {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertFalse(scheduler.isPending)
        assertFalse(scheduler.hasSentEverything)
    }

    @Test
    fun `GIVEN a sync that ended WHEN another one waits for the network THEN everything is sent only until then`() =
        runTest {
            // Given
            prepareScenario()
            scheduler()
            runCurrent()
            val hasSentAfterSync = scheduler.hasSentEverything

            // When
            isOnline.value = false
            scheduler()
            runCurrent()

            // Then
            assertTrue(hasSentAfterSync)
            assertFalse(scheduler.hasSentEverything)
        }

    @Test
    fun `GIVEN a sync under way WHEN another is requested THEN it replaces the first`() = runTest {
        // Given
        sync = { if (syncCount == 1) awaitCancellation() else SyncOnceResult.COMPLETED }
        prepareScenario()
        scheduler()
        runCurrent()

        // When
        scheduler()
        runCurrent()

        // Then
        assertEquals(2, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a connection WHEN syncing in the background THEN says it completed`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = scheduler.syncInBackground()

        // Then
        assertEquals(SyncOnceResult.COMPLETED, result)
        assertEquals(1, syncCount)
    }

    @Test
    fun `GIVEN nobody signed in WHEN syncing in the background THEN says so with nothing pending`() = runTest {
        // Given
        sync = { SyncOnceResult.NOT_SIGNED_IN }
        prepareScenario()

        // When
        val result = scheduler.syncInBackground()

        // Then
        assertEquals(SyncOnceResult.NOT_SIGNED_IN, result)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync in the background that completed WHEN a later one fails THEN its result stays the same`() =
        runTest {
            // Given
            sync = { if (syncCount == 1) SyncOnceResult.COMPLETED else SyncOnceResult.FAILED }
            prepareScenario()

            // When
            val result = scheduler.syncInBackground()
            val laterResult = scheduler.syncInBackground()

            // Then
            assertEquals(SyncOnceResult.COMPLETED, result)
            assertEquals(SyncOnceResult.FAILED, laterResult)
        }

    @Test
    fun `GIVEN no connection WHEN syncing in the background THEN gives up with the sync still pending`() = runTest {
        // Given
        isOnline.value = false
        prepareScenario()

        // When
        val result = scheduler.syncInBackground()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertTrue(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync that fails WHEN syncing in the background THEN gives up at once with it still pending`() =
        runTest {
            // Given
            sync = { SyncOnceResult.FAILED }
            prepareScenario()

            // When
            val result = scheduler.syncInBackground()

            // Then
            assertEquals(SyncOnceResult.FAILED, result)
            assertTrue(scheduler.isPending)
            assertEquals(0, currentTime)
        }

    @Test
    fun `GIVEN nothing pending WHEN a refresh is requested THEN it syncs once`() = runTest {
        // Given
        prepareScenario()

        // When
        scheduler.requestUnlessPending()
        runCurrent()

        // Then
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync under way WHEN a refresh is requested THEN the sync goes on until it ends`() = runTest {
        // Given
        val syncEnd = CompletableDeferred<SyncOnceResult>()
        sync = { syncEnd.await() }
        prepareScenario()
        scheduler()
        runCurrent()

        // When
        scheduler.requestUnlessPending()
        runCurrent()
        syncEnd.complete(SyncOnceResult.COMPLETED)
        runCurrent()

        // Then
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync just requested WHEN a refresh is requested at once THEN only one sync runs`() = runTest {
        // Given
        prepareScenario()
        scheduler()

        // When
        scheduler.requestUnlessPending()
        runCurrent()

        // Then
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync waiting to try again WHEN a refresh is requested THEN it keeps the time of its next try`() =
        runTest {
            // Given
            sync = { if (syncCount == 1) SyncOnceResult.FAILED else SyncOnceResult.COMPLETED }
            prepareScenario()
            scheduler()
            advanceTimeBy(firstRetryDelay - 1.seconds)

            // When
            scheduler.requestUnlessPending()
            runCurrent()
            val countBeforeRetry = syncCount
            advanceTimeBy(2.seconds)

            // Then
            assertEquals(1, countBeforeRetry)
            assertEquals(2, syncCount)
            assertFalse(scheduler.isPending)
        }

    @Test
    fun `GIVEN a sync waiting for the network WHEN a refresh is requested THEN one sync runs once online`() = runTest {
        // Given
        isOnline.value = false
        prepareScenario()
        scheduler()
        runCurrent()

        // When
        scheduler.requestUnlessPending()
        isOnline.value = true
        runCurrent()

        // Then
        assertEquals(1, syncCount)
        assertFalse(scheduler.isPending)
    }

    @Test
    fun `GIVEN a sync that ended WHEN a refresh is requested THEN another one runs`() = runTest {
        // Given
        prepareScenario()
        scheduler.requestUnlessPending()
        runCurrent()

        // When
        scheduler.requestUnlessPending()
        runCurrent()

        // Then
        assertEquals(2, syncCount)
        assertFalse(scheduler.isPending)
    }

    private fun TestScope.prepareScenario() {
        scheduler = WatchSyncScheduler(
            coroutineScope = backgroundScope,
            refreshWatchData = {
                syncCount++
                sync()
            },
            networkConnectivityObserver = { isOnline },
        )
    }
}
