package com.quare.bibleplanner.feature.testertools.domain.usecase.impl

import com.quare.bibleplanner.feature.testertools.domain.model.TesterAction
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionFailure
import com.quare.bibleplanner.feature.testertools.domain.model.TesterActionResult
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuota
import com.quare.bibleplanner.feature.testertools.domain.model.TesterQuotaUsageModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class RunTesterActionUseCaseTest {
    private lateinit var useCase: RunTesterActionUseCase
    private lateinit var sentActions: MutableList<TesterAction>
    private val done = TesterActionResult.Done(
        isProAccount = false,
        quotas = listOf(
            TesterQuotaUsageModel(
                quota = TesterQuota.DAY_STUDY,
                used = 0,
                limit = 3,
            ),
        ),
    )
    private var dayStudyClears = 0
    private var chapterStudyClears = 0

    // How many times each kind of study had been cleared when the server got the action.
    private var clearsSeenByServer = emptyList<Int>()

    @Test
    fun `GIVEN a server that answers the allowances WHEN running an action THEN sends it and answers them`() = runTest {
        // Given
        val done = TesterActionResult.Done(
            isProAccount = true,
            quotas = listOf(
                TesterQuotaUsageModel(
                    quota = TesterQuota.CHAT,
                    used = 5,
                    limit = 5,
                ),
            ),
        )
        prepareScenario(done)

        // When
        val result = useCase(TesterAction.Exhaust(TesterQuota.CHAT))

        // Then
        assertEquals(
            expected = done,
            actual = result,
        )
        assertEquals(
            expected = listOf<TesterAction>(TesterAction.Exhaust(TesterQuota.CHAT)),
            actual = sentActions,
        )
    }

    @Test
    fun `GIVEN a server that refuses WHEN running an action THEN answers the refusal`() = runTest {
        // Given
        val refused = TesterActionResult.Refused(TesterActionFailure.NOT_A_TEST_ACCOUNT)
        prepareScenario(refused)

        // When
        val result = useCase(TesterAction.ReadStatus)

        // Then
        assertEquals(
            expected = refused,
            actual = result,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting the day studies THEN clears the day studies only`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Reset(TesterQuota.DAY_STUDY))

        // Then
        assertCleared(
            dayStudies = 1,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting the chapter studies THEN clears the chapter studies only`() =
        runTest {
            // Given
            prepareScenario(done)

            // When
            useCase(TesterAction.Reset(TesterQuota.CHAPTER_STUDY))

            // Then
            assertCleared(
                dayStudies = 0,
                chapterStudies = 1,
            )
        }

    @Test
    fun `GIVEN a server that accepts WHEN resetting the rewarded studies THEN clears both kinds of study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Reset(TesterQuota.REWARDED_STUDY))

        // Then
        assertCleared(
            dayStudies = 1,
            chapterStudies = 1,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting every allowance THEN clears both kinds of study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.ResetAll)

        // Then
        assertCleared(
            dayStudies = 1,
            chapterStudies = 1,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting the chat THEN clears no study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Reset(TesterQuota.CHAT))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting the listening THEN clears no study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Reset(TesterQuota.CHAPTER_LISTENING))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN using up the day studies THEN clears no study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Exhaust(TesterQuota.DAY_STUDY))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN using up the chapter studies THEN clears no study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Exhaust(TesterQuota.CHAPTER_STUDY))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN using up the rewarded studies THEN clears no study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.Exhaust(TesterQuota.REWARDED_STUDY))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that answers the allowances WHEN reading the status THEN clears no study`() = runTest {
        // Given
        prepareScenario(done)

        // When
        useCase(TesterAction.ReadStatus)

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that refuses WHEN resetting the day studies THEN clears no study`() = runTest {
        // Given
        prepareScenario(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // When
        useCase(TesterAction.Reset(TesterQuota.DAY_STUDY))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that refuses WHEN resetting the rewarded studies THEN clears no study`() = runTest {
        // Given
        prepareScenario(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // When
        useCase(TesterAction.Reset(TesterQuota.REWARDED_STUDY))

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that refuses WHEN resetting every allowance THEN clears no study`() = runTest {
        // Given
        prepareScenario(TesterActionResult.Refused(TesterActionFailure.UNAVAILABLE))

        // When
        useCase(TesterAction.ResetAll)

        // Then
        assertCleared(
            dayStudies = 0,
            chapterStudies = 0,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting every allowance THEN answers what the server answered`() = runTest {
        // Given
        prepareScenario(done)

        // When
        val result = useCase(TesterAction.ResetAll)

        // Then
        assertEquals(
            expected = done,
            actual = result,
        )
        assertEquals(
            expected = listOf<TesterAction>(TesterAction.ResetAll),
            actual = sentActions,
        )
    }

    @Test
    fun `GIVEN a server that accepts WHEN resetting every allowance THEN clears only after the server got it`() =
        runTest {
            // Given
            prepareScenario(done)

            // When
            useCase(TesterAction.ResetAll)

            // Then
            assertEquals(
                expected = listOf(0, 0),
                actual = clearsSeenByServer,
            )
        }

    @Test
    fun `GIVEN day studies that fail to clear WHEN resetting them THEN still answers what the server answered`() =
        runTest {
            // Given
            prepareScenario(
                result = done,
                clearDayStudies = { throw IllegalStateException("The database is locked") },
            )

            // When
            val result = runCatching { useCase(TesterAction.Reset(TesterQuota.DAY_STUDY)) }

            // Then
            assertEquals(
                expected = Result.success<TesterActionResult>(done),
                actual = result,
            )
        }

    @Test
    fun `GIVEN chapter studies that fail to clear WHEN resetting them THEN still answers what the server answered`() =
        runTest {
            // Given
            prepareScenario(
                result = done,
                clearChapterStudies = { throw IllegalStateException("The database is locked") },
            )

            // When
            val result = runCatching { useCase(TesterAction.Reset(TesterQuota.CHAPTER_STUDY)) }

            // Then
            assertEquals(
                expected = Result.success<TesterActionResult>(done),
                actual = result,
            )
        }

    @Test
    fun `GIVEN day studies that fail to clear WHEN resetting every allowance THEN still answers the server answer`() =
        runTest {
            // Given
            prepareScenario(
                result = done,
                clearDayStudies = { throw IllegalStateException("The database is locked") },
            )

            // When
            val result = runCatching { useCase(TesterAction.ResetAll) }

            // Then
            assertEquals(
                expected = Result.success<TesterActionResult>(done),
                actual = result,
            )
        }

    @Test
    fun `GIVEN chapter studies that fail to clear WHEN resetting the rewarded studies THEN still answers the server`() =
        runTest {
            // Given
            prepareScenario(
                result = done,
                clearChapterStudies = { throw IllegalStateException("The database is locked") },
            )

            // When
            val result = runCatching { useCase(TesterAction.Reset(TesterQuota.REWARDED_STUDY)) }

            // Then
            assertEquals(
                expected = Result.success<TesterActionResult>(done),
                actual = result,
            )
        }

    @Test
    fun `GIVEN both kinds of study that fail to clear WHEN resetting every allowance THEN still answers the server`() =
        runTest {
            // Given
            prepareScenario(
                result = done,
                clearDayStudies = { throw IllegalStateException("The day studies are locked") },
                clearChapterStudies = { throw IllegalArgumentException("The chapter studies are locked") },
            )

            // When
            val result = runCatching { useCase(TesterAction.ResetAll) }

            // Then
            assertEquals(
                expected = Result.success<TesterActionResult>(done),
                actual = result,
            )
        }

    @Test
    fun `GIVEN a reset whose studies are still being cleared WHEN it is cancelled THEN the cancellation is kept`() =
        runTest {
            // Given
            val neverCleared = CompletableDeferred<Unit>()
            prepareScenario(
                result = done,
                clearDayStudies = { neverCleared.await() },
            )
            var result: TesterActionResult? = null
            val reset = launch(start = CoroutineStart.UNDISPATCHED) {
                result = useCase(TesterAction.Reset(TesterQuota.DAY_STUDY))
            }

            // When
            reset.cancelAndJoin()

            // Then
            assertTrue(reset.isCancelled)
            assertNull(result)
        }

    private fun assertCleared(
        dayStudies: Int,
        chapterStudies: Int,
    ) {
        assertEquals(
            expected = dayStudies,
            actual = dayStudyClears,
            message = "day studies cleared",
        )
        assertEquals(
            expected = chapterStudies,
            actual = chapterStudyClears,
            message = "chapter studies cleared",
        )
    }

    // Each clear is counted before it runs, so one that fails still counts as tried.
    private fun prepareScenario(
        result: TesterActionResult,
        clearDayStudies: suspend () -> Unit = {},
        clearChapterStudies: suspend () -> Unit = {},
    ) {
        sentActions = mutableListOf()
        val sent = sentActions
        dayStudyClears = 0
        chapterStudyClears = 0
        useCase = RunTesterActionUseCase(
            repository = { action ->
                sent += action
                clearsSeenByServer = listOf(dayStudyClears, chapterStudyClears)
                result
            },
            clearDayStudyLocalData = {
                dayStudyClears++
                clearDayStudies()
            },
            clearChapterStudyLocalData = {
                chapterStudyClears++
                clearChapterStudies()
            },
        )
    }
}
