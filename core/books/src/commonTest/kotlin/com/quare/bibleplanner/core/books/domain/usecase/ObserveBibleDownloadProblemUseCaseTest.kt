package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.BibleDownloadProblemModel
import com.quare.bibleplanner.core.books.testing.FakeBibleDownloadFailureRepository
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ObserveBibleDownloadProblemUseCaseTest {
    private val repository = FakeBibleDownloadFailureRepository()
    private lateinit var observeProblem: ObserveBibleDownloadProblemUseCase

    @Test
    fun `GIVEN a download that did not fail WHEN observing THEN has no problem`() = runTest {
        // Given
        prepareScenario(failure = null)

        // When
        val problem = observeProblem(VERSION_ID).first()

        // Then
        assertNull(problem)
    }

    @Test
    fun `GIVEN a full device WHEN observing THEN the storage is the problem`() = runTest {
        listOf(
            "Error code: 13, message: database or disk is full",
            "write failed: ENOSPC (No space left on device)",
            "QuotaExceededError",
        ).forEach { message ->
            // Given
            prepareScenario(failure = IllegalStateException("Could not save", RuntimeException(message)))

            // When
            val problem = observeProblem(VERSION_ID).first { it != null }

            // Then
            assertEquals(BibleDownloadProblemModel.NoStorage, problem)
        }
    }

    @Test
    fun `GIVEN a failure of the connection WHEN observing THEN has its cause`() = runTest {
        // Given
        prepareScenario(
            failure = IllegalStateException("504"),
            cause = ConnectionFailureCause.SERVER,
        )

        // When
        val problem = observeProblem(VERSION_ID).first { it != null }

        // Then
        assertEquals(BibleDownloadProblemModel.Connection(ConnectionFailureCause.SERVER), problem)
    }

    @Test
    fun `GIVEN a failure of another kind WHEN observing THEN has no problem to tell`() = runTest {
        // Given
        prepareScenario(failure = IllegalStateException("Version not found"))

        // When
        val problem = observeProblem(VERSION_ID).first()

        // Then
        assertNull(problem)
    }

    @Test
    fun `GIVEN a diagnosis still under way WHEN observing THEN tells nothing meanwhile instead of waiting`() = runTest {
        // Given
        repository.record(
            versionId = VERSION_ID,
            failure = IllegalStateException("timeout"),
        )
        observeProblem = ObserveBibleDownloadProblemUseCase(
            repository = repository,
            findConnectionFailureCause = { awaitCancellation() },
        )

        // When
        val problem = observeProblem(VERSION_ID).first()

        // Then
        assertNull(problem)
    }

    private fun prepareScenario(
        failure: Throwable?,
        cause: ConnectionFailureCause? = null,
    ) {
        failure?.let {
            repository.record(
                versionId = VERSION_ID,
                failure = it,
            )
        }
        observeProblem = ObserveBibleDownloadProblemUseCase(
            repository = repository,
            findConnectionFailureCause = { cause },
        )
    }

    private companion object {
        const val VERSION_ID = "NVI"
    }
}
