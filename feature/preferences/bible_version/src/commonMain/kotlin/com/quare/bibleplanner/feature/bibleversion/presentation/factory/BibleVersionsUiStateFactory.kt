package com.quare.bibleplanner.feature.bibleversion.presentation.factory

import com.quare.bibleplanner.core.books.domain.model.BibleModel
import com.quare.bibleplanner.core.books.domain.usecase.GetBibleVersionsByLanguageUseCase
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionSyncEnabled
import com.quare.bibleplanner.core.books.domain.usecase.ObserveBibleVersionsFailure
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.user.domain.usecase.ObserveAuthenticatedUserId
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.feature.bibleversion.presentation.helper.BibleVersionMatcher
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilters
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal class BibleVersionsUiStateFactory(
    private val getBibleVersions: GetBibleVersionsByLanguageUseCase,
    private val matcher: BibleVersionMatcher,
    private val observeSyncEnabled: ObserveBibleVersionSyncEnabled,
    private val observeAuthenticatedUserId: ObserveAuthenticatedUserId,
    private val observeBibleVersionsFailure: ObserveBibleVersionsFailure,
) {
    // Why: the versions are already on the device, so the list follows every keystroke with no request to wait for.
    fun create(filters: Flow<BibleVersionFilters>): Flow<BibleVersionsUiState> = combine(
        getBibleVersions(),
        filters,
        observeSyncEnabled(),
        observeAuthenticatedUserId(),
        observeFailureOfEmptyList(),
    ) { data, currentFilters, isSyncEnabled, userId, failureCause ->
        if (data.isEmpty()) {
            BibleVersionsUiState.Error(cause = failureCause)
        } else {
            createSuccess(
                data = data,
                filters = currentFilters,
                isSyncEnabled = isSyncEnabled,
                isLoggedIn = userId != null,
            )
        }
    }

    // Why: finding the cause may ask the network, which a list that is already here must not wait for.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeFailureOfEmptyList(): Flow<ConnectionFailureCause?> = getBibleVersions()
        .map { versions -> versions.isEmpty() }
        .distinctUntilChanged()
        .flatMapLatest { isEmpty -> if (isEmpty) observeBibleVersionsFailure() else flowOf(null) }

    private fun createSuccess(
        data: Map<Language, List<BibleModel>>,
        filters: BibleVersionFilters,
        isSyncEnabled: Boolean,
        isLoggedIn: Boolean,
    ): BibleVersionsUiState.Success {
        val match = matcher.findMatch(
            query = filters.query,
            bibles = data.values.flatten(),
            activeFilters = filters.activeFilters,
            pinnedVersionId = filters.pinnedVersionId,
        )
        return BibleVersionsUiState.Success(
            groups = data.mapNotNull { (language, versions) ->
                versions
                    .filter { bible -> bible.version.id in match.ids }
                    .takeIf { it.isNotEmpty() }
                    ?.let { matching ->
                        BibleVersionGroupUiModel(
                            language = language,
                            versions = matching,
                        )
                    }
            },
            searchQuery = filters.query,
            searchCorrection = match.correction,
            // Why: only the languages there is a version of, in the list's order, after the downloaded filter.
            filterOptions = (
                listOf(BibleVersionFilterType.Downloaded) +
                    data.keys.map(BibleVersionFilterType::ByLanguage)
            ).map { type ->
                FilterOptionModel(
                    type = type,
                    isSelected = type in filters.activeFilters,
                )
            },
            isFilterMenuVisible = filters.isFilterMenuVisible,
            isSyncEnabled = isSyncEnabled,
            isLoggedIn = isLoggedIn,
        )
    }
}
