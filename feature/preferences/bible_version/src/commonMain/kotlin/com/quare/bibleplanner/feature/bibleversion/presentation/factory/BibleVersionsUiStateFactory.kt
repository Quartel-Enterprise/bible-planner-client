package com.quare.bibleplanner.feature.bibleversion.presentation.factory

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.feature.bibleversion.presentation.helper.BibleVersionMatcher
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilters
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

internal class BibleVersionsUiStateFactory(
    private val getBibleVersions: GetBibleVersionsByLanguageUseCase,
    private val matcher: BibleVersionMatcher,
) {
    // Why: the versions are already on the device, so the list follows every keystroke with no request to wait for.
    fun create(filters: Flow<BibleVersionFilters>): Flow<BibleVersionsUiState> = combine(
        getBibleVersions(),
        filters,
    ) { data, currentFilters ->
        if (data.isEmpty()) {
            BibleVersionsUiState.Error
        } else {
            createSuccess(
                data = data,
                filters = currentFilters,
            )
        }
    }

    private fun createSuccess(
        data: Map<Language, List<BibleModel>>,
        filters: BibleVersionFilters,
    ): BibleVersionsUiState.Success = BibleVersionsUiState.Success(
        groups = data.mapNotNull { (language, versions) ->
            versions
                .filter { bible ->
                    matcher.matches(
                        bible = bible,
                        filters = filters,
                    )
                }.takeIf { it.isNotEmpty() }
                ?.let { matching ->
                    BibleVersionGroupUiModel(
                        language = language,
                        versions = matching,
                    )
                }
        },
        searchQuery = filters.query,
        languageOptions = data.keys.toList(),
        selectedLanguage = filters.language,
        isDownloadedOnly = filters.isDownloadedOnly,
    )
}
