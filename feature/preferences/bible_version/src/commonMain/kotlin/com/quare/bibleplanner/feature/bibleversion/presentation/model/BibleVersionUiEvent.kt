package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel

sealed interface BibleVersionUiEvent : UiEvent {
    data class OnDownload(
        val id: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_STARTED,
            params = mapOf(
                AnalyticsParams.VERSION_ID to id,
                AnalyticsParams.IS_RESUME to false,
            ),
        )
    }

    data class OnPause(
        val id: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_PAUSED,
            params = mapOf(AnalyticsParams.VERSION_ID to id),
        )
    }

    data class OnResume(
        val id: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_STARTED,
            params = mapOf(
                AnalyticsParams.VERSION_ID to id,
                AnalyticsParams.IS_RESUME to true,
            ),
        )
    }

    data class OnUpdate(
        val id: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_UPDATE_CLICKED,
            params = mapOf(AnalyticsParams.VERSION_ID to id),
        )
    }

    data class OnDelete(
        val id: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_DELETE_CLICKED,
            params = mapOf(AnalyticsParams.VERSION_ID to id),
        )
    }

    data class OnSelect(
        val id: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BIBLE_VERSION_SELECTED,
        )
    }

    data object OnDismiss : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_MANAGER_DISMISSED,
            params = emptyMap(),
        )
    }

    data class OnSearchQueryChange(
        val query: String,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BIBLE_VERSION_SEARCH_USED,
        )
    }

    data class OnSearchSuggestionClick(
        val suggestion: SearchSuggestionModel<String>,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_SEARCH_SUGGESTION_CLICKED,
            params = mapOf(AnalyticsParams.VERSION_ID to suggestion.id),
        )
    }

    data object OnToggleFilterMenu : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_FILTER_MENU_OPENED,
            params = emptyMap(),
        )
    }

    data object OnDismissFilterMenu : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_FILTER_MENU_DISMISSED,
            params = emptyMap(),
        )
    }

    // Why: the ViewModel reports whether the filter ended on or off, which picking another language changes.
    data class OnToggleFilter(
        val filterType: BibleVersionFilterType,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BIBLE_VERSION_FILTER_TOGGLED,
        )
    }

    data object OnClearFiltersClick : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_FILTERS_CLEARED,
            params = emptyMap(),
        )
    }

    data object TryToDownloadBibleVersionsAgain : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_RETRY_CLICKED,
            params = emptyMap(),
        )
    }

    data class SyncToggleClicked(
        val isNewValueOn: Boolean,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.SETTING_SYNC_TOGGLED,
            params = mapOf(
                AnalyticsParams.SETTING to SYNC_SETTING,
                AnalyticsParams.IS_ENABLED to isNewValueOn,
            ),
        )
    }

    data object SyncToggleBlockedClicked : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.SYNC_TOGGLE_BLOCKED_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to SYNC_BLOCKED_SOURCE),
        )
    }

    private companion object {
        const val SYNC_SETTING = "bible_version"
        const val SYNC_BLOCKED_SOURCE = "bible_version"
    }
}
