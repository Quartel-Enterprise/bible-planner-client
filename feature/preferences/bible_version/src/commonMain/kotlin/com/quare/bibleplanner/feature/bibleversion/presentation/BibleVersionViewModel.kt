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
import com.quare.bibleplanner.feature.bibleversion.domain.usecase.UpdateBibleVersionUseCase
import com.quare.bibleplanner.feature.bibleversion.presentation.factory.BibleVersionsUiStateFactory
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionFilters
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionGroupUiModel
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionUiEvent
import com.quare.bibleplanner.feature.bibleversion.presentation.model.BibleVersionsUiState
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
    private val filters = MutableStateFlow(BibleVersionFilters.none)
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

            is BibleVersionUiEvent.OnLanguageFilterSelect -> filters.update { it.copy(language = event.language) }

            BibleVersionUiEvent.OnDownloadedFilterToggle -> toggleDownloadedFilter()

            BibleVersionUiEvent.OnClearFiltersClick -> filters.value = BibleVersionFilters.none

            BibleVersionUiEvent.TryToDownloadBibleVersionsAgain -> {
                viewModelScope.launch {
                    initializeBibleVersions()
                }
            }
        }
    }

    private fun changeQuery(query: String) {
        filters.update { it.copy(query = query) }
        trackSearchUsed(query)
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

    private fun toggleDownloadedFilter() {
        val isDownloadedOnly = !filters.value.isDownloadedOnly
        filters.update { it.copy(isDownloadedOnly = isDownloadedOnly) }
        trackEvent(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOADED_FILTER_TOGGLED,
            params = mapOf(AnalyticsParams.IS_ACTIVE to isDownloadedOnly),
        )
    }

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
