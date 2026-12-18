package com.quare.bibleplanner.feature.bibleversion.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.BibleVersionDownloaderFacade
import com.quare.bibleplanner.core.books.domain.usecase.InitializeBibleVersionsUseCase
import com.quare.bibleplanner.core.books.domain.usecase.SetSelectedVersion
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.DeleteVersionNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.platform.domain.usecase.RequestDownloadNotificationPermissionUseCase
import com.quare.bibleplanner.core.search.presentation.FilterSelection
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.UpdateBibleVersionUseCase
import com.quare.bibleplanner.feature.bibleversion.presentation.factory.BibleVersionsUiStateFactory
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterGroup
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilterType
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilters
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
import com.quare.bibleplanner.feature.bibleversion.presentation.model.toAnalyticsValue
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class BibleVersionViewModel internal constructor(
    private val setSelectedVersion: SetSelectedVersion,
    private val downloaderFacade: BibleVersionDownloaderFacade,
    private val initializeBibleVersions: InitializeBibleVersionsUseCase,
    private val updateBibleVersion: UpdateBibleVersionUseCase,
    private val requestDownloadNotificationPermission: RequestDownloadNotificationPermissionUseCase,
    private val navigator: Navigator,
    trackEvent: TrackEvent,
    uiStateFactory: BibleVersionsUiStateFactory,
) : TrackedViewModel<BibleVersionUiEvent>(trackEvent) {
    private val searchTrackDebounceDelay: Duration = 1.seconds
    private val filterOptions: List<BibleVersionFilterType> =
        listOf(BibleVersionFilterType.Downloaded) + Language.entries.map(BibleVersionFilterType::ByLanguage)
    private val filterSelection = FilterSelection(
        options = filterOptions,
        exclusiveGroups = BibleVersionFilterGroup.entries
            .filter(BibleVersionFilterGroup::isExclusive)
            .map { group -> filterOptions.filter { type -> type.group == group }.toSet() },
    )
    private val filters = MutableStateFlow(
        createFilters(
            query = "",
            pinnedVersionId = null,
        ),
    )
    private var searchTrackJob: Job? = null

    val uiState: StateFlow<BibleVersionsUiState> = uiStateFactory
        .create(filters)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BibleVersionsUiState.Loading,
        )

    // Why: SwiftUI and the web can't collect a Flow; they observe the screen through this, built only when asked for.
    val stateWatcher: FlowWatcher<BibleVersionsUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    override fun handleEvent(event: BibleVersionUiEvent) {
        when (event) {
            is BibleVersionUiEvent.OnDownload -> downloadVersion(event.id)

            is BibleVersionUiEvent.OnPause -> pauseDownload(event.id)

            is BibleVersionUiEvent.OnResume -> resumeDownload(event.id)

            is BibleVersionUiEvent.OnUpdate -> updateVersion(event.id)

            is BibleVersionUiEvent.OnDelete -> deleteVersion(event.id)

            is BibleVersionUiEvent.OnSelect -> selectVersion(event.id)

            BibleVersionUiEvent.OnDismiss -> dismiss()

            is BibleVersionUiEvent.OnSearchQueryChange -> changeQuery(event.query)

            is BibleVersionUiEvent.OnSearchSuggestionClick -> pinSuggestion(event.suggestion)

            BibleVersionUiEvent.OnToggleFilterMenu -> updateFilterSelection(filterSelection::toggleMenu)

            BibleVersionUiEvent.OnDismissFilterMenu -> updateFilterSelection(filterSelection::dismissMenu)

            is BibleVersionUiEvent.OnToggleFilter -> toggleFilter(event.filterType)

            BibleVersionUiEvent.OnClearFiltersClick -> clearFilters()

            BibleVersionUiEvent.TryToDownloadBibleVersionsAgain -> {
                viewModelScope.launch {
                    initializeBibleVersions()
                }
            }
        }
    }

    private fun changeQuery(query: String) {
        filters.update {
            it.copy(
                query = query,
                pinnedVersionId = null,
            )
        }
        trackSearchUsed(query)
    }

    private fun pinSuggestion(suggestion: SearchSuggestionModel<String>) {
        // Why: the typed text gave way to the tapped name, so the search it was waiting to track never ended.
        searchTrackJob?.cancel()
        filters.update {
            it.copy(
                query = suggestion.name,
                pinnedVersionId = suggestion.id,
            )
        }
    }

    // Why: the list follows every keystroke, so one event per typing burst, sent once the person stops typing.
    private fun trackSearchUsed(query: String) {
        searchTrackJob?.cancel()
        if (query.isBlank()) return
        searchTrackJob = viewModelScope.launch {
            delay(searchTrackDebounceDelay)
            val resultCount = (uiState.value as? BibleVersionsUiState.Success)
                ?.groups
                ?.sumOf { it.versions.size }
                ?: 0
            trackEvent(
                name = AnalyticsEventNames.BIBLE_VERSION_SEARCH_USED,
                params = mapOf(
                    AnalyticsParams.QUERY_LENGTH to query.length,
                    AnalyticsParams.COUNT to resultCount,
                ),
            )
        }
    }

    private fun toggleFilter(filterType: BibleVersionFilterType) {
        val isActive = filterSelection.toggle(filterType)
        filters.update {
            createFilters(
                query = it.query,
                pinnedVersionId = it.pinnedVersionId,
            )
        }
        trackEvent(
            name = AnalyticsEventNames.BIBLE_VERSION_FILTER_TOGGLED,
            params = buildMap {
                put(AnalyticsParams.FILTER_TYPE, filterType.toAnalyticsValue())
                put(AnalyticsParams.IS_ACTIVE, isActive)
                if (filterType is BibleVersionFilterType.ByLanguage) {
                    put(AnalyticsParams.LANGUAGE, filterType.language.toLocaleTag())
                }
            },
        )
    }

    private fun clearFilters() {
        // Why: a search still waiting to be tracked would report the whole list as its result count.
        searchTrackJob?.cancel()
        filterSelection.clear()
        filters.value = createFilters(
            query = "",
            pinnedVersionId = null,
        )
    }

    private fun updateFilterSelection(change: () -> Unit) {
        change()
        filters.update {
            createFilters(
                query = it.query,
                pinnedVersionId = it.pinnedVersionId,
            )
        }
    }

    private fun createFilters(
        query: String,
        pinnedVersionId: String?,
    ): BibleVersionFilters = BibleVersionFilters(
        query = query,
        pinnedVersionId = pinnedVersionId,
        activeFilters = filterSelection.activeTypes,
        isFilterMenuVisible = filterSelection.isMenuVisible,
    )

    private fun downloadVersion(id: String) {
        downloaderFacade.downloadVersion(id)
        viewModelScope.launch {
            requestDownloadNotificationPermission()
        }
    }

    private fun pauseDownload(id: String) {
        viewModelScope.launch {
            downloaderFacade.pauseDownload(id)
        }
    }

    private fun resumeDownload(id: String) {
        viewModelScope.launch {
            downloaderFacade.downloadVersion(id)
            requestDownloadNotificationPermission()
        }
    }

    private fun updateVersion(id: String) {
        viewModelScope.launch {
            updateBibleVersion(id)
            requestDownloadNotificationPermission()
        }
    }

    private fun deleteVersion(id: String) {
        navigator.navigate(DeleteVersionNavRoute(id))
    }

    private fun selectVersion(id: String) {
        if (!isAlreadySelected(id)) {
            trackEvent(
                name = AnalyticsEventNames.BIBLE_VERSION_SELECTED,
                params = mapOf(AnalyticsParams.VERSION_ID to id),
            )
        }
        viewModelScope.launch {
            setSelectedVersion(id)
        }
    }

    private fun isAlreadySelected(id: String): Boolean = (uiState.value as? BibleVersionsUiState.Success)
        ?.groups
        ?.flatMap(BibleVersionGroupUiModel::versions)
        ?.any { it.version.id == id && it.isSelected } == true

    private fun dismiss() {
        navigator.navigateBack()
    }
}
