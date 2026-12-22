package com.quare.bibleplanner.core.legal.domain.usecase.impl

import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.fake.FakeLegalRepository
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class ObserveLegalDocumentUseCaseTest {
    private val spanishTerms = LegalDocument(
        title = "Términos de servicio",
        updated = LegalDate(
            year = 2026,
            month = 12,
            day = 21,
        ),
        blocks = emptyList(),
    )
    private lateinit var useCase: ObserveLegalDocumentUseCase

    @Test
    fun `GIVEN a saved text WHEN observing its page and language THEN emits it`() = runTest {
        // Given
        prepareScenario(documents = mapOf((LegalPage.TERMS_OF_SERVICE to Language.SPANISH) to spanishTerms))

        // When
        val document = useCase(
            page = LegalPage.TERMS_OF_SERVICE,
            language = Language.SPANISH,
        ).first()

        // Then
        assertEquals(spanishTerms, document)
    }

    @Test
    fun `GIVEN no saved text WHEN observing THEN emits null`() = runTest {
        // Given
        prepareScenario(documents = emptyMap())

        // When
        val document = useCase(
            page = LegalPage.TERMS_OF_SERVICE,
            language = Language.SPANISH,
        ).first()

        // Then
        assertNull(document)
    }

    private fun prepareScenario(documents: Map<Pair<LegalPage, Language>, LegalDocument>) {
        useCase = ObserveLegalDocumentUseCase(
            FakeLegalRepository().also { it.documents.value = documents },
        )
    }
}
