package com.quare.bibleplanner.core.books.data.repository

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

internal class BibleDownloadFailureRepositoryImplTest {
    private val repository = BibleDownloadFailureRepositoryImpl()

    @Test
    fun `GIVEN a failed version WHEN observing THEN only that version has the failure until it is cleared`() = runTest {
        // Given
        val failure = IllegalStateException("504")
        repository.record(
            versionId = "NVI",
            failure = failure,
        )

        // When
        val observed = repository.observe("NVI").first()
        val ofAnotherVersion = repository.observe("ACF").first()
        repository.clear("NVI")

        // Then
        assertSame(failure, observed)
        assertNull(ofAnotherVersion)
        assertNull(repository.observe("NVI").first())
    }
}
