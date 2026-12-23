package com.quare.bibleplanner.feature.episodes.domain.usecase.impl

import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeCatalogResultModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeFailureModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeProgressModel
import com.quare.bibleplanner.core.episodes.domain.model.EpisodeSeriesProgressModel
import com.quare.bibleplanner.core.episodes.domain.usecase.impl.ObserveEpisodeCatalogUseCase
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.feature.episodes.FakeEpisodeProgressRepository
import com.quare.bibleplanner.feature.episodes.FakeEpisodesRepository
import com.quare.bibleplanner.feature.episodes.episode
import com.quare.bibleplanner.feature.episodes.progress
import com.quare.bibleplanner.feature.episodes.series
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveEpisodeCatalogUseCaseTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val genesisSeries = series(
        bookId = BookId.GEN,
        episodes = listOf(episode(0), episode(1)),
    )
    private val exodusSeries = series(
        bookId = BookId.EXO,
        episodes = listOf(episode(0)),
    )
    private val publishedCatalog = EpisodeCatalogResultModel.Success(listOf(genesisSeries, exodusSeries))
    private lateinit var episodesRepository: FakeEpisodesRepository
    private lateinit var progressRepository: FakeEpisodeProgressRepository
    private lateinit var emissions: MutableList<EpisodeCatalogModel>

    @Test
    fun `GIVEN a published catalog WHEN observing THEN emits the series with progress and the rest coming soon`() =
        runTest(testDispatcher) {
            // Given
            val genesisProgress = listOf(
                progress(
                    episode = 0,
                    isFinished = true,
                ),
            )
            prepareScenario(
                catalogResult = publishedCatalog,
                genesisProgress = genesisProgress,
            )

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(
                    EpisodeCatalogModel.Loading,
                    EpisodeCatalogModel.Loaded(
                        series = listOf(
                            EpisodeSeriesProgressModel(
                                series = genesisSeries,
                                progress = genesisProgress,
                            ),
                            EpisodeSeriesProgressModel(
                                series = exodusSeries,
                                progress = emptyList(),
                            ),
                        ),
                        comingSoonBookIds = BookId.entries.filterNot { bookId ->
                            bookId == BookId.GEN || bookId == BookId.EXO
                        },
                        hasFailedSeries = false,
                    ),
                ),
                observed,
            )
        }

    @Test
    fun `GIVEN a published catalog WHEN observing THEN fetches the catalog once and no series one by one`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(catalogResult = publishedCatalog)

            // When
            val fetchCount = episodesRepository.catalogFetchCount

            // Then
            assertEquals(1, fetchCount)
            assertTrue(episodesRepository.fetchedBookIds.isEmpty())
        }

    @Test
    fun `GIVEN a loaded catalog WHEN the progress of a series changes THEN emits the catalog with the new progress`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(catalogResult = publishedCatalog)
            val newProgress = listOf(
                progress(
                    episode = 0,
                    positionSeconds = 30.0,
                ),
            )

            // When
            progressRepository.progressOf(BookId.EXO).value = newProgress

            // Then
            val loaded = emissions.last() as EpisodeCatalogModel.Loaded
            assertEquals(
                EpisodeSeriesProgressModel(
                    series = exodusSeries,
                    progress = newProgress,
                ),
                loaded.series.last(),
            )
            assertEquals(64, loaded.comingSoonBookIds.size)
        }

    @Test
    fun `GIVEN the catalog still loading WHEN observing THEN emits only Loading`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            catalogResult = publishedCatalog,
            fetchGate = CompletableDeferred(),
        )

        // When
        val observed = emissions.toList()

        // Then
        assertEquals(listOf<EpisodeCatalogModel>(EpisodeCatalogModel.Loading), observed)
    }

    @Test
    fun `GIVEN a catalog with no published series WHEN observing THEN emits every book of the Bible as coming soon`() =
        runTest(testDispatcher) {
            // Given
            val catalogResult = EpisodeCatalogResultModel.Success(emptyList())
            prepareScenario(catalogResult = catalogResult)

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(
                    EpisodeCatalogModel.Loading,
                    EpisodeCatalogModel.Loaded(
                        series = emptyList(),
                        comingSoonBookIds = BookId.entries.toList(),
                        hasFailedSeries = false,
                    ),
                ),
                observed,
            )
            assertEquals(66, (observed.last() as EpisodeCatalogModel.Loaded).comingSoonBookIds.size)
        }

    @Test
    fun `GIVEN the catalog failing with downloaded series WHEN observing THEN lists only those flagging the failure`() =
        runTest(testDispatcher) {
            // Given
            val catalogResult = EpisodeCatalogResultModel.Failed(
                failure = EpisodeFailureModel.NO_CONNECTION,
                offlineSeries = listOf(exodusSeries),
            )
            prepareScenario(catalogResult = catalogResult)

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(
                    EpisodeCatalogModel.Loading,
                    EpisodeCatalogModel.Loaded(
                        series = listOf(
                            EpisodeSeriesProgressModel(
                                series = exodusSeries,
                                progress = emptyList(),
                            ),
                        ),
                        comingSoonBookIds = emptyList(),
                        hasFailedSeries = true,
                    ),
                ),
                observed,
            )
        }

    @Test
    fun `GIVEN the catalog failing without downloaded series WHEN observing THEN emits Loading then Failed`() =
        runTest(testDispatcher) {
            // Given
            val catalogResult = EpisodeCatalogResultModel.Failed(
                failure = EpisodeFailureModel.NO_CONNECTION,
                offlineSeries = emptyList(),
            )
            prepareScenario(catalogResult = catalogResult)

            // When
            val observed = emissions.toList()

            // Then
            assertEquals(
                listOf(EpisodeCatalogModel.Loading, EpisodeCatalogModel.Failed(EpisodeFailureModel.NO_CONNECTION)),
                observed,
            )
        }

    private fun TestScope.prepareScenario(
        catalogResult: EpisodeCatalogResultModel,
        genesisProgress: List<EpisodeProgressModel> = emptyList(),
        fetchGate: CompletableDeferred<Unit>? = null,
    ) {
        episodesRepository = FakeEpisodesRepository(emptyMap())
        episodesRepository.catalogResult = catalogResult
        episodesRepository.fetchGate = fetchGate
        progressRepository = FakeEpisodeProgressRepository()
        progressRepository.progressOf(BookId.GEN).value = genesisProgress
        val useCase = ObserveEpisodeCatalogUseCase(
            episodesRepository = episodesRepository,
            progressRepository = progressRepository,
        )
        emissions = mutableListOf()
        backgroundScope.launch { useCase().collect { model -> emissions += model } }
    }
}
