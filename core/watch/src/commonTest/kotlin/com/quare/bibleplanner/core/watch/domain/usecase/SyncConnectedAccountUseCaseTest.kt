package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.fake.FakeWatchAccountRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Two syncs run for an account: its data's and its Bible version's. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncConnectedAccountUseCaseTest {
    private lateinit var accountRepository: FakeWatchAccountRepository
    private lateinit var watchDataLock: WatchDataLock
    private var startedSyncs = 0
    private var runningSyncs = 0

    @Test
    fun `GIVEN every state without a connected account WHEN syncing THEN never starts`() = runTest {
        // Given
        prepareScenario(WatchAccountState.NEVER_CONNECTED)

        // When
        (WatchAccountState.entries - WatchAccountState.CONNECTED).forEach { state ->
            accountRepository.setState(state)
            runCurrent()
        }

        // Then
        assertEquals(0, startedSyncs)
    }

    @Test
    fun `GIVEN a connected account WHEN its session vanishes THEN stops syncing until it connects again`() = runTest {
        // Given
        prepareScenario(WatchAccountState.CONNECTED)
        val syncsBefore = runningSyncs

        // When
        accountRepository.setState(WatchAccountState.INTERRUPTED)
        runCurrent()
        val syncsWhileInterrupted = runningSyncs
        accountRepository.setState(WatchAccountState.CONNECTED)
        runCurrent()

        // Then
        assertEquals(listOf(2, 0, 2), listOf(syncsBefore, syncsWhileInterrupted, runningSyncs))
    }

    @Test
    fun `GIVEN someone waiting to erase the data WHEN the account stops syncing THEN no sync is left by then`() =
        runTest {
            // Given
            prepareScenario(WatchAccountState.CONNECTED)
            val syncsAtErase = mutableListOf<Int>()
            backgroundScope.launch { watchDataLock.hold { syncsAtErase += runningSyncs } }
            runCurrent()
            val erasesWhileSyncing = syncsAtErase.size

            // When
            accountRepository.setState(WatchAccountState.ENDING)
            runCurrent()

            // Then
            assertEquals(0, erasesWhileSyncing)
            assertEquals(listOf(0), syncsAtErase)
        }

    private suspend fun runSync() {
        startedSyncs++
        runningSyncs++
        try {
            awaitCancellation()
        } finally {
            runningSyncs--
        }
    }

    private fun TestScope.prepareScenario(state: WatchAccountState) {
        accountRepository = FakeWatchAccountRepository(state)
        watchDataLock = WatchDataLock()
        val useCase = SyncConnectedAccountUseCase(
            watchAccountRepository = accountRepository,
            observeSync = ::runSync,
            observeSelectedVersionSync = ::runSync,
            watchDataLock = watchDataLock,
        )
        backgroundScope.launch { useCase() }
        runCurrent()
    }
}
