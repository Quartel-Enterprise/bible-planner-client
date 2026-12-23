package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class KeepWatchSyncedUseCaseTest {
    private val appForegroundStateHolder = AppForegroundStateHolder()
    private var scheduledSyncs = 0

    @Test
    fun `GIVEN a process started in the background WHEN keeping it synced THEN schedules nothing`() = runTest {
        // Given
        appForegroundStateHolder.onBackgrounded()

        // When
        keepSynced()

        // Then
        assertEquals(0, scheduledSyncs)
    }

    @Test
    fun `GIVEN the app closed WHEN it opens THEN schedules a sync`() = runTest {
        // Given
        keepSynced()

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(1, scheduledSyncs)
    }

    @Test
    fun `GIVEN the app left for the watch face WHEN it comes back THEN schedules another sync`() = runTest {
        // Given
        appForegroundStateHolder.onForegrounded()
        keepSynced()
        appForegroundStateHolder.onBackgrounded()
        runCurrent()

        // When
        appForegroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(2, scheduledSyncs)
    }

    private fun TestScope.keepSynced() {
        val keepWatchSynced = KeepWatchSyncedUseCase(
            appForegroundStateHolder = appForegroundStateHolder,
            scheduleWatchSync = { scheduledSyncs++ },
        )
        backgroundScope.launch { keepWatchSynced() }
        runCurrent()
    }
}
