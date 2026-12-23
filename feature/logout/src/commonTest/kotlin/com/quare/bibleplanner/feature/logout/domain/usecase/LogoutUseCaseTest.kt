package com.quare.bibleplanner.feature.logout.domain.usecase

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.time.Duration.Companion.seconds

internal class LogoutUseCaseTest {
    private val flushTimeout = 5.seconds
    private lateinit var useCase: LogoutUseCase
    private var pushCalls = 0
    private var endSessionCalls = 0
    private lateinit var signOutSteps: MutableList<String>

    @Test
    fun `GIVEN a successful flush WHEN logging out THEN syncs ends the session and finishes with its result`() =
        runTest {
            // Given
            prepareScenario(
                pushResult = Result.success(Unit),
                endSessionResult = Result.success(Unit),
            )

            // When
            val progress = useCase(shouldFlushPending = true).toList()

            // Then
            assertEquals(
                listOf(
                    LogoutProgress.InProgress(LogoutPhase.SYNCING),
                    LogoutProgress.InProgress(LogoutPhase.ENDING_SESSION),
                    LogoutProgress.Finished(Result.success(Unit)),
                ),
                progress,
            )
            assertEquals(1, pushCalls)
            assertEquals(1, endSessionCalls)
        }

    @Test
    fun `GIVEN a failing flush WHEN logging out THEN aborts with a flush failure without ending the session`() =
        runTest {
            // Given
            prepareScenario(
                pushResult = Result.failure(IllegalStateException("offline")),
                endSessionResult = Result.success(Unit),
            )

            // When
            val progress = useCase(shouldFlushPending = true).toList()

            // Then
            assertEquals(LogoutProgress.InProgress(LogoutPhase.SYNCING), progress.first())
            val finished = assertIs<LogoutProgress.Finished>(progress.last())
            val error = assertIs<LogoutFlushFailedException>(finished.result.exceptionOrNull())
            assertEquals("offline", error.cause?.message)
            assertEquals(2, progress.size)
            assertEquals(emptyList(), signOutSteps)
        }

    @Test
    fun `GIVEN the user signs out anyway WHEN logging out THEN skips the flush and ends the session`() = runTest {
        // Given
        prepareScenario(
            pushResult = Result.success(Unit),
            endSessionResult = Result.success(Unit),
        )

        // When
        val progress = useCase(shouldFlushPending = false).toList()

        // Then
        assertEquals(
            listOf(
                LogoutProgress.InProgress(LogoutPhase.ENDING_SESSION),
                LogoutProgress.Finished(Result.success(Unit)),
            ),
            progress,
        )
        assertEquals(0, pushCalls)
    }

    @Test
    fun `GIVEN connected watches WHEN logging out THEN signs them out while this session still works`() = runTest {
        // Given
        prepareScenario(
            pushResult = Result.success(Unit),
            endSessionResult = Result.success(Unit),
        )

        // When
        useCase(shouldFlushPending = true).toList()

        // Then
        assertEquals(listOf(WATCHES_STEP, SESSION_STEP), signOutSteps)
    }

    @Test
    fun `GIVEN a sign-out failure WHEN logging out THEN finishes with that failure`() = runTest {
        // Given
        val failure = Result.failure<Unit>(IllegalStateException("sign out failed"))
        prepareScenario(
            pushResult = Result.success(Unit),
            endSessionResult = failure,
        )

        // When
        val progress = useCase(shouldFlushPending = false).toList()

        // Then
        assertEquals(LogoutProgress.Finished(failure), progress.last())
    }

    private fun prepareScenario(
        pushResult: Result<Unit>,
        endSessionResult: Result<Unit>,
    ) {
        pushCalls = 0
        endSessionCalls = 0
        signOutSteps = mutableListOf()
        useCase = LogoutUseCase(
            flushPendingChanges = FlushPendingChangesUseCase(
                pushAllPending = {
                    pushCalls++
                    pushResult.getOrThrow()
                },
                flushTimeout = flushTimeout,
            ),
            signOutWatches = { signOutSteps += WATCHES_STEP },
            endSession = {
                endSessionCalls++
                signOutSteps += SESSION_STEP
                endSessionResult
            },
        )
    }

    private companion object {
        const val WATCHES_STEP = "watches"
        const val SESSION_STEP = "session"
    }
}
