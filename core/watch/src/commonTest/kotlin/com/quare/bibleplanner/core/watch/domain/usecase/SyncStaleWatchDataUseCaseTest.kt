package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.fake.FakeWatchSyncRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

internal class SyncStaleWatchDataUseCaseTest {
    private val now = 1_700_000_000_000L

    private var scheduledSyncs = 0
    private lateinit var useCase: SyncStaleWatchDataUseCase

    @Test
    fun `GIVEN a watch that never synced WHEN checking its data THEN asks for a sync`() = runTest {
        // Given
        prepareScenario(lastSyncAge = null)

        // When
        useCase()

        // Then
        assertEquals(1, scheduledSyncs)
    }

    @Test
    fun `GIVEN a last sync of 45 minutes ago WHEN checking its data THEN asks for a sync`() = runTest {
        // Given
        prepareScenario(lastSyncAge = 45.minutes)

        // When
        useCase()

        // Then
        assertEquals(1, scheduledSyncs)
    }

    @Test
    fun `GIVEN a last sync of days ago WHEN checking its data THEN asks for a sync`() = runTest {
        // Given
        prepareScenario(lastSyncAge = 3.days)

        // When
        useCase()

        // Then
        assertEquals(1, scheduledSyncs)
    }

    @Test
    fun `GIVEN a last sync dated after now WHEN checking its data THEN asks for a sync`() = runTest {
        // Given
        prepareScenario(lastSyncAge = -1.days)

        // When
        useCase()

        // Then
        assertEquals(1, scheduledSyncs)
    }

    @Test
    fun `GIVEN a last sync just under 45 minutes old WHEN checking its data THEN asks for none`() = runTest {
        // Given
        prepareScenario(lastSyncAge = 45.minutes - 1.milliseconds)

        // When
        useCase()

        // Then
        assertEquals(0, scheduledSyncs)
    }

    private fun prepareScenario(lastSyncAge: Duration?) {
        useCase = SyncStaleWatchDataUseCase(
            watchSyncRepository = FakeWatchSyncRepository(
                lastSyncTimestamp = lastSyncAge?.let { age -> now - age.inWholeMilliseconds },
            ),
            currentTimestampProvider = { now },
            scheduleStaleWatchSync = { scheduledSyncs++ },
        )
    }
}
