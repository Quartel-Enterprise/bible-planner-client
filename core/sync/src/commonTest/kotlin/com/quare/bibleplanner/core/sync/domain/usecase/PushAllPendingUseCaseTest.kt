package com.quare.bibleplanner.core.sync.domain.usecase

import com.quare.bibleplanner.core.sync.FakeBackgroundSession
import com.quare.bibleplanner.core.sync.domain.FetchedSnapshot
import com.quare.bibleplanner.core.sync.domain.Synchronizer
import com.quare.bibleplanner.core.sync.testing.FakeSynchronizer
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class PushAllPendingUseCaseTest {
    private val backgroundSession = FakeBackgroundSession()

    @Test
    fun `GIVEN several datasets WHEN pushing all pending THEN flushes every one of them`() = runTest {
        // Given
        val first = FlushingSynchronizer(shouldFail = false)
        val second = FlushingSynchronizer(shouldFail = false)
        val useCase = PushAllPendingUseCase(
            backgroundSession = backgroundSession,
            synchronizers = listOf(first, second),
        )

        // When
        useCase()

        // Then
        assertTrue(first.hasPushed)
        assertTrue(second.hasPushed)
    }

    @Test
    fun `GIVEN a dataset that fails to push WHEN pushing all pending THEN propagates the failure`() = runTest {
        // Given
        val useCase = PushAllPendingUseCase(
            backgroundSession = backgroundSession,
            synchronizers = listOf(
                FlushingSynchronizer(shouldFail = false),
                FlushingSynchronizer(shouldFail = true),
            ),
        )

        // When
        val error = assertFailsWith<IllegalStateException> { useCase() }

        // Then
        assertEquals(
            expected = "push failed",
            actual = error.message,
        )
    }

    // The logout erases the local data after this, so a flush that sent nothing must not look like one that did.
    @Test
    fun `GIVEN a client without the session WHEN pushing all pending THEN fails without sending anything`() = runTest {
        // Given
        backgroundSession.isSessionHeld.value = false
        val synchronizer = FlushingSynchronizer(shouldFail = false)
        val useCase = PushAllPendingUseCase(
            backgroundSession = backgroundSession,
            synchronizers = listOf(synchronizer),
        )

        // When
        val error = assertFailsWith<IllegalStateException> { useCase() }

        // Then
        assertEquals(
            expected = NO_SESSION_MESSAGE,
            actual = error.message,
        )
        assertFalse(synchronizer.hasPushed)
    }

    @Test
    fun `GIVEN a push still being sent WHEN the client drops the session THEN fails and keeps it pending`() = runTest {
        // Given
        val synchronizer = FakeSynchronizer(
            pending = listOf("change"),
            remote = emptyList(),
        )
        synchronizer.isPushGateOpen.value = false
        val useCase = PushAllPendingUseCase(
            backgroundSession = backgroundSession,
            synchronizers = listOf(synchronizer),
        )
        val flush = async { assertFailsWith<IllegalStateException> { useCase() } }
        runCurrent()

        // When
        backgroundSession.isSessionHeld.value = false
        runCurrent()
        synchronizer.isPushGateOpen.value = true
        val error = flush.await()

        // Then
        assertEquals(
            expected = NO_SESSION_MESSAGE,
            actual = error.message,
        )
        assertEquals(listOf("change"), synchronizer.pending.value)
    }

    private companion object {
        const val NO_SESSION_MESSAGE = "The client holds no session to push with"
    }
}

private class FlushingSynchronizer(
    private val shouldFail: Boolean,
) : Synchronizer {
    var hasPushed = false

    override suspend fun seed(now: Long) = error("unused")

    override suspend fun runPushLoop() = error("unused")

    override suspend fun pushPendingOnce() {
        if (shouldFail) error("push failed")
        hasPushed = true
    }

    override suspend fun observeRealtime() = error("unused")

    override suspend fun fetchSnapshot(): FetchedSnapshot = error("unused")

    override suspend fun clearLocal() = error("unused")
}
