package com.quare.bibleplanner.core.legal.domain.usecase.impl

import com.quare.bibleplanner.core.legal.fake.FakeLegalRepository
import com.quare.bibleplanner.core.model.legal.LegalPage
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class PrefetchLegalDocumentsUseCaseTest {
    // A shared flow, which hands a repeated language on, where a state flow would drop it.
    private val languages = MutableSharedFlow<Language>(replay = 1)
    private lateinit var useCase: PrefetchLegalDocumentsUseCase
    private lateinit var repository: FakeLegalRepository

    @Test
    fun `GIVEN the app in portuguese WHEN prefetching THEN refreshes both pages in portuguese`() = runTest {
        // Given
        prepareScenario()
        languages.emit(Language.PORTUGUESE_BRAZIL)

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals(
            listOf(
                LegalPage.PRIVACY_POLICY to Language.PORTUGUESE_BRAZIL,
                LegalPage.TERMS_OF_SERVICE to Language.PORTUGUESE_BRAZIL,
            ),
            repository.refreshes.sortedBy { (page, _) -> page },
        )
    }

    @Test
    fun `GIVEN a prefetch in english WHEN the language changes THEN refreshes both pages in the new one`() = runTest {
        // Given
        prepareScenario()
        languages.emit(Language.ENGLISH)
        backgroundScope.launch { useCase() }
        runCurrent()
        repository.refreshes.clear()

        // When
        languages.emit(Language.SPANISH)
        runCurrent()

        // Then
        assertEquals(
            listOf(
                LegalPage.PRIVACY_POLICY to Language.SPANISH,
                LegalPage.TERMS_OF_SERVICE to Language.SPANISH,
            ),
            repository.refreshes.sortedBy { (page, _) -> page },
        )
    }

    @Test
    fun `GIVEN a prefetch in english WHEN the same language comes again THEN refreshes nothing more`() = runTest {
        // Given
        prepareScenario()
        languages.emit(Language.ENGLISH)
        backgroundScope.launch { useCase() }
        runCurrent()
        repository.refreshes.clear()

        // When
        languages.emit(Language.ENGLISH)
        runCurrent()

        // Then
        assertEquals(emptyList(), repository.refreshes)
    }

    @Test
    fun `GIVEN a page that fails WHEN prefetching THEN the other one is still refreshed`() = runTest {
        // Given
        prepareScenario(failures = mapOf(LegalPage.PRIVACY_POLICY to IllegalStateException("offline")))
        languages.emit(Language.ENGLISH)

        // When
        backgroundScope.launch { useCase() }
        runCurrent()

        // Then
        assertEquals(
            setOf(LegalPage.PRIVACY_POLICY, LegalPage.TERMS_OF_SERVICE),
            repository.refreshes.map { (page, _) -> page }.toSet(),
        )
    }

    @Test
    fun `GIVEN both pages failed WHEN the language changes THEN tries both again in the new one`() = runTest {
        // Given
        prepareScenario(
            failures = LegalPage.entries.associateWith { IllegalStateException("offline") },
        )
        languages.emit(Language.ENGLISH)
        backgroundScope.launch { useCase() }
        runCurrent()
        repository.refreshes.clear()

        // When
        languages.emit(Language.SPANISH)
        runCurrent()

        // Then
        assertEquals(2, repository.refreshes.count { (_, language) -> language == Language.SPANISH })
    }

    @Test
    fun `GIVEN the web WHEN prefetching THEN returns without refreshing anything`() = runTest {
        // Given
        prepareScenario(platform = Platform.Web)
        languages.emit(Language.ENGLISH)

        // When
        useCase()

        // Then
        assertEquals(emptyList(), repository.refreshes)
    }

    private fun prepareScenario(
        platform: Platform = Platform.Android,
        failures: Map<LegalPage, Exception> = emptyMap(),
    ) {
        repository = FakeLegalRepository(failures)
        useCase = PrefetchLegalDocumentsUseCase(
            platform = platform,
            getAppLanguageFlow = { languages },
            repository = repository,
        )
    }
}
