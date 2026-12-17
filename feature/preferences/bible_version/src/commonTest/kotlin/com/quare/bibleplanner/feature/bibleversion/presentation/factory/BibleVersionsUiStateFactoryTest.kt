package com.quare.bibleplanner.feature.bibleversion.presentation.factory

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
import com.quare.bibleplanner.core.model.downloadstatus.DownloadStatusModel
import com.quare.bibleplanner.core.search.domain.usecase.impl.MatchNamesUseCase
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.feature.bibleversion.fake.bibleModel
import com.quare.bibleplanner.feature.bibleversion.presentation.helper.BibleVersionMatcher
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilters
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class BibleVersionsUiStateFactoryTest {
    private val acf = bibleModel(
        id = "ACF",
        name = "Almeida Corrigida Fiel",
        isSelected = true,
        downloadStatus = DownloadStatusModel.NotStarted,
    )
    private val ara = bibleModel(
        id = "ARA",
        name = "Almeida Revista e Atualizada",
    )
    private val kjv = bibleModel(
        id = "KJV",
        language = Language.ENGLISH,
        name = "King James Version",
    )
    private val niv = bibleModel(
        id = "NIV",
        language = Language.ENGLISH,
        name = "New International Version",
        downloadStatus = DownloadStatusModel.InProgress.Downloading(progress = 0.3f),
    )
    private val nvi = bibleModel(
        id = "NVIES",
        language = Language.SPANISH,
        name = "Nueva Version Internacional",
        downloadStatus = DownloadStatusModel.InProgress.Paused(progress = 0.6f),
    )
    private lateinit var factory: BibleVersionsUiStateFactory

    @Test
    fun `GIVEN an available version WHEN creating the state THEN shows the versions grouped by language`() = runTest {
        // Given
        prepareScenario(bibles = listOf(acf))

        // When
        val state = createState(filters())

        // Then
        assertEquals(
            expected = BibleVersionsUiState.Success(
                groups = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.PORTUGUESE_BRAZIL,
                        versions = listOf(acf),
                    ),
                ),
                searchQuery = "",
                filterOptions = listOf(
                    FilterOptionModel(
                        type = BibleVersionFilterType.Downloaded,
                        isSelected = false,
                    ),
                    FilterOptionModel(
                        type = BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                        isSelected = false,
                    ),
                ),
                isFilterMenuVisible = false,
            ),
            actual = state,
        )
    }

    @Test
    fun `GIVEN no version available WHEN creating the state THEN shows an error`() = runTest {
        // Given
        prepareScenario(bibles = emptyList())

        // When
        val state = createState(filters())

        // Then
        assertEquals(
            expected = BibleVersionsUiState.Error,
            actual = state,
        )
    }

    @Test
    fun `GIVEN a query some languages match WHEN creating the state THEN keeps their groups in order only`() = runTest {
        // Given
        prepareScenario(
            bibles = listOf(acf, kjv, niv, nvi),
            appLanguage = Language.SPANISH,
        )

        // When
        val state = createState(filters(query = "version"))

        // Then
        assertEquals(
            expected = listOf(
                BibleVersionGroupUiModel(
                    language = Language.SPANISH,
                    versions = listOf(nvi),
                ),
                BibleVersionGroupUiModel(
                    language = Language.ENGLISH,
                    versions = listOf(kjv, niv),
                ),
            ),
            actual = assertIs<BibleVersionsUiState.Success>(state).groups,
        )
    }

    @Test
    fun `GIVEN three languages WHEN creating the state THEN lists downloaded then the languages in group order`() =
        runTest {
            // Given
            prepareScenario(
                bibles = listOf(acf, kjv, nvi),
                appLanguage = Language.SPANISH,
            )

            // When
            val state = createState(filters(query = "king"))

            // Then
            assertEquals(
                expected = listOf(
                    BibleVersionFilterType.Downloaded,
                    BibleVersionFilterType.ByLanguage(Language.SPANISH),
                    BibleVersionFilterType.ByLanguage(Language.ENGLISH),
                    BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                ),
                actual = assertIs<BibleVersionsUiState.Success>(state).filterOptions.map { it.type },
            )
        }

    @Test
    fun `GIVEN no version of a language WHEN creating the state THEN does not offer a filter for that language`() =
        runTest {
            // Given
            prepareScenario(
                bibles = listOf(acf, kjv),
                appLanguage = Language.ENGLISH,
            )

            // When
            val state = createState(filters())

            // Then
            assertEquals(
                expected = listOf(
                    BibleVersionFilterType.Downloaded,
                    BibleVersionFilterType.ByLanguage(Language.ENGLISH),
                    BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                ),
                actual = assertIs<BibleVersionsUiState.Success>(state).filterOptions.map { it.type },
            )
        }

    @Test
    fun `GIVEN a language filter on WHEN creating the state THEN shows only that language and marks it selected`() =
        runTest {
            // Given
            prepareScenario(bibles = listOf(acf, ara, kjv, niv))

            // When
            val state = createState(
                filters(activeFilters = setOf(BibleVersionFilterType.ByLanguage(Language.ENGLISH))),
            )

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(state)
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.ENGLISH,
                        versions = listOf(kjv, niv),
                    ),
                ),
                actual = success.groups,
            )
            assertEquals(
                expected = listOf(
                    FilterOptionModel(
                        type = BibleVersionFilterType.Downloaded,
                        isSelected = false,
                    ),
                    FilterOptionModel(
                        type = BibleVersionFilterType.ByLanguage(Language.PORTUGUESE_BRAZIL),
                        isSelected = false,
                    ),
                    FilterOptionModel(
                        type = BibleVersionFilterType.ByLanguage(Language.ENGLISH),
                        isSelected = true,
                    ),
                ),
                actual = success.filterOptions,
            )
            assertTrue(success.isFiltering)
        }

    @Test
    fun `GIVEN only a query WHEN creating the state THEN echoes the query and is not filtering`() = runTest {
        // Given
        prepareScenario(bibles = listOf(acf, ara))

        // When
        val state = createState(filters(query = "fiel"))

        // Then
        val success = assertIs<BibleVersionsUiState.Success>(state)
        assertEquals(
            expected = "fiel",
            actual = success.searchQuery,
        )
        assertEquals(
            expected = listOf(
                BibleVersionGroupUiModel(
                    language = Language.PORTUGUESE_BRAZIL,
                    versions = listOf(acf),
                ),
            ),
            actual = success.groups,
        )
        assertFalse(success.isFiltering)
        assertFalse(success.hasNoResults)
    }

    @Test
    fun `GIVEN a query no version matches WHEN creating the state THEN has no results`() = runTest {
        // Given
        prepareScenario(bibles = listOf(acf, kjv))

        // When
        val state = createState(filters(query = "zzzzzzzz"))

        // Then
        val success = assertIs<BibleVersionsUiState.Success>(state)
        assertEquals(
            expected = emptyList(),
            actual = success.groups,
        )
        assertTrue(success.hasNoResults)
        assertFalse(success.isFiltering)
    }

    @Test
    fun `GIVEN downloaded on and none downloaded WHEN creating the state THEN has no results while filtering`() =
        runTest {
            // Given
            prepareScenario(bibles = listOf(acf, niv, nvi))

            // When
            val state = createState(filters(activeFilters = setOf(BibleVersionFilterType.Downloaded)))

            // Then
            val success = assertIs<BibleVersionsUiState.Success>(state)
            assertTrue(success.hasNoResults)
            assertTrue(success.isFiltering)
        }

    @Test
    fun `GIVEN the selected version is not downloaded WHEN filtering by downloaded THEN hides the selected version`() =
        runTest {
            // Given
            prepareScenario(bibles = listOf(acf, ara))

            // When
            val state = createState(filters(activeFilters = setOf(BibleVersionFilterType.Downloaded)))

            // Then
            assertEquals(
                expected = listOf(
                    BibleVersionGroupUiModel(
                        language = Language.PORTUGUESE_BRAZIL,
                        versions = listOf(ara),
                    ),
                ),
                actual = assertIs<BibleVersionsUiState.Success>(state).groups,
            )
        }

    @Test
    fun `GIVEN the filter menu open WHEN creating the state THEN shows the menu as visible`() = runTest {
        // Given
        prepareScenario(bibles = listOf(acf))

        // When
        val state = createState(filters(isFilterMenuVisible = true))

        // Then
        assertTrue(assertIs<BibleVersionsUiState.Success>(state).isFilterMenuVisible)
    }

    private suspend fun createState(filters: BibleVersionFilters): BibleVersionsUiState =
        factory.create(flowOf(filters)).first()

    private fun filters(
        query: String = "",
        activeFilters: Set<BibleVersionFilterType> = emptySet(),
        isFilterMenuVisible: Boolean = false,
    ): BibleVersionFilters = BibleVersionFilters(
        query = query,
        activeFilters = activeFilters,
        isFilterMenuVisible = isFilterMenuVisible,
    )

    private fun prepareScenario(
        bibles: List<BibleModel>,
        appLanguage: Language = Language.PORTUGUESE_BRAZIL,
    ) {
        factory = BibleVersionsUiStateFactory(
            getBibleVersions = GetBibleVersionsByLanguageUseCase(
                repository = FakeBibleRepository(
                    bibles = bibles,
                    selectedVersionId = "ACF",
                ),
                getAppLanguageFlow = { flowOf(appLanguage) },
            ),
            matcher = BibleVersionMatcher(MatchNamesUseCase()),
        )
    }
}
