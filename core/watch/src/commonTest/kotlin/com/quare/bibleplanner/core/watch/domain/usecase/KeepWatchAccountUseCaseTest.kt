package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.user.domain.model.SettledSession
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
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
internal class KeepWatchAccountUseCaseTest {
    private val sessionEndedEvent: Pair<String, Map<String, Any>> = "watch_session_ended" to emptyMap()

    private lateinit var settledSession: MutableSharedFlow<SettledSession>
    private lateinit var accountRepository: FakeWatchAccountRepository
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var useCase: KeepWatchAccountUseCase
    private lateinit var watchDataLock: WatchDataLock
    private var wipes = 0

    @Test
    fun `GIVEN a watch nobody connected WHEN someone signs in THEN saves it as connected and erases nothing`() =
        runTest {
            // Given
            prepareScenario(savedState = WatchAccountState.NEVER_CONNECTED)
            keepAccount()

            // When
            changeSessionTo(SettledSession.SignedIn(USER_ID))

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
            changeSessionTo(SettledSession.SignedOut)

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
            changeSessionTo(SettledSession.SignedOut)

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
            changeSessionTo(SettledSession.SignedIn(USER_ID))

            // When
            changeSessionTo(SettledSession.SignedOut)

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
        changeSessionTo(SettledSession.SignedOut)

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
        changeSessionTo(SettledSession.SignedOut)

        // When
        changeSessionTo(SettledSession.SignedIn(USER_ID))

        // Then
        assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
        assertEquals(0, wipes)
    }

    @Test
    fun `GIVEN a watch connected again WHEN that session ends too THEN erases the data again`() = runTest {
        // Given
        prepareScenario(savedState = WatchAccountState.CONNECTED)
        keepAccount()
        changeSessionTo(SettledSession.SignedOut)
        changeSessionTo(SettledSession.SignedIn(USER_ID))

        // When
        changeSessionTo(SettledSession.SignedOut)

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
        changeSessionTo(SettledSession.SignedOut)

        // Then
        assertEquals(WatchAccountState.ENDING, accountRepository.state.value)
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
        changeSessionTo(SettledSession.SignedOut)
        deadProcess.cancelAndJoin()

        // When
        keepAccount()
        changeSessionTo(SettledSession.Missing)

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
        changeSessionTo(SettledSession.SignedOut)
        firstLaunch.cancelAndJoin()

        // When
        keepAccount()
        changeSessionTo(SettledSession.Missing)

        // Then
        assertEquals(2, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
        assertEquals(listOf(sessionEndedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN data that could not be erased WHEN waiting with the app open THEN erases it again`() = runTest {
        // Given
        prepareScenario(
            savedState = WatchAccountState.CONNECTED,
            onWipe = { if (wipes < 3) error("disk full") },
        )
        keepAccount()

        // When
        changeSessionTo(SettledSession.SignedOut)
        advanceTimeBy(1.minutes)

        // Then
        assertEquals(3, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
        assertEquals(listOf(sessionEndedEvent), trackedEvents)
    }

    @Test
    fun `GIVEN a connected watch WHEN its session vanishes without a sign-out THEN keeps the data`() = runTest {
        // Given
        prepareScenario(savedState = WatchAccountState.CONNECTED)
        keepAccount()

        // When
        changeSessionTo(SettledSession.Missing)

        // Then
        assertEquals(0, wipes)
        assertEquals(WatchAccountState.INTERRUPTED, accountRepository.state.value)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a session that vanished WHEN the same account connects THEN finds its data`() = runTest {
        // Given
        prepareScenario(savedState = WatchAccountState.INTERRUPTED)
        keepAccount()
        changeSessionTo(SettledSession.Missing)

        // When
        changeSessionTo(SettledSession.SignedIn(USER_ID))

        // Then
        assertEquals(0, wipes)
        assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
    }

    @Test
    fun `GIVEN a session that vanished WHEN another account connects THEN it only connects once the data is erased`() =
        runTest {
            // Given
            val wipeGate = CompletableDeferred<Unit>()
            prepareScenario(
                savedState = WatchAccountState.INTERRUPTED,
                onWipe = wipeGate::await,
            )
            keepAccount()

            // When
            changeSessionTo(SettledSession.SignedIn(OTHER_USER_ID))
            val stateWhileErasing = accountRepository.state.value
            wipeGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, wipes)
            assertEquals(WatchAccountState.INTERRUPTED, stateWhileErasing)
            assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
            assertEquals(OTHER_USER_ID, accountRepository.lastUserId)
        }

    @Test
    fun `GIVEN a connected watch WHEN another account signs in THEN stops counting as connected while erasing`() =
        runTest {
            // Given
            val wipeGate = CompletableDeferred<Unit>()
            prepareScenario(
                savedState = WatchAccountState.CONNECTED,
                onWipe = wipeGate::await,
            )
            keepAccount()

            // When
            changeSessionTo(SettledSession.SignedIn(OTHER_USER_ID))
            val stateWhileErasing = accountRepository.state.value
            wipeGate.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, wipes)
            assertEquals(WatchAccountState.INTERRUPTED, stateWhileErasing)
            assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
            assertEquals(OTHER_USER_ID, accountRepository.lastUserId)
        }

    @Test
    fun `GIVEN data that cannot be erased WHEN someone connects meanwhile THEN erases it before connecting`() =
        runTest {
            // Given
            prepareScenario(
                savedState = WatchAccountState.CONNECTED,
                onWipe = { if (wipes == 1) error("disk full") },
            )
            keepAccount()
            changeSessionTo(SettledSession.SignedOut)

            // When
            changeSessionTo(SettledSession.SignedIn(USER_ID))

            // Then
            assertEquals(2, wipes)
            assertEquals(WatchAccountState.CONNECTED, accountRepository.state.value)
        }

    @Test
    fun `GIVEN a sync that is still stopping WHEN the session ends THEN erases the data only after it`() = runTest {
        // Given
        val syncGate = CompletableDeferred<Unit>()
        prepareScenario(savedState = WatchAccountState.CONNECTED)
        backgroundScope.launch { watchDataLock.hold(syncGate::await) }
        keepAccount()

        // When
        changeSessionTo(SettledSession.SignedOut)
        val wipesDuringSync = wipes
        syncGate.complete(Unit)
        runCurrent()

        // Then
        assertEquals(0, wipesDuringSync)
        assertEquals(1, wipes)
        assertEquals(WatchAccountState.ENDED, accountRepository.state.value)
    }

    private fun TestScope.keepAccount(): Job {
        val job = backgroundScope.launch { useCase() }
        runCurrent()
        return job
    }

    private suspend fun TestScope.changeSessionTo(session: SettledSession) {
        settledSession.emit(session)
        runCurrent()
    }

    private fun prepareScenario(
        savedState: WatchAccountState,
        onWipe: suspend () -> Unit = {},
    ) {
        wipes = 0
        watchDataLock = WatchDataLock()
        settledSession = MutableSharedFlow()
        accountRepository = FakeWatchAccountRepository(savedState).apply { lastUserId = USER_ID }
        trackedEvents = mutableListOf()
        useCase = KeepWatchAccountUseCase(
            observeSettledSession = { settledSession },
            watchAccountRepository = accountRepository,
            clearWatchData = {
                wipes++
                onWipe()
            },
            watchDataLock = watchDataLock,
            trackEvent = { name, params -> trackedEvents += name to params },
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val OTHER_USER_ID = "user-2"
    }
}
