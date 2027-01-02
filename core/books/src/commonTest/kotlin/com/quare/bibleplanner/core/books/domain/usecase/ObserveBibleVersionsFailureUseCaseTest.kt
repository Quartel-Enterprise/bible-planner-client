package com.quare.bibleplanner.core.books.domain.usecase

import com.quare.bibleplanner.core.books.domain.model.VersionModel
import com.quare.bibleplanner.core.books.domain.repository.BibleVersionRepository
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class ObserveBibleVersionsFailureUseCaseTest {
    private lateinit var observeFailure: ObserveBibleVersionsFailureUseCase

    @Test
    fun `GIVEN a list that failed and then loaded WHEN observing THEN tells the cause and then none`() = runTest {
        // Given
        prepareScenario(failures = flowOf(IllegalStateException("The server failed"), null))

        // When
        val causes = observeFailure().toList()

        // Then
        assertEquals(listOf(ConnectionFailureCause.SERVER, null), causes)
    }

    private fun prepareScenario(failures: Flow<Throwable?>) {
        observeFailure = ObserveBibleVersionsFailureUseCase(
            repository = FailingBibleVersionRepository(failures),
            findConnectionFailureCause = { ConnectionFailureCause.SERVER },
        )
    }
}

private class FailingBibleVersionRepository(
    private val failures: Flow<Throwable?>,
) : BibleVersionRepository {
    override suspend fun getVersions(forceRefresh: Boolean): Result<List<VersionModel>> = error("Unexpected call")

    override fun observeLastFailure(): Flow<Throwable?> = failures

    override fun observeVersions(): Flow<List<VersionModel>> = error("Unexpected call")
}
