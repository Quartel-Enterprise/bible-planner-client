package com.quare.bibleplanner.core.sync.data

import com.quare.bibleplanner.core.sync.domain.SyncLocalStore
import com.quare.bibleplanner.core.sync.domain.SyncRemoteStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class OfflineFirstSynchronizerTest {
    private lateinit var local: FakeLocalStore
    private lateinit var remote: FakeRemoteStore
    private lateinit var userId: MutableStateFlow<String?>
    private lateinit var sync: OfflineFirstSynchronizer<String, String>
    private val rowsPerTransaction = mutableListOf<Int>()

    @Test
    fun `GIVEN pending and online WHEN syncing THEN pushes mapped dtos and marks them synced`() = runTest {
        // Given
        prepareScenario(online = true)
        runPushLoop()

        // When
        local.pending.value = listOf("GEN")
        runCurrent()

        // Then
        assertEquals(listOf(listOf("user-1:GEN")), remote.upsertCalls)
        assertEquals(listOf("GEN"), local.markSyncedCalls)
    }

    @Test
    fun `GIVEN no authenticated session WHEN pending and online THEN does not push`() = runTest {
        // Given
        prepareScenario(online = true)
        userId.value = null
        runPushLoop()

        // When
        local.pending.value = listOf("GEN")
        runCurrent()

        // Then
        assertTrue(remote.upsertCalls.isEmpty())
    }

    @Test
    fun `GIVEN the session is lost after a failed push WHEN retrying THEN stops instead of pushing anonymously`() =
        runTest {
            // Given
            prepareScenario(online = true)
            remote.upsertShouldFail = true
            runPushLoop()
            local.pending.value = listOf("GEN")
            runCurrent()

            // When
            userId.value = null
            advanceTimeBy(5.seconds)
            runCurrent()

            // Then
            assertEquals(1, remote.upsertCalls.size)
        }

    @Test
    fun `GIVEN pending and offline WHEN syncing THEN does not push`() = runTest {
        // Given
        prepareScenario(online = false)
        runPushLoop()

        // When
        local.pending.value = listOf("GEN")
        runCurrent()

        // Then
        assertTrue(remote.upsertCalls.isEmpty())
    }

    @Test
    fun `GIVEN a remote change WHEN it arrives THEN it is applied locally`() = runTest {
        // Given
        prepareScenario(online = false)
        backgroundScope.launch { sync.observeRealtime() }
        runCurrent()

        // When
        remote.remoteChanges.emit("GEN")
        runCurrent()

        // Then
        assertEquals(listOf("GEN"), local.applyRemoteCalls)
    }

    @Test
    fun `GIVEN a remote snapshot WHEN pulling THEN every row is applied locally`() = runTest {
        // Given
        prepareScenario(online = true)
        remote.snapshot = listOf("GEN", "EXO")

        // When
        sync.fetchSnapshot().apply(::runInTransaction)

        // Then
        assertEquals(listOf("GEN", "EXO"), local.applyRemoteCalls)
    }

    @Test
    fun `GIVEN more rows than a chunk holds WHEN pulling THEN each chunk is written in a transaction of its own`() =
        runTest {
            // Given
            prepareScenario(online = true)
            remote.snapshot = List(1_001) { index -> "row-$index" }

            // When
            sync.fetchSnapshot().apply(::runInTransaction)

            // Then
            assertEquals(listOf(500, 500, 1), rowsPerTransaction)
            assertEquals(remote.snapshot, local.applyRemoteCalls)
        }

    @Test
    fun `GIVEN a row failing in the second chunk WHEN pulling THEN the first stays and the rest is not tried`() =
        runTest {
            // Given
            prepareScenario(online = true)
            remote.snapshot = List(1_001) { index -> "row-$index" }
            local.failingRow = "row-700"

            // When
            val result = runCatching { sync.fetchSnapshot().apply(::runInTransaction) }

            // Then
            assertTrue(result.isFailure)
            assertEquals(listOf(500), rowsPerTransaction)
            assertEquals("row-699", local.applyRemoteCalls.last())
            assertTrue(local.adoptProvisionalDefaultsCalls.isEmpty())
        }

    @Test
    fun `GIVEN a remote snapshot WHEN only fetching THEN nothing is applied locally yet`() = runTest {
        // Given
        prepareScenario(online = true)
        remote.snapshot = listOf("GEN", "EXO")

        // When
        sync.fetchSnapshot()

        // Then
        assertTrue(local.applyRemoteCalls.isEmpty())
        assertTrue(local.adoptProvisionalDefaultsCalls.isEmpty())
    }

    @Test
    fun `GIVEN a remote snapshot WHEN pulling THEN provisional defaults are adopted after it is applied`() = runTest {
        // Given
        prepareScenario(online = true)
        remote.snapshot = listOf("GEN")

        // When
        sync.fetchSnapshot().apply(::runInTransaction)

        // Then
        assertEquals(listOf(NOW), local.adoptProvisionalDefaultsCalls)
        assertEquals(listOf("GEN"), local.appliedBeforeAdopting)
    }

    @Test
    fun `GIVEN no authenticated session WHEN pulling THEN provisional defaults are not adopted`() = runTest {
        // Given
        prepareScenario(online = true)
        userId.value = null

        // When
        sync.fetchSnapshot().apply(::runInTransaction)

        // Then
        assertTrue(local.adoptProvisionalDefaultsCalls.isEmpty())
    }

    @Test
    fun `GIVEN pending WHEN flushing once THEN pushes and marks synced`() = runTest {
        // Given
        prepareScenario(online = true)
        local.pending.value = listOf("GEN")

        // When
        sync.pushPendingOnce()

        // Then
        assertEquals(listOf(listOf("user-1:GEN")), remote.upsertCalls)
        assertEquals(listOf("GEN"), local.markSyncedCalls)
    }

    @Test
    fun `GIVEN more pending rows than a chunk holds WHEN syncing THEN they go up once and are cleared by chunk`() =
        runTest {
            // Given
            prepareScenario(online = true)
            val rows = List(1_001) { index -> "row-$index" }
            runPushLoop()

            // When
            local.pending.value = rows
            runCurrent()

            // Then
            assertEquals(listOf(rows.map { "user-1:$it" }), remote.upsertCalls)
            assertEquals(listOf(500, 500, 1), local.syncedRowsPerTransaction)
            assertTrue(local.pending.value.isEmpty())
        }

    @Test
    fun `GIVEN clearing fails in the second chunk WHEN retrying THEN only the rows left go up again`() = runTest {
        // Given
        prepareScenario(online = true)
        val rows = List(1_001) { index -> "row-$index" }
        local.failingRow = "row-700"
        runPushLoop()
        local.pending.value = rows
        runCurrent()

        // When
        local.failingRow = null
        advanceTimeBy(5.seconds)
        runCurrent()

        // Then
        assertEquals(rows.drop(500).map { "user-1:$it" }, remote.upsertCalls.last())
        assertTrue(local.pending.value.isEmpty())
    }

    @Test
    fun `GIVEN pushed rows being marked synced WHEN another changes THEN only that one is pushed next`() = runTest {
        // Given
        prepareScenario(online = true)
        val commit = CompletableDeferred<Unit>()
        local.awaitCommit = commit::await
        runPushLoop()
        local.pending.value = listOf("GEN")
        runCurrent()

        // When
        local.pending.value += "EXO"
        runCurrent()
        commit.complete(Unit)
        runCurrent()

        // Then
        assertEquals(listOf(listOf("user-1:GEN"), listOf("user-1:EXO")), remote.upsertCalls)
        assertTrue(local.pending.value.isEmpty())
    }

    private fun TestScope.runPushLoop() {
        backgroundScope.launch { sync.runPushLoop() }
        runCurrent()
    }

    // Counts the rows of a transaction only once it ends, as a real one writes nothing when its block throws.
    private suspend fun runInTransaction(block: suspend () -> Unit) {
        val rowsBefore = local.applyRemoteCalls.size
        block()
        rowsPerTransaction += local.applyRemoteCalls.size - rowsBefore
    }

    private fun prepareScenario(online: Boolean) {
        rowsPerTransaction.clear()
        local = FakeLocalStore()
        remote = FakeRemoteStore()
        userId = MutableStateFlow("user-1")
        sync = OfflineFirstSynchronizer(
            localStore = local,
            remoteStore = remote,
            networkConnectivityObserver = { flowOf(online) },
            getAuthenticatedUserId = { userId.value },
            currentTimestampProvider = { NOW },
            runInTransaction = local::runInTransaction,
            logTag = "Test",
        )
    }

    private companion object {
        const val NOW = 1_000L
    }
}

private class FakeLocalStore : SyncLocalStore<String, String> {
    val pending = MutableStateFlow<List<String>>(emptyList())
    val markSyncedCalls = mutableListOf<String>()
    val syncedRowsPerTransaction = mutableListOf<Int>()
    val applyRemoteCalls = mutableListOf<String>()
    val adoptProvisionalDefaultsCalls = mutableListOf<Long>()
    var appliedBeforeAdopting = emptyList<String>()
    var failingRow: String? = null
    var awaitCommit: suspend () -> Unit = {}
    private var uncommittedSyncedRows: MutableList<String>? = null

    // Why: like Room, a transaction tells the observers of the pending rows once, when it commits.
    suspend fun runInTransaction(block: suspend () -> Unit) {
        val syncedRows = mutableListOf<String>()
        uncommittedSyncedRows = syncedRows
        try {
            block()
            awaitCommit()
            syncedRowsPerTransaction += syncedRows.size
            pending.value -= syncedRows.toSet()
        } finally {
            uncommittedSyncedRows = null
        }
    }

    override fun observePending(): Flow<List<String>> = pending

    override suspend fun getPending(): List<String> = pending.value

    override suspend fun markSynced(entity: String) {
        if (entity == failingRow) error("mark failed")
        markSyncedCalls += entity
        uncommittedSyncedRows?.add(entity) ?: run { pending.value -= entity }
        yield()
    }

    override suspend fun applyRemote(dto: String) {
        if (dto == failingRow) error("apply failed")
        applyRemoteCalls += dto
    }

    override suspend fun adoptProvisionalDefaults(now: Long) {
        adoptProvisionalDefaultsCalls += now
        appliedBeforeAdopting = applyRemoteCalls.toList()
    }

    override fun toDto(
        userId: String,
        entity: String,
    ): String = "$userId:$entity"

    override suspend fun clearLocal() {}
}

private class FakeRemoteStore : SyncRemoteStore<String> {
    val upsertCalls = mutableListOf<List<String>>()
    val remoteChanges = MutableSharedFlow<String>()
    var snapshot = emptyList<String>()
    var upsertShouldFail = false

    override suspend fun upsert(dtos: List<String>) {
        upsertCalls += dtos
        if (upsertShouldFail) error("upsert failed")
    }

    override suspend fun fetch(userId: String): List<String> = snapshot

    override fun observeRemote(userId: String): Flow<String> = remoteChanges
}
