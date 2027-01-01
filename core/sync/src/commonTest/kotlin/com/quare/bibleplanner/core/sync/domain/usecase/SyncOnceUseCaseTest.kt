package com.quare.bibleplanner.core.sync.domain.usecase

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.sync.FakeBackgroundSession
import com.quare.bibleplanner.core.sync.data.SnapshotPuller
import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.sync.domain.model.SyncOnceResult
import com.quare.bibleplanner.core.sync.testing.FakeSynchronizer
import com.quare.bibleplanner.core.user.domain.model.AuthenticatedSession
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class SyncOnceUseCaseTest {
    private val timeout = 10.seconds
    private val trackedEvents = mutableListOf<String>()
    private val first = FakeSynchronizer(
        pending = listOf(FIRST_PENDING),
        remote = listOf(FIRST_REMOTE),
    )
    private val second = FakeSynchronizer(
        pending = listOf(SECOND_PENDING),
        remote = listOf(SECOND_REMOTE),
    )
    private val timingOutFirst = TimingOutSynchronizer(
        delegate = first,
        timeout = timeout,
    )
    private val backgroundSession = FakeBackgroundSession()
    private lateinit var account: MutableStateFlow<Account>
    private lateinit var useCase: SyncOnceUseCase

    @Test
    fun `GIVEN pending changes and server data WHEN syncing once THEN every dataset is sent and brought`() = runTest {
        // Given
        prepareScenario()

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.COMPLETED, result)
        assertPushed(first, FIRST_PENDING)
        assertPushed(second, SECOND_PENDING)
        assertTrue(FIRST_REMOTE in first.local.value)
        assertTrue(SECOND_REMOTE in second.local.value)
    }

    @Test
    fun `GIVEN a push still being sent WHEN syncing once THEN no snapshot is fetched before it lands`() = runTest {
        // Given
        prepareScenario()
        second.isPushGateOpen.value = false

        // When
        val sync = async { useCase() }
        runCurrent()
        val fetchCountsDuringPush = listOf(first.fetchCount, second.fetchCount)
        second.isPushGateOpen.value = true
        sync.await()

        // Then
        assertEquals(listOf(0, 0), fetchCountsDuringPush)
        assertEquals(listOf(1, 1), listOf(first.fetchCount, second.fetchCount))
    }

    @Test
    fun `GIVEN a push still being sent WHEN syncing once THEN the other datasets push meanwhile`() = runTest {
        // Given
        prepareScenario()
        first.isPushGateOpen.value = false

        // When
        backgroundScope.async { useCase() }
        runCurrent()

        // Then
        assertEquals(1, first.pushCount)
        assertPushed(second, SECOND_PENDING)
    }

    @Test
    fun `GIVEN a dataset that fails to push WHEN syncing once THEN the others are sent and all are brought`() =
        runTest {
            // Given
            prepareScenario()
            first.pushError = IllegalStateException("push failed")

            // When
            val result = useCase()

            // Then
            assertEquals(SyncOnceResult.FAILED, result)
            assertEquals(listOf(FIRST_PENDING), first.pending.value)
            assertPushed(second, SECOND_PENDING)
            assertTrue(FIRST_REMOTE in first.local.value)
            assertTrue(SECOND_REMOTE in second.local.value)
        }

    @Test
    fun `GIVEN a dataset that fails to fetch WHEN syncing once THEN fails but brings the others`() = runTest {
        // Given
        prepareScenario()
        first.fetchError = IllegalStateException("fetch failed")

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertFalse(FIRST_REMOTE in first.local.value)
        assertTrue(SECOND_REMOTE in second.local.value)
    }

    @Test
    fun `GIVEN a dataset that fails to apply WHEN syncing once THEN fails but brings the others`() = runTest {
        // Given
        prepareScenario()
        first.applyError = IllegalStateException("apply failed")

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertFalse(FIRST_REMOTE in first.local.value)
        assertTrue(SECOND_REMOTE in second.local.value)
    }

    // A timeout is a cancellation, so it doesn't fail the way another error of the dataset does.
    @Test
    fun `GIVEN a push that times out WHEN syncing once THEN fails but the rest is sent and brought`() = runTest {
        // Given
        prepareScenario(synchronizers = listOf(timingOutFirst, second))
        first.isPushGateOpen.value = false

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertEquals(listOf(FIRST_PENDING), first.pending.value)
        assertPushed(second, SECOND_PENDING)
        assertTrue(FIRST_REMOTE in first.local.value)
        assertTrue(SECOND_REMOTE in second.local.value)
        assertEquals(1, trackedEvents.size)
    }

    @Test
    fun `GIVEN a fetch that times out WHEN syncing once THEN fails but brings the others`() = runTest {
        // Given
        prepareScenario(synchronizers = listOf(timingOutFirst, second))
        first.isFetchGateOpen.value = false

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertFalse(FIRST_REMOTE in first.local.value)
        assertTrue(SECOND_REMOTE in second.local.value)
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    @Test
    fun `GIVEN nobody is signed in WHEN syncing once THEN touches no dataset and tracks nothing`() = runTest {
        // Given
        prepareScenario(initialAccount = Account.SignedOut)

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.NOT_SIGNED_IN, result)
        assertUntouched(first)
        assertUntouched(second)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a session that could not refresh WHEN syncing once THEN asks for a retry without syncing`() = runTest {
        // Given
        prepareScenario(initialAccount = Account.RefreshFailed)

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertUntouched(first)
        assertUntouched(second)
    }

    @Test
    fun `GIVEN a cold process WHEN its saved session loads THEN syncs instead of answering not signed in`() = runTest {
        // Given
        prepareScenario(initialAccount = Account.Loading)
        val sync = async { useCase() }
        runCurrent()
        val isAnsweredBeforeLoading = sync.isCompleted

        // When
        account.value = Account.SignedIn(USER_ID)
        val result = sync.await()

        // Then
        assertFalse(isAnsweredBeforeLoading)
        assertEquals(SyncOnceResult.COMPLETED, result)
        assertPushed(first, FIRST_PENDING)
        assertTrue(FIRST_REMOTE in first.local.value)
    }

    @Test
    fun `GIVEN a cold process WHEN it loads that nobody is signed in THEN answers not signed in`() = runTest {
        // Given
        prepareScenario(initialAccount = Account.Loading)
        val sync = async { useCase() }
        runCurrent()

        // When
        account.value = Account.SignedOut
        val result = sync.await()

        // Then
        assertEquals(SyncOnceResult.NOT_SIGNED_IN, result)
        assertUntouched(first)
    }

    @Test
    fun `GIVEN a pull still fetching WHEN the account signs out THEN its snapshot is never applied`() = runTest {
        // Given
        prepareScenario()
        first.isFetchGateOpen.value = false
        val sync = async { useCase() }
        runCurrent()

        // When
        account.value = Account.SignedOut
        val result = sync.await()
        first.isFetchGateOpen.value = true
        runCurrent()

        // Then
        assertEquals(SyncOnceResult.NOT_SIGNED_IN, result)
        assertEquals(1, first.fetchCount)
        assertFalse(FIRST_REMOTE in first.local.value)
        assertFalse(SECOND_REMOTE in second.local.value)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a pull still fetching WHEN the account changes THEN fails without applying or syncing the new one`() =
        runTest {
            // Given
            prepareScenario()
            first.isFetchGateOpen.value = false
            val sync = async { useCase() }
            runCurrent()

            // When
            account.value = Account.SignedIn(ANOTHER_USER_ID)
            val result = sync.await()
            first.isFetchGateOpen.value = true
            runCurrent()

            // Then
            assertEquals(SyncOnceResult.FAILED, result)
            assertEquals(1, first.pushCount)
            assertEquals(1, first.fetchCount)
            assertFalse(FIRST_REMOTE in first.local.value)
            assertFalse(SECOND_REMOTE in second.local.value)
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN a push still being sent WHEN the account changes THEN nothing pending goes out as the new one`() =
        runTest {
            // Given
            prepareScenario()
            first.isPushGateOpen.value = false
            val sync = async { useCase() }
            runCurrent()

            // When
            account.value = Account.SignedIn(ANOTHER_USER_ID)
            val result = sync.await()
            first.isPushGateOpen.value = true
            runCurrent()

            // Then
            assertEquals(SyncOnceResult.FAILED, result)
            assertEquals(1, first.pushCount)
            assertEquals(listOf(FIRST_PENDING), first.pending.value)
            assertFalse(FIRST_PENDING in first.remote.value)
            assertEquals(listOf(0, 0), listOf(first.fetchCount, second.fetchCount))
            assertEquals(emptyList(), trackedEvents)
        }

    @Test
    fun `GIVEN no session to work with in the background WHEN syncing once THEN fails and touches no dataset`() =
        runTest {
            // Given
            prepareScenario()
            backgroundSession.canPrepare = false

            // When
            val result = useCase()

            // Then
            assertEquals(SyncOnceResult.FAILED, result)
            assertUntouched(first)
            assertUntouched(second)
            assertEquals(emptyList(), trackedEvents)
        }

    // A request without the session gets an empty list, not an error, and applying it would wipe local data.
    @Test
    fun `GIVEN a pull still fetching WHEN the client drops the session THEN fails without applying the snapshots`() =
        runTest {
            // Given
            prepareScenario()
            first.isFetchGateOpen.value = false
            val sync = async { useCase() }
            runCurrent()

            // When
            backgroundSession.isSessionHeld.value = false
            first.isFetchGateOpen.value = true
            val result = sync.await()

            // Then
            assertEquals(SyncOnceResult.FAILED, result)
            assertPushed(first, FIRST_PENDING)
            assertFalse(FIRST_REMOTE in first.local.value)
            assertFalse(SECOND_REMOTE in second.local.value)
            assertEquals(emptyList(), trackedEvents)
        }

    // A request without the session may change nothing and still succeed, which would clear what is pending.
    @Test
    fun `GIVEN a push still being sent WHEN the client drops the session THEN fails and keeps it pending`() = runTest {
        // Given
        prepareScenario()
        first.isPushGateOpen.value = false
        val sync = async { useCase() }
        runCurrent()

        // When
        backgroundSession.isSessionHeld.value = false
        val result = sync.await()
        first.isPushGateOpen.value = true
        runCurrent()

        // Then
        assertEquals(SyncOnceResult.FAILED, result)
        assertEquals(listOf(FIRST_PENDING), first.pending.value)
        assertEquals(0, first.fetchCount)
    }

    @Test
    fun `GIVEN a signed in user WHEN syncing once THEN starts no loop or stream and neither seeds nor clears`() =
        runTest {
            // Given
            prepareScenario()

            // When
            useCase()

            // Then
            assertNothingButOneShot(first)
            assertNothingButOneShot(second)
        }

    @Test
    fun `GIVEN no datasets WHEN syncing once THEN completes`() = runTest {
        // Given
        prepareScenario(synchronizers = emptyList())

        // When
        val result = useCase()

        // Then
        assertEquals(SyncOnceResult.COMPLETED, result)
    }

    @Test
    fun `GIVEN several datasets WHEN the sync completes THEN tracks a single sync_completed`() = runTest {
        // Given
        prepareScenario()

        // When
        useCase()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_COMPLETED), trackedEvents)
    }

    @Test
    fun `GIVEN every fetch fails WHEN syncing once THEN tracks a single sync_failed`() = runTest {
        // Given
        prepareScenario()
        first.fetchError = IllegalStateException("fetch failed")
        second.fetchError = IllegalStateException("fetch failed")

        // When
        useCase()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_FAILED), trackedEvents)
    }

    // The event is about the pull, so a push that failed shows only in the result.
    @Test
    fun `GIVEN only a push fails WHEN syncing once THEN tracks a single sync_completed`() = runTest {
        // Given
        prepareScenario()
        first.pushError = IllegalStateException("push failed")

        // When
        useCase()

        // Then
        assertEquals(listOf(AnalyticsEventNames.SYNC_COMPLETED), trackedEvents)
    }

    @Test
    fun `GIVEN a push still being sent WHEN the caller is cancelled THEN the sync stops there`() = runTest {
        // Given
        prepareScenario()
        first.isPushGateOpen.value = false
        val sync = async { useCase() }
        runCurrent()

        // When
        sync.cancel()
        first.isPushGateOpen.value = true
        runCurrent()

        // Then
        assertEquals(listOf(FIRST_PENDING), first.pending.value)
        assertEquals(0, first.fetchCount)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a pull still fetching WHEN the caller is cancelled THEN applies and tracks nothing`() = runTest {
        // Given
        prepareScenario()
        first.isFetchGateOpen.value = false
        val sync = async { useCase() }
        runCurrent()

        // When
        sync.cancel()
        first.isFetchGateOpen.value = true
        runCurrent()

        // Then
        assertFalse(FIRST_REMOTE in first.local.value)
        assertFalse(SECOND_REMOTE in second.local.value)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN a pull still fetching WHEN the time limit of the caller ends THEN it is not a failed sync`() = runTest {
        // Given
        prepareScenario()
        first.isFetchGateOpen.value = false

        // When
        val result = withTimeoutOrNull(timeout) { useCase() }

        // Then
        assertNull(result)
        assertEquals(emptyList(), trackedEvents)
    }

    private fun assertPushed(
        synchronizer: FakeSynchronizer,
        change: String,
    ) {
        assertTrue(change in synchronizer.remote.value)
        assertEquals(emptyList(), synchronizer.pending.value)
    }

    private fun assertUntouched(synchronizer: FakeSynchronizer) {
        assertEquals(0, synchronizer.pushCount)
        assertEquals(0, synchronizer.fetchCount)
        assertNothingButOneShot(synchronizer)
    }

    private fun assertNothingButOneShot(synchronizer: FakeSynchronizer) {
        assertEquals(0, synchronizer.pushLoopCount)
        assertEquals(0, synchronizer.realtimeCount)
        assertEquals(emptyList(), synchronizer.seeds)
        assertEquals(0, synchronizer.clearCount)
    }

    private fun observeSession(): Flow<AuthenticatedSession?> = account
        .map { account ->
            (account as? Account.SignedIn)?.let { signedIn ->
                AuthenticatedSession(
                    userId = signedIn.userId,
                    isSignIn = false,
                )
            }
        }.distinctUntilChanged()

    private fun prepareScenario(
        initialAccount: Account = Account.SignedIn(USER_ID),
        synchronizers: List<Synchronizer> = listOf(first, second),
    ) {
        account = MutableStateFlow(initialAccount)
        useCase = SyncOnceUseCase(
            observeAuthenticatedSession = { observeSession() },
            isSignedOut = { account.first { it != Account.Loading } == Account.SignedOut },
            backgroundSession = backgroundSession,
            synchronizers = synchronizers,
            snapshotPuller = SnapshotPuller(
                synchronizers = synchronizers,
                runInTransaction = { block -> block() },
                trackEvent = { name, _ -> trackedEvents += name },
            ),
        )
    }

    private companion object {
        const val USER_ID = "user-1"
        const val ANOTHER_USER_ID = "another-user"
        const val FIRST_PENDING = "first-pending"
        const val FIRST_REMOTE = "first-remote"
        const val SECOND_PENDING = "second-pending"
        const val SECOND_REMOTE = "second-remote"
    }
}

// The one status the session and isSignedOut are both read from, as SessionStatus is in the app.
private sealed interface Account {
    data object Loading : Account

    data object SignedOut : Account

    data object RefreshFailed : Account

    data class SignedIn(
        val userId: String,
    ) : Account
}

// A dataset with its own time limit, which a closed gate of the delegate runs out.
private class TimingOutSynchronizer(
    private val delegate: Synchronizer,
    private val timeout: Duration,
) : Synchronizer by delegate {
    override suspend fun pushPendingOnce() {
        withTimeout(timeout) { delegate.pushPendingOnce() }
    }

    override suspend fun fetchSnapshot(): FetchedSnapshot = withTimeout(timeout) { delegate.fetchSnapshot() }
}
