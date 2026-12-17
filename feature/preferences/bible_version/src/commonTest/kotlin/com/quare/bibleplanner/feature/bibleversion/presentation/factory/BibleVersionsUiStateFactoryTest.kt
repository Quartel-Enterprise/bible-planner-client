package com.quare.bibleplanner.feature.bibleversion.presentation.factory

import com.quare.bibleplanner.core.books.testing.FakeBibleRepository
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

internal class BibleVersionsUiStateFactoryTest {
    @Test
    fun `GIVEN an available version WHEN creating the state THEN shows the versions grouped by language`() = runTest {
        // Given
        val acf = bibleModel("ACF")
        val factory = createFactory(
            FakeBibleRepository(
                bibles = listOf(acf),
                selectedVersionId = "ACF",
            ),
        )

        // When
        val state = factory
            .create(
                flowOf(
                    BibleVersionFilters(
                        query = "",
                        activeFilters = emptySet(),
                        isFilterMenuVisible = false,
                    ),
                ),
            ).first()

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
        val factory = createFactory(
            FakeBibleRepository(
                bibles = emptyList(),
                selectedVersionId = "ACF",
            ),
        )

        // When
        val state = factory
            .create(
                flowOf(
                    BibleVersionFilters(
                        query = "",
                        activeFilters = emptySet(),
                        isFilterMenuVisible = false,
                    ),
                ),
            ).first()

        // Then
        assertEquals(
            expected = BibleVersionsUiState.Error,
            actual = state,
        )
    }

    private fun createFactory(repository: FakeBibleRepository): BibleVersionsUiStateFactory =
        BibleVersionsUiStateFactory(
            getBibleVersions = GetBibleVersionsByLanguageUseCase(
                repository = repository,
                getAppLanguageFlow = { flowOf(Language.PORTUGUESE_BRAZIL) },
            ),
            matcher = BibleVersionMatcher(MatchNamesUseCase()),
        )
}
