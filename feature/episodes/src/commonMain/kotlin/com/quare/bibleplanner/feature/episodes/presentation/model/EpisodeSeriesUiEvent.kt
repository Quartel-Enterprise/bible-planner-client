package com.quare.bibleplanner.feature.episodes.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.utils.locale.Language
import com.quare.bibleplanner.core.utils.locale.toLocaleTag

sealed interface EpisodeSeriesUiEvent : UiEvent {
    // Why: whether the episode is locked, and whether it starts or toggles, is only known to the ViewModel.
    data class OnEpisodeClick(
        val episodeNumber: Int,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    data object OnContinueClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_SERIES_CONTINUE_CLICKED,
                AnalyticsEventNames.EPISODE_LOCKED,
                AnalyticsEventNames.EPISODE_PLAYBACK_TOGGLED,
            ),
        )
    }

    // Why: the book comes from the route, which only the ViewModel holds.
    data object OnBackClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_BACK_CLICKED,
        )
    }

    // Why: the close button of the series open in the panel beside the Episodes tab.
    data object OnCloseClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_BACK_CLICKED,
        )
    }

    // Why: whether it downloads or opens the paywall, and in which language, is only known to the ViewModel.
    data class OnDownloadClick(
        val episodeNumber: Int,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_DOWNLOAD_STARTED,
                AnalyticsEventNames.EPISODE_LOCKED,
            ),
        )
    }

    data class OnCancelDownloadClick(
        val episodeNumber: Int,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_DOWNLOAD_CANCELLED,
        )
    }

    // Why: sent once the person confirms; the download's language is only known to the ViewModel.
    data class OnDeleteDownloadClick(
        val episodeNumber: Int,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_DOWNLOAD_DELETED,
        )
    }

    data object OnManageDownloadsClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_DOWNLOADS_OPENED,
            params = mapOf(AnalyticsParams.SOURCE to EpisodeAnalyticsSources.EPISODE_SERIES),
        )
    }

    data class OnDeleteListedDownloadClick(
        val bookId: BookId,
        val episodeNumber: Int,
        val language: Language,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODE_DOWNLOAD_DELETED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name.lowercase(),
                AnalyticsParams.EPISODE_NUMBER to episodeNumber,
                AnalyticsParams.LANGUAGE to language.toLocaleTag(),
                AnalyticsParams.SOURCE to EpisodeAnalyticsSources.DOWNLOADS,
            ),
        )
    }

    // Why: sent once the person confirms; how many downloads it removes is only known to the ViewModel.
    data object OnDeleteAllDownloadsClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.EPISODE_DOWNLOADS_DELETED_ALL,
                AnalyticsEventNames.EPISODE_DOWNLOAD_CANCELLED,
            ),
        )
    }

    // Why: the screen reports it drew the celebration, which is only then saved and counted as unlocked.
    data class OnSeriesCompletedShown(
        val episodeCount: Int,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_SERIES_COMPLETED,
        )
    }

    // Why: isListened is what the row is marked as; the book comes from the route, which only the ViewModel holds.
    data class OnListenedToggle(
        val episodeNumber: Int,
        val isListened: Boolean,
    ) : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.EPISODE_LISTENED_TOGGLED,
        )
    }

    data object OnRetryClick : EpisodeSeriesUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.EPISODES_RETRY_CLICKED,
            params = mapOf(AnalyticsParams.SCREEN to EpisodeAnalyticsSources.EPISODE_SERIES),
        )
    }
}
