package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.watch.domain.model.WatchAccountState
import com.quare.bibleplanner.core.watch.fake.FakeWatchAccountRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class KeepWatchAccountUseCaseTest {
    private val sessionEndedEvent: Pair<String, Map<String, Any>> = "watch_session_ended" to emptyMap()

    private lateinit var settledUserId: MutableSharedFlow<String?>
    private lateinit var accountRepository: FakeWatchAccountRepository
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var useCase: KeepWatchAccountUseCase
    private var wipes = 0

    @Test
    fun `GIVEN a watch nobody connected WHEN someone signs in THEN saves it as connected and erases nothing`() =
        runTest {
            // Given
            prepareScenario(savedState = WatchAccountState.NEVER_CONNECTED)
            keepAccount()

            // When
            changeUserTo(USER_ID)

            // Then
            assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
            assertEquals(0, wipes)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a watch nobody connected WHEN it starts signed out THEN erases nothing and stays never connected`() =
        runTest {
            // Given
            prepareScenario(savedState = WatchAccountState.NEVER_CONNECTED)
            keepAccount()

            // When
            changeUserTo(null)

            // Then
            assertEquals(WatchAccountState.NEVER_CONNECTED, accountRepository.state.value)
            assertEquals(0, wipes)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN a session that ended with the app closed WHEN it starts THEN erases the data and saves the end`() =
        runTest {
            // Given
            prepareScenario(savedState = WatchAccountState.CONNECTED)
            keepAccount()

            // When
            changeUserTo(null)

            // Then
            assertEquals(1, wipes)
            assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
            assertEquals(listOf(sessionEndedEvent), trackedEvents)
        }

    @Test
    fun `GIVEN a connected watch WHEN its session ends with the app open THEN erases the data and saves the end`() =
        runTest {
            // Given
            prepareScenario(savedState = WatchAccountState.NEVER_CONNECTED)
            keepAccount()
            changeUserTo(USER_ID)

            // When
            changeUserTo(null)

            // Then
            assertEquals(1, wipes)
            assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
            assertEquals(listOf(sessionEndedEvent), trackedEvents)
        }

    @Test
    fun `GIVEN a connected watch WHEN its session cannot be renewed for now THEN keeps the data and the account`() =
        runTest {
            // Given
            prepareScenario(savedState = WatchAccountState.CONNECTED)

            // When
            // A session loading or failing to refresh settles on nothing, so there is no value to react to.
            keepAccount()

            // Then
            assertEquals(0, wipes)
            assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN an end already handled WHEN the app starts again THEN does not erase or track it twice`() = runTest {
        // Given
        prepareScenario(savedState = WatchAccountState.ENDED)
        keepAccount()

        // When
        changeUserTo(null)

        // Then
        assertEquals(0, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an ended session WHEN connecting again THEN the end is forgotten`() = runTest {
        // Given
        prepareScenario(savedState = WatchAccountState.ENDED)
        keepAccount()
        changeUserTo(null)

        // When
        changeUserTo(USER_ID)

        // Then
        assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
        assertEquals(0, wipes)
    }

    @Test
    fun `GIVEN a watch connected again WHEN that session ends too THEN erases the data again`() = runTest {
        // Given
        prepareScenario(savedState = WatchAccountState.CONNECTED)
        keepAccount()
        changeUserTo(null)
        changeUserTo(USER_ID)

        // When
        changeUserTo(null)

        // Then
        assertEquals(2, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
        assertEquals(listOf(sessionEndedEvent, sessionEndedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN a session that ended WHEN the data is still being erased THEN does not say it ended yet`() = runTest {
        // Given
        val wipeGate = CompletableDeferred<Unit>()
        prepareScenario(
            savedState = WatchAccountState.CONNECTED,
            onWipe = wipeGate::await,
        )
        keepAccount()

        // When
        changeUserTo(null)

        // Then
        assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN an app that died while erasing the data WHEN it starts again THEN erases it again`() = runTest {
        // Given
        prepareScenario(
            savedState = WatchAccountState.CONNECTED,
            onWipe = { if (wipes == 1) awaitCancellation() },
        )
        val deadProcess = keepAccount()
        changeUserTo(null)
        deadProcess.cancelAndJoin()

        // When
        keepAccount()
        changeUserTo(null)

        // Then
        assertEquals(2, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
        assertEquals(listOf(sessionEndedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN data that could not be erased WHEN the app starts again THEN erases it again`() = runTest {
        // Given
        prepareScenario(
            savedState = WatchAccountState.CONNECTED,
            onWipe = { if (wipes == 1) error("disk full") },
        )
        val firstLaunch = keepAccount()
        changeUserTo(null)
        firstLaunch.cancelAndJoin()

        // When
        keepAccount()
        changeUserTo(null)

        // Then
        assertEquals(2, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
        assertEquals(listOf(sessionEndedEvent), trackedEvents)
    }

    private fun TestScope.keepAccount(): Job {
        val job = backgroundScope.launch { useCase() }
        runCurrent()
        return job
    }

    private suspend fun TestScope.changeUserTo(userId: String?) {
        settledUserId.emit(userId)
        runCurrent()
    }

    private fun prepareScenario(
        savedState: WatchAccountState,
        onWipe: suspend () -> Unit = {},
    ) {
        wipes = 0
        settledUserId = MutableSharedFlow()
        accountRepository = FakeWatchAccountRepository(savedState)
        trackedEvents = mutableListOf()
        useCase = KeepWatchAccountUseCase(
            observeSettledUserId = { settledUserId },
            watchAccountRepository = accountRepository,
            clearWatchData = {
                wipes++
                onWipe()
            },
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val USER_ID = "user-1"
    }
}
