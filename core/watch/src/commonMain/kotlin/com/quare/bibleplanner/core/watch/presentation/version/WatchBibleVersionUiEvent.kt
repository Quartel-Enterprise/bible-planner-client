package com.quare.bibleplanner.core.watch.presentation.version

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

internal const val VERSIONS_SOURCE = "watch_bible_version"

sealed interface WatchBibleVersionUiEvent {
    val analytics: EventAnalytics

    data class OnVersionClick(
        val versionId: String,
    ) : WatchBibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(AnalyticsEventNames.BIBLE_VERSION_SELECTED)
    }

    data class OnSyncToggle(
        val isNewValueOn: Boolean,
    ) : WatchBibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.SETTING_SYNC_TOGGLED,
            params = mapOf(
                AnalyticsParams.SETTING to "bible_version",
                AnalyticsParams.IS_ENABLED to isNewValueOn,
                AnalyticsParams.SOURCE to VERSIONS_SOURCE,
            ),
        )
    }

    data object OnRetryClick : WatchBibleVersionUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to VERSIONS_SOURCE),
        )
    }
}
