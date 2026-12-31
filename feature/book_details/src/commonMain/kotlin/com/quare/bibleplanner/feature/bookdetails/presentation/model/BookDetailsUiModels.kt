package com.quare.bibleplanner.feature.bookdetails.presentation.model

import com.quare.bibleplanner.core.books.presentation.model.BookGroup
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.core.model.book.BookChapterModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics

sealed interface BookDetailsUiState {
    data object Loading : BookDetailsUiState

    data class Success(
        val id: BookId,
        val chapters: List<BookChapterModel>,
        val progress: Float,
        val readChaptersCount: Int,
        val totalChaptersCount: Int,
        // Why: every UI shows the same whole percentage, rounded down, so it is computed once here.
        val readPercentage: Int,
        val areAllChaptersRead: Boolean,
        val isFavorite: Boolean,
        val bookGroup: BookGroup,
        val isSynopsisExpanded: Boolean,
        /*
         * Why: unmarking a finished book throws its whole progress away, so the question to ask first is shared.
         * Android, the web, iOS and macOS draw it from here; desktop does not ask.
         */
        val isConfirmingUnmarkAll: Boolean,
        // Why: null until the cover's sources are read, and meanwhile the page keeps its icon.
        val cover: BookCoverPresentationModel?,
        // Why: the person's switch alone; each UI adds the system's own request for less motion.
        val areCoverAnimationsEnabled: Boolean,
        /*
         * Why: the line "Inspired by Ruth 3:15–17 and 4:17–22", each reference a link of its own. The finale's passages
         * would give it away, so they are only here once it was seen. Empty hides the line.
         */
        val coverPassages: List<CoverPassageModel>,
        /*
         * Why: the page goes back to its top and plays the finale in its cover, until it tells OnFinaleEnd. True only
         * with the cover downloaded and the page on top. It comes before cover.isFinaleVisible, which waits for the end.
         */
        val isFinalePlaying: Boolean,
    ) : BookDetailsUiState
}

sealed interface BookDetailsUiEvent : UiEvent {
    data object OnBackClick : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BOOK_DETAILS_BACK_CLICKED,
            params = emptyMap(),
        )
    }

    data object OnToggleFavorite : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FAVORITE_TOGGLED,
        )
    }

    data object OnToggleSynopsisExpanded : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.SYNOPSIS_TOGGLED,
        )
    }

    data object OnToggleAllChapters : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.BOOK_READ_TOGGLED,
                AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_SHOWN,
            ),
        )
    }

    data object OnMarkAllReadClick : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_READ_TOGGLED,
        )
    }

    data object OnUnmarkAllConfirm : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_READ_TOGGLED,
        )
    }

    data object OnUnmarkAllDismiss : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_UNMARK_ALL_CONFIRMATION_DISMISSED,
        )
    }

    // Why: named by its CoverPassageModel.reference, which every UI has at hand in the link it drew.
    data class OnCoverPassageClick(
        val reference: String,
    ) : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.COVER_PASSAGE_OPENED,
        )
    }

    // Why: the drawing ended, or had nothing to move, and then the finale counts as seen.
    data object OnFinaleEnd : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: the cover couldn't be drawn, so leaving the page must not count the finale as seen.
    data object OnCoverFail : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: plays the finale again, and does nothing before it was seen.
    data object OnCoverClick : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BOOK_FINALE_REPLAYED,
        )
    }

    data class OnChapterClick(
        val chapterNumber: Int,
    ) : BookDetailsUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_CLICKED,
            params = mapOf(
                AnalyticsParams.CHAPTER_NUMBER to chapterNumber,
                AnalyticsParams.SOURCE to "book_details",
            ),
        )
    }
}
