package com.quare.bibleplanner.core.legal.domain.usecase.impl

import com.quare.bibleplanner.core.legal.fake.FakeLegalRepository
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class RefreshLegalDocumentUseCaseTest {
    private lateinit var useCase: RefreshLegalDocumentUseCase
    private lateinit var repository: FakeLegalRepository

    @Test
    fun `GIVEN a site that answers WHEN refreshing THEN refreshes that page in that language`() = runTest {
        // Given
        prepareScenario(failures = emptyMap())

        // When
        val result = useCase(
            page = LegalPage.PRIVACY_POLICY,
            language = Language.PORTUGUESE_BRAZIL,
        )

        // Then
        assertTrue(result.isSuccess)
        assertEquals(listOf(LegalPage.PRIVACY_POLICY to Language.PORTUGUESE_BRAZIL), repository.refreshes)
    }

    @Test
    fun `GIVEN a failed download WHEN refreshing THEN reports the failure`() = runTest {
        // Given
        prepareScenario(failures = mapOf(LegalPage.PRIVACY_POLICY to IllegalStateException("offline")))

        // When
        val result = useCase(
            page = LegalPage.PRIVACY_POLICY,
            language = Language.ENGLISH,
        )

        // Then
        assertEquals("offline", result.exceptionOrNull()?.message)
    }

    private fun prepareScenario(failures: Map<LegalPage, Exception>) {
        repository = FakeLegalRepository(failures)
        useCase = RefreshLegalDocumentUseCase(repository)
    }
}
