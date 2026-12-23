package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.sync.testing.FakeSyncOnce
import com.quare.bibleplanner.core.watch.fake.FakeWatchSyncRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class RefreshWatchDataUseCaseTest {
    private val previousSync = 1_000L
    private val now = 2_000L

    private lateinit var syncOnce: FakeSyncOnce
    private lateinit var watchSyncRepository: FakeWatchSyncRepository
    private lateinit var useCase: RefreshWatchDataUseCase

    @Test
    fun `GIVEN a sync that completes WHEN refreshing THEN returns it and records when it happened`() = runTest {
        // Given
        prepareScenario(result = SyncOnceResult.COMPLETED)

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.COMPLETED, result)
        assertEquals(now, watchSyncRepository.lastSyncTimestamp.value)
        assertEquals(1, syncOnce.callCount)
    }

    @Test
    fun `GIVEN a sync that fails WHEN refreshing THEN returns the failure and keeps the previous time`() = runTest {
        // Given
        prepareScenario(result = SyncOnceResult.FAILED)

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertEquals(previousSync, watchSyncRepository.lastSyncTimestamp.value)
        assertEquals(1, syncOnce.callCount)
    }

    @Test
    fun `GIVEN nobody signed in WHEN refreshing THEN says so and keeps the previous time`() = runTest {
        // Given
        prepareScenario(result = SyncOnceResult.NOT_SIGNED_IN)

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.NOT_SIGNED_IN, result)
        assertEquals(previousSync, watchSyncRepository.lastSyncTimestamp.value)
        assertEquals(1, syncOnce.callCount)
    }

    private fun prepareScenario(result: SyncOnceResult) {
        syncOnce = FakeSyncOnce(result)
        watchSyncRepository = FakeWatchSyncRepository(previousSync)
        useCase = RefreshWatchDataUseCase(
            syncOnce = syncOnce,
            watchSyncRepository = watchSyncRepository,
            currentTimestampProvider = { now },
        )
    }
}
