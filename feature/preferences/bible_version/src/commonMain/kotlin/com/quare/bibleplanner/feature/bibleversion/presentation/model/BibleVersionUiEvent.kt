package com.quare.bibleplanner.feature.bibleversion.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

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

    data class OnLanguageFilterSelect(
        val language: Language?,
    ) : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_LANGUAGE_FILTER_CHANGED,
            params = mapOf(AnalyticsParams.LANGUAGE to (language?.toLocaleTag() ?: ALL_LANGUAGES)),
        )
    }

    data object OnDownloadedFilterToggle : BibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BIBLE_VERSION_DOWNLOADED_FILTER_TOGGLED,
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
}

// Why: the language param's value when the filter goes back to every language.
private const val ALL_LANGUAGES = "all"
