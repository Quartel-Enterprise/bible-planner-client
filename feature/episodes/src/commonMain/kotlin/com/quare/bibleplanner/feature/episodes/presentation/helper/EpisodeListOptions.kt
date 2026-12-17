package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.search.presentation.FilterSelection
import com.quare.bibleplanner.core.search.presentation.SortSelection
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.core.search.presentation.model.toAnalyticsValue
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeListOptionsModel
import com.quare.bibleplanner.feature.episodes.presentation.model.toAnalyticsValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// Why: the Episodes tab's sort and filter menus, as the Books tab has them; each ViewModel gets its own.
internal class EpisodeListOptions(
    private val trackEvent: TrackEvent,
) {
    private val filterSelection = FilterSelection(
        options = EpisodeFilterType.entries,
        exclusiveGroups = EpisodeFilterType.entries
            .filter { filterType -> filterType.group.isExclusive }
            .groupBy(EpisodeFilterType::group)
            .values
            .map(List<EpisodeFilterType>::toSet),
    )
    private val sortSelection = SortSelection()
    private val mutableState = MutableStateFlow(createSnapshot())

    val state: StateFlow<EpisodeListOptionsModel> = mutableState.asStateFlow()

    fun toggleSortMenu() {
        update(sortSelection::toggleMenu)
    }

    fun dismissSortMenu() {
        update(sortSelection::dismissMenu)
    }

    fun toggleFilterMenu() {
        update(filterSelection::toggleMenu)
    }

    fun dismissFilterMenu() {
        update(filterSelection::dismissMenu)
    }

    fun selectSortOrder(order: NameSortOrder) {
        val sortOrder = sortSelection.select(order)
        mutableState.value = createSnapshot()
        sortOrder?.let { newSortOrder ->
            trackEvent(
                name = AnalyticsEventNames.EPISODES_SORT_CHANGED,
                params = mapOf(AnalyticsParams.SORT_ORDER to newSortOrder.toAnalyticsValue()),
            )
        }
    }

    fun toggleFilter(filterType: EpisodeFilterType) {
        val isActive = filterSelection.toggle(filterType)
        mutableState.value = createSnapshot()
        trackEvent(
            name = AnalyticsEventNames.EPISODES_FILTER_TOGGLED,
            params = mapOf(
                AnalyticsParams.FILTER_TYPE to filterType.toAnalyticsValue(),
                AnalyticsParams.IS_ACTIVE to isActive,
            ),
        )
    }

    private fun update(change: () -> Unit) {
        change()
        mutableState.value = createSnapshot()
    }

    private fun createSnapshot(): EpisodeListOptionsModel = EpisodeListOptionsModel(
        activeFilters = filterSelection.activeTypes,
        filterOptions = filterSelection.toOptions(),
        sortOrder = sortSelection.sortOrder,
        isFilterMenuVisible = filterSelection.isMenuVisible,
        isSortMenuVisible = sortSelection.isMenuVisible,
    )
}
