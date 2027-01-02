package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.model.AppForegroundStateHolder
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.sync.FakeBackgroundSession
import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.sync.domain.model.InitialSyncStatus
import com.quare.bibleplanner.core.user.domain.model.AuthenticatedSession
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.SupabaseSerializer
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.logging.SupabaseLogger
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.RealtimeChannelBuilder
import io.github.jan.supabase.realtime.RealtimeMessage
import io.github.jan.supabase.realtime.websocket.RealtimeWebsocket
import io.ktor.client.statement.HttpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncCoordinatorTest {
    private lateinit var sessions: MutableStateFlow<AuthenticatedSession?>
    private lateinit var realtime: StatusOnlyRealtime
    private lateinit var foregroundStateHolder: AppForegroundStateHolder
    private lateinit var backgroundSession: FakeBackgroundSession
    private lateinit var first: RecordingSynchronizer
    private lateinit var second: RecordingSynchronizer
    private lateinit var trackedEvents: MutableList<String>
    private lateinit var trackedParams: MutableList<Pair<String, Map<String, Any>>>
    private lateinit var initialSyncStatusHolder: InitialSyncStatusHolder
    private lateinit var statuses: MutableList<InitialSyncStatus>
    private var onEventTracked: () -> Unit = {}

    @Test
    fun `GIVEN a signed in user WHEN syncing THEN seeds and starts the push loop of every dataset`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("seed:$NOW", "runPushLoop"),
            actual = first.calls,
        )
        assertEquals(
            expected = listOf("seed:$NOW", "runPushLoop"),
            actual = second.calls,
        )
    }

    @Test
    fun `GIVEN nobody is signed in WHEN syncing THEN starts nothing`() = runTest {
        // Given
        prepareScenario(initialSession = null)

        // When
        runCurrent()

        // Then
        assertTrue(first.calls.isEmpty())
    }

    @Test
    fun `GIVEN the app in the foreground WHEN syncing THEN observes realtime changes`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))

        // When
        foregroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("seed:$NOW", "runPushLoop", "observeRealtime"),
            actual = first.calls,
        )
    }

    @Test
    fun `GIVEN the app goes to the background WHEN it comes back THEN observes realtime again`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))
        foregroundStateHolder.onForegrounded()
        runCurrent()
        foregroundStateHolder.onBackgrounded()
        runCurrent()

        // When
        foregroundStateHolder.onForegrounded()
        runCurrent()

        // Then
        assertEquals(
            expected = 2,
            actual = first.calls.count { it == "observeRealtime" },
        )
    }

    @Test
    fun `GIVEN realtime connects WHEN syncing THEN every dataset pulls its snapshot`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))
        runCurrent()

        // When
        realtime.status.value = Realtime.Status.CONNECTED
        runCurrent()

        // Then
        assertTrue("applySnapshot" in first.calls)
        assertTrue("applySnapshot" in second.calls)
        assertEquals(
            expected = listOf(AnalyticsEventNames.SYNC_COMPLETED),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a signed in user WHEN another account signs in THEN wipes the local data before seeding again`() =
        runTest {
            // Given
            prepareScenario(initialSession = restoredSession(USER_ID))
            runCurrent()

            // When
            sessions.value = restoredSession(ANOTHER_USER_ID)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf("seed:$NOW", "runPushLoop", "clearLocal", "seed:$NOW", "runPushLoop"),
                actual = first.calls,
            )
        }

    @Test
    fun `GIVEN a sign out WHEN another account signs in THEN keeps the local data`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))
        runCurrent()
        sessions.value = null
        runCurrent()

        // When
        sessions.value = restoredSession(ANOTHER_USER_ID)
        runCurrent()

        // Then
        assertTrue("clearLocal" !in first.calls)
    }

    @Test
    fun `GIVEN a sign in WHEN realtime has not connected THEN pulls the snapshot at once`() = runTest {
        // Given
        prepareScenario(initialSession = signInSession(USER_ID))

        // When
        runCurrent()

        // Then
        assertTrue("applySnapshot" in first.calls)
        assertTrue("applySnapshot" in second.calls)
    }

    @Test
    fun `GIVEN a restored session WHEN realtime has not connected THEN does not pull`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))

        // When
        runPendingWork()

        // Then
        assertTrue("fetchSnapshot" !in first.calls)
        assertTrue("fetchSnapshot" !in second.calls)
    }

    @Test
    fun `GIVEN a sign in with slow fetches WHEN the first pull is running THEN reports bringing data`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = InitialSyncStatus.BRINGING_DATA,
            actual = initialSyncStatusHolder().value,
        )
    }

    @Test
    fun `GIVEN a sign in WHEN every dataset lands THEN reports bringing data then completed`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )

        // When
        runPendingWork()

        // Then
        assertEquals(
            expected = listOf(InitialSyncStatus.IDLE, InitialSyncStatus.BRINGING_DATA, InitialSyncStatus.COMPLETED),
            actual = statuses,
        )
    }

    @Test
    fun `GIVEN a sign in WHEN one fetch fails THEN reports failed`() = runTest {
        // Given
        prepareScenario(initialSession = signInSession(USER_ID))
        second.shouldFailFetch = true

        // When
        runPendingWork()

        // Then
        assertEquals(
            expected = InitialSyncStatus.FAILED,
            actual = initialSyncStatusHolder().value,
        )
    }

    @Test
    fun `GIVEN a sign in WHEN one apply fails THEN reports failed`() = runTest {
        // Given
        prepareScenario(initialSession = signInSession(USER_ID))
        first.shouldFailApply = true

        // When
        runPendingWork()

        // Then
        assertEquals(
            expected = InitialSyncStatus.FAILED,
            actual = initialSyncStatusHolder().value,
        )
    }

    @Test
    fun `GIVEN a failed first sync WHEN realtime connects THEN retries it as the first sync until completed`() =
        runTest {
            // Given
            prepareScenario(
                initialSession = signInSession(USER_ID),
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            )
            second.shouldFailFetch = true
            runPendingWork()
            second.shouldFailFetch = false
            statuses.clear()

            // When
            realtime.status.value = Realtime.Status.CONNECTED
            runPendingWork()

            // Then
            assertEquals(
                expected = listOf(InitialSyncStatus.BRINGING_DATA, InitialSyncStatus.COMPLETED),
                actual = statuses,
            )
        }

    @Test
    fun `GIVEN a completed first sync WHEN realtime connects THEN pulls again without leaving completed`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )
        runPendingWork()
        statuses.clear()

        // When
        realtime.status.value = Realtime.Status.CONNECTED
        runPendingWork()

        // Then
        assertEquals(
            expected = 2,
            actual = first.calls.count { it == "applySnapshot" },
        )
        assertEquals(
            expected = emptyList(),
            actual = statuses,
        )
        assertEquals(
            expected = InitialSyncStatus.COMPLETED,
            actual = initialSyncStatusHolder().value,
        )
    }

    @Test
    fun `GIVEN a restored session WHEN realtime connects THEN the initial sync status stays idle`() = runTest {
        // Given
        prepareScenario(
            initialSession = restoredSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )
        runCurrent()

        // When
        realtime.status.value = Realtime.Status.CONNECTED
        runPendingWork()

        // Then
        assertTrue("applySnapshot" in first.calls)
        assertEquals(
            expected = listOf(InitialSyncStatus.IDLE),
            actual = statuses,
        )
    }

    @Test
    fun `GIVEN the first pull still fetching WHEN realtime connects THEN the second pull waits for it`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )
        runCurrent()

        // When
        realtime.status.value = Realtime.Status.CONNECTED
        advanceTimeBy(FETCH_DELAY_MILLIS / 2)

        // Then
        assertEquals(
            expected = 1,
            actual = first.calls.count { it == "fetchSnapshot" },
        )
    }

    @Test
    fun `GIVEN the first pull still fetching WHEN realtime connects THEN the second pull runs after it`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )
        runCurrent()

        // When
        realtime.status.value = Realtime.Status.CONNECTED
        runPendingWork()

        // Then
        assertEquals(
            expected = listOf("fetchSnapshot", "applySnapshot", "fetchSnapshot", "applySnapshot"),
            actual = first.calls.filter { it == "fetchSnapshot" || it == "applySnapshot" },
        )
        assertEquals(
            expected = 1,
            actual = first.maxConcurrentFetches,
        )
    }

    @Test
    fun `GIVEN a sign in WHEN the first sync completes THEN tracks initial_sync_completed once with its duration`() =
        runTest {
            // Given
            prepareScenario(initialSession = signInSession(USER_ID))

            // When
            runPendingWork()

            // Then
            val initialSyncEvents = trackedParams.filter { it.first == AnalyticsEventNames.INITIAL_SYNC_COMPLETED }
            assertEquals(
                expected = 1,
                actual = initialSyncEvents.size,
            )
            assertIs<Long>(initialSyncEvents.single().second[AnalyticsParams.DURATION_MS])
        }

    @Test
    fun `GIVEN a sign in WHEN the first sync fails THEN does not track initial_sync_completed`() = runTest {
        // Given
        prepareScenario(initialSession = signInSession(USER_ID))
        first.shouldFailFetch = true

        // When
        runPendingWork()

        // Then
        assertTrue(AnalyticsEventNames.INITIAL_SYNC_COMPLETED !in trackedEvents)
    }

    @Test
    fun `GIVEN a restored session WHEN realtime connects THEN does not track initial_sync_completed`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))
        runCurrent()

        // When
        realtime.status.value = Realtime.Status.CONNECTED
        runPendingWork()

        // Then
        assertTrue(AnalyticsEventNames.INITIAL_SYNC_COMPLETED !in trackedEvents)
    }

    @Test
    fun `GIVEN a completed first sync WHEN realtime connects THEN does not track initial_sync_completed again`() =
        runTest {
            // Given
            prepareScenario(initialSession = signInSession(USER_ID))
            runPendingWork()

            // When
            realtime.status.value = Realtime.Status.CONNECTED
            runPendingWork()

            // Then
            assertEquals(
                expected = 1,
                actual = trackedEvents.count { it == AnalyticsEventNames.INITIAL_SYNC_COMPLETED },
            )
        }

    @Test
    fun `GIVEN a failed first attempt WHEN the retry completes THEN the duration counts from the first attempt`() =
        runTest {
            // Given
            prepareScenario(initialSession = signInSession(USER_ID))
            first.realFetchDelayMillis = REAL_FETCH_DELAY_MILLIS
            first.shouldFailFetch = true
            initialSyncStatusHolder().first { it == InitialSyncStatus.FAILED }
            first.realFetchDelayMillis = 0L
            first.shouldFailFetch = false

            // When
            realtime.status.value = Realtime.Status.CONNECTED
            initialSyncStatusHolder().first { it == InitialSyncStatus.COMPLETED }

            // Then
            val durationMs = trackedParams
                .single { it.first == AnalyticsEventNames.INITIAL_SYNC_COMPLETED }
                .second[AnalyticsParams.DURATION_MS]
            assertIs<Long>(durationMs)
            assertTrue(durationMs >= REAL_FETCH_DELAY_MILLIS, "duration was $durationMs ms")
        }

    @Test
    fun `GIVEN a completed first sync WHEN signing out THEN the status goes back to idle`() = runTest {
        // Given
        prepareScenario(initialSession = signInSession(USER_ID))
        runPendingWork()

        // When
        sessions.value = null
        runCurrent()

        // Then
        assertEquals(
            expected = InitialSyncStatus.IDLE,
            actual = initialSyncStatusHolder().value,
        )
    }

    @Test
    fun `GIVEN a failed first sync WHEN signing out THEN the status goes back to idle`() = runTest {
        // Given
        prepareScenario(initialSession = signInSession(USER_ID))
        first.shouldFailFetch = true
        runPendingWork()

        // When
        sessions.value = null
        runCurrent()

        // Then
        assertEquals(
            expected = InitialSyncStatus.IDLE,
            actual = initialSyncStatusHolder().value,
        )
    }

    @Test
    fun `GIVEN the first sync bringing data WHEN signing out THEN cancels the pull and goes back to idle`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )
        runCurrent()

        // When
        sessions.value = null
        runPendingWork()

        // Then
        assertTrue("applySnapshot" !in first.calls)
        assertEquals(
            expected = InitialSyncStatus.IDLE,
            actual = initialSyncStatusHolder().value,
        )
        assertTrue(AnalyticsEventNames.INITIAL_SYNC_COMPLETED !in trackedEvents)
    }

    @Test
    fun `GIVEN the first sync bringing data WHEN another account is restored THEN goes back to idle for good`() =
        runTest {
            // Given
            prepareScenario(
                initialSession = signInSession(USER_ID),
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            )
            runCurrent()

            // When
            sessions.value = restoredSession(ANOTHER_USER_ID)
            runPendingWork()

            // Then
            assertEquals(
                expected = InitialSyncStatus.IDLE,
                actual = initialSyncStatusHolder().value,
            )
            assertTrue(AnalyticsEventNames.INITIAL_SYNC_COMPLETED !in trackedEvents)
        }

    @Test
    fun `GIVEN a completed first sync WHEN another account signs in THEN starts a new first sync`() = runTest {
        // Given
        prepareScenario(
            initialSession = signInSession(USER_ID),
            fetchDelayMillis = FETCH_DELAY_MILLIS,
        )
        runPendingWork()
        statuses.clear()

        // When
        sessions.value = signInSession(ANOTHER_USER_ID)
        runPendingWork()

        // Then
        assertEquals(
            expected = listOf(
                InitialSyncStatus.IDLE,
                InitialSyncStatus.BRINGING_DATA,
                InitialSyncStatus.COMPLETED,
            ),
            actual = statuses,
        )
        assertEquals(
            expected = 2,
            actual = trackedEvents.count { it == AnalyticsEventNames.INITIAL_SYNC_COMPLETED },
        )
    }

    // The client drops its session in the background, and the session status the app observes still says signed in.
    @Test
    fun `GIVEN a signed in user and a client without the session WHEN syncing THEN no push loop starts`() = runTest {
        // Given
        prepareScenario(
            initialSession = restoredSession(USER_ID),
            isSessionHeld = false,
        )

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("seed:$NOW"),
            actual = first.calls,
        )
    }

    @Test
    fun `GIVEN a push loop running WHEN the client drops the session THEN the loop stops`() = runTest {
        // Given
        prepareScenario(initialSession = restoredSession(USER_ID))
        runCurrent()

        // When
        backgroundSession.isSessionHeld.value = false
        runCurrent()

        // Then
        assertFalse(first.isPushLoopRunning)
        assertFalse(second.isPushLoopRunning)
    }

    @Test
    fun `GIVEN a dropped session WHEN the client loads it again THEN the push loops start again by themselves`() =
        runTest {
            // Given
            prepareScenario(initialSession = restoredSession(USER_ID))
            runCurrent()
            backgroundSession.isSessionHeld.value = false
            runCurrent()

            // When
            backgroundSession.isSessionHeld.value = true
            runCurrent()

            // Then
            assertEquals(
                expected = listOf("seed:$NOW", "runPushLoop", "runPushLoop"),
                actual = first.calls,
            )
            assertTrue(first.isPushLoopRunning)
        }

    @Test
    fun `GIVEN the app back before its session WHEN the session loads THEN observes realtime only then`() = runTest {
        // Given
        prepareScenario(
            initialSession = restoredSession(USER_ID),
            isSessionHeld = false,
        )
        foregroundStateHolder.onForegrounded()
        runCurrent()
        val callsWithoutSession = first.calls.toList()

        // When
        backgroundSession.isSessionHeld.value = true
        runCurrent()

        // Then
        assertFalse("observeRealtime" in callsWithoutSession)
        assertEquals(
            expected = 1,
            actual = first.calls.count { it == "observeRealtime" },
        )
    }

    @Test
    fun `GIVEN a client without the session WHEN realtime connects THEN pulls only once the session loads`() = runTest {
        // Given
        prepareScenario(
            initialSession = restoredSession(USER_ID),
            isSessionHeld = false,
        )
        realtime.status.value = Realtime.Status.CONNECTED
        runPendingWork()
        val callsWithoutSession = first.calls.toList()

        // When
        backgroundSession.isSessionHeld.value = true
        runPendingWork()

        // Then
        assertFalse("fetchSnapshot" in callsWithoutSession)
        assertEquals(
            expected = 1,
            actual = first.calls.count { it == "applySnapshot" },
        )
    }

    // A fetch without the session answers with empty lists, and applying them would delete the devices.
    @Test
    fun `GIVEN a first sync still fetching WHEN the session is dropped THEN applies nothing until it is back`() =
        runTest {
            // Given
            prepareScenario(
                initialSession = signInSession(USER_ID),
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            )
            runCurrent()
            backgroundSession.isSessionHeld.value = false
            runPendingWork()
            val callsWithoutSession = first.calls.toList()

            // When
            backgroundSession.isSessionHeld.value = true
            runPendingWork()

            // Then
            assertFalse("applySnapshot" in callsWithoutSession)
            assertEquals(
                expected = 1,
                actual = first.calls.count { it == "applySnapshot" },
            )
            assertEquals(
                expected = listOf(InitialSyncStatus.IDLE, InitialSyncStatus.BRINGING_DATA, InitialSyncStatus.COMPLETED),
                actual = statuses,
            )
        }

    // Dropped and loaded with nothing running in between, which an observer of the session never sees.
    @Test
    fun `GIVEN a first sync WHEN the session drops and is back before it applies THEN pulls again with no failure`() =
        runTest {
            // Given
            prepareScenario(
                initialSession = signInSession(USER_ID),
                fetchDelayMillis = FETCH_DELAY_MILLIS,
            )
            second.onFetched = {
                second.onFetched = {}
                backgroundSession.isSessionHeld.value = false
            }
            onEventTracked = { backgroundSession.isSessionHeld.value = true }

            // When
            runPendingWork()

            // Then
            assertEquals(
                expected = listOf("fetchSnapshot", "fetchSnapshot", "applySnapshot"),
                actual = first.calls.filter { it == "fetchSnapshot" || it == "applySnapshot" },
            )
            assertEquals(
                expected = listOf(InitialSyncStatus.IDLE, InitialSyncStatus.BRINGING_DATA, InitialSyncStatus.COMPLETED),
                actual = statuses,
            )
        }

    // advanceUntilIdle ignores backgroundScope, where the coordinator runs.
    private fun TestScope.runPendingWork() {
        advanceTimeBy(FETCH_DELAY_MILLIS * 10)
        runCurrent()
    }

    private fun restoredSession(userId: String): AuthenticatedSession = AuthenticatedSession(
        userId = userId,
        isSignIn = false,
    )

    private fun signInSession(userId: String): AuthenticatedSession = AuthenticatedSession(
        userId = userId,
        isSignIn = true,
    )

    private fun TestScope.prepareScenario(
        initialSession: AuthenticatedSession?,
        fetchDelayMillis: Long = 0L,
        isSessionHeld: Boolean = true,
    ) {
        sessions = MutableStateFlow(initialSession)
        realtime = StatusOnlyRealtime()
        foregroundStateHolder = AppForegroundStateHolder()
        backgroundSession = FakeBackgroundSession()
        backgroundSession.isSessionHeld.value = isSessionHeld
        first = RecordingSynchronizer(fetchDelayMillis = fetchDelayMillis)
        second = RecordingSynchronizer(fetchDelayMillis = fetchDelayMillis)
        trackedEvents = mutableListOf()
        trackedParams = mutableListOf()
        initialSyncStatusHolder = InitialSyncStatusHolder()
        statuses = mutableListOf()
        val synchronizers = listOf(first, second)
        val trackEvent = TrackEvent { name, params ->
            onEventTracked()
            trackedEvents += name
            trackedParams += name to params
        }
        val coordinator = SyncCoordinator(
            observeAuthenticatedSession = { sessions },
            backgroundSession = backgroundSession,
            synchronizers = synchronizers,
            snapshotPuller = SnapshotPuller(
                synchronizers = synchronizers,
                runInTransaction = { block -> block() },
                trackEvent = trackEvent,
            ),
            realtime = realtime,
            currentTimestampProvider = { NOW },
            appForegroundStateHolder = foregroundStateHolder,
            initialSyncStatusHolder = initialSyncStatusHolder,
            trackEvent = trackEvent,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            initialSyncStatusHolder().collect { statuses += it }
        }
        backgroundScope.launch { coordinator() }
    }

    private companion object {
        const val USER_ID = "user-1"
        const val ANOTHER_USER_ID = "another-user"
        const val NOW = 1_000L
        const val FETCH_DELAY_MILLIS = 1_000L
        const val REAL_FETCH_DELAY_MILLIS = 100L
    }
}

private class RecordingSynchronizer(
    private val fetchDelayMillis: Long,
) : Synchronizer {
    val calls = mutableListOf<String>()
    var isPushLoopRunning = false
    var shouldFailFetch = false
    var shouldFailApply = false
    var onFetched: () -> Unit = {}

    // Spent on a real dispatcher, off the virtual clock, for what is measured in wall time.
    var realFetchDelayMillis = 0L
    var maxConcurrentFetches = 0
    private var activeFetches = 0

    override suspend fun seed(now: Long) {
        calls += "seed:$now"
    }

    override suspend fun runPushLoop() {
        calls += "runPushLoop"
        isPushLoopRunning = true
        try {
            awaitCancellation()
        } finally {
            isPushLoopRunning = false
        }
    }

    override suspend fun pushPendingOnce() {
        calls += "pushPendingOnce"
    }

    override suspend fun observeRealtime() {
        calls += "observeRealtime"
        awaitCancellation()
    }

    override suspend fun fetchSnapshot(): FetchedSnapshot {
        calls += "fetchSnapshot"
        activeFetches++
        maxConcurrentFetches = maxOf(maxConcurrentFetches, activeFetches)
        try {
            delay(fetchDelayMillis)
            if (realFetchDelayMillis > 0L) {
                withContext(Dispatchers.Default) { delay(realFetchDelayMillis) }
            }
        } finally {
            activeFetches--
        }
        onFetched()
        if (shouldFailFetch) {
            error("fetch failed")
        }
        return FetchedSnapshot { _ ->
            if (shouldFailApply) {
                error("apply failed")
            }
            calls += "applySnapshot"
        }
    }

    override suspend fun clearLocal() {
        calls += "clearLocal"
    }
}

@OptIn(SupabaseInternal::class)
private class StatusOnlyRealtime : Realtime {
    override val status: MutableStateFlow<Realtime.Status> = MutableStateFlow(Realtime.Status.DISCONNECTED)
    override val subscriptions: Map<String, RealtimeChannel> get() = error("unused")
    override val websocket: RealtimeWebsocket get() = error("unused")
    override val config: Realtime.Config get() = error("unused")
    override val supabaseClient: SupabaseClient get() = error("unused")
    override val apiVersion: Int get() = error("unused")
    override val pluginKey: String get() = error("unused")
    override val logger: SupabaseLogger get() = error("unused")
    override val serializer: SupabaseSerializer get() = error("unused")

    override suspend fun parseErrorResponse(response: HttpResponse): RestException = error("unused")

    override suspend fun connect() = error("unused")

    override fun disconnect() = error("unused")

    override suspend fun removeChannel(channel: RealtimeChannel) = error("unused")

    override fun addChannel(channel: RealtimeChannel) = error("unused")

    override suspend fun removeAllChannels() = error("unused")

    override suspend fun block() = error("unused")

    override suspend fun send(message: RealtimeMessage) = error("unused")

    override suspend fun send(message: ByteArray) = error("unused")

    override suspend fun setAuth(token: String?) = error("unused")

    override fun channel(
        channelId: String,
        builder: RealtimeChannelBuilder,
    ): RealtimeChannel = error("unused")
}
