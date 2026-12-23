package com.quare.bibleplanner.core.watch.domain.usecase

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.watch.domain.model.WatchEpisodesModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveWatchEpisodesUseCaseTest {
    private val failedCatalog = EpisodeCatalogModel.Failed(EpisodeFailureModel.NO_CONNECTION)

    private lateinit var catalog: MutableStateFlow<EpisodeCatalogModel>
    private lateinit var language: MutableStateFlow<Language>
    private lateinit var isPro: MutableStateFlow<Boolean>
    private lateinit var useCase: ObserveWatchEpisodesUseCase
    private lateinit var emissions: MutableList<WatchEpisodesModel>
    private var catalogRequestCount = 0

    @Test
    fun `GIVEN a Pro account in Spanish WHEN observing THEN gives the catalog with its language and subscription`() =
        runTest {
            // Given
            prepareScenario(
                language = Language.SPANISH,
                isPro = true,
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                listOf(
                    WatchEpisodesModel(
                        catalog = EpisodeCatalogModel.Loading,
                        language = Language.SPANISH,
                        isPro = true,
                    ),
                ),
                emissions,
            )
        }

    @Test
    fun `GIVEN a catalog loading WHEN it fails THEN gives the failure`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        catalog.value = failedCatalog
        runCurrent()

        // Then
        assertEquals(failedCatalog, emissions.last().catalog)
    }

    @Test
    fun `GIVEN a free account WHEN it subscribes and changes the language THEN follows both`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        isPro.value = true
        runCurrent()
        language.value = Language.PORTUGUESE_BRAZIL
        runCurrent()

        // Then
        assertEquals(
            listOf(
                Language.ENGLISH to false,
                Language.ENGLISH to true,
                Language.PORTUGUESE_BRAZIL to true,
            ),
            emissions.map { episodes -> episodes.language to episodes.isPro },
        )
    }

    @Test
    fun `GIVEN a catalog already observed WHEN observing again THEN asks for it again`() = runTest {
        // Given
        prepareScenario()
        runCurrent()

        // When
        useCase().first()

        // Then
        assertEquals(2, catalogRequestCount)
    }

    private fun TestScope.prepareScenario(
        language: Language = Language.ENGLISH,
        isPro: Boolean = false,
    ) {
        catalog = MutableStateFlow(EpisodeCatalogModel.Loading)
        this@ObserveWatchEpisodesUseCaseTest.language = MutableStateFlow(language)
        this@ObserveWatchEpisodesUseCaseTest.isPro = MutableStateFlow(isPro)
        useCase = ObserveWatchEpisodesUseCase(
            observeEpisodeCatalog = {
                flow {
                    catalogRequestCount++
                    emitAll(catalog)
                }
            },
            getAppLanguage = { this@ObserveWatchEpisodesUseCaseTest.language },
            observeIsProUser = { this@ObserveWatchEpisodesUseCaseTest.isPro },
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase().collect(emissions::add) }
    }
}
