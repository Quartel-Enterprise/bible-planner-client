package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.navigation.StudyPaneSupport
import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.feature.read.domain.model.ReadNavigationSuggestionModel

private const val READ_SCREEN_SOURCE = "read_screen"

sealed interface ReadUiEvent : UiEvent {
    data object OnArrowBackClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READ_BACK_CLICKED,
            params = emptyMap(),
        )
    }

    data object OnRetryClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READ_RETRY_CLICKED,
            params = emptyMap(),
        )
    }

    /*
     * Why: carries the chapter because vertical reading keeps two chapters and two read pills
     * on the same screen.
     */
    data class ToggleReadStatus(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_READ_TOGGLED,
        )
    }

    data class OnListeningMarkReadClick(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.CHAPTER_READ_TOGGLED,
        )
    }

    data object OnDownloadSelectedVersionClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BIBLE_VERSION_DOWNLOAD_STARTED,
        )
    }

    // Why: the app tries again alone here, so it is no click.
    data object OnConnectionFixed : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnReadInDownloadedVersionClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.BIBLE_VERSION_SELECTED,
        )
    }

    data object ManageBibleVersions : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.BIBLE_VERSION_MANAGE_CLICKED,
            params = mapOf(AnalyticsParams.SOURCE to READ_SCREEN_SOURCE),
        )
    }

    data class OnNavigationSuggestionClick(
        val suggestion: ReadNavigationSuggestionModel,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.READING_SUGGESTION_CLICKED,
        )
    }

    data class OnVerseClick(
        val chapter: ChapterRef,
        val verseNumber: Int,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.VERSE_SELECTION_TOGGLED,
        )
    }

    // Why: a click that says what becomes of the verses already selected, which OnVerseClick, a tap, always adds to.
    data class OnVersePick(
        val chapter: ChapterRef,
        val verseNumber: Int,
        val pick: VersePick,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.VERSE_SELECTION_TOGGLED,
        )
    }

    data class OnNoteIconClick(
        val chapter: ChapterRef,
        val noteMark: VerseNoteMarkUiModel,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.VERSE_NOTE_ICON_CLICKED,
            params = mapOf(AnalyticsParams.VERSE_COUNT to noteMark.noteVerseNumbers.size),
        )
    }

    data class OnChapterStudyClick(
        val bookId: BookId,
        val chapterNumber: Int,
        val source: ChapterStudyEntrySource,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.CHAPTER_STUDY_ENTRY_CLICKED,
            params = mapOf(
                AnalyticsParams.BOOK_ID to bookId.name,
                AnalyticsParams.CHAPTER_NUMBER to chapterNumber,
                AnalyticsParams.SOURCE to source.key,
            ),
        )
    }

    data object OnAppearanceClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READER_APPEARANCE_OPENED,
            params = mapOf(AnalyticsParams.SOURCE to READ_SCREEN_SOURCE),
        )
    }

    data object OnReachedEnd : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnReachedStart : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnRulerDismissClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.READER_FOCUS_AID_CHANGED,
        )
    }

    /*
     * Why: the floating ruler bar of a wide reader steps the band's height without opening the appearance sheet. A
     * step (-1 or +1) rather than the new height, so two taps close together each count from the saved one.
     */
    data class OnRulerLinesStep(
        val delta: Int,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.READER_RULER_HEIGHT_CHANGED,
        )
    }

    // Why: NotTracked because the banner tracks its own dismissal.
    data object OnDayCompletionBannerDismissed : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnVerseFocusShown : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnStudyPaneSupportChanged(
        val support: StudyPaneSupport,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: sent by each platform when a screen covers the reader and when it is back; a sheet over it doesn't cover it.
    data class OnShownChange(
        val isShown: Boolean,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: carries what the button asked for, so a second tap before the choice is saved doesn't undo the first.
    data class OnStudyPaneToggleClick(
        val isOpen: Boolean,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READER_STUDY_PANE_TOGGLED,
            params = mapOf(AnalyticsParams.IS_OPEN to isOpen),
        )
    }

    data class OnVisibleChapterChanged(
        val bookId: BookId,
        val chapterNumber: Int,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnMoreOptionsClick : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.READER_MORE_OPTIONS_OPENED,
            params = emptyMap(),
        )
    }

    data class OnMoreOptionSelect(
        val option: ReaderMoreOption,
    ) : ReadUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.READER_MORE_OPTION_SELECTED,
                AnalyticsEventNames.READER_APPEARANCE_OPENED,
                AnalyticsEventNames.BIBLE_VERSION_MANAGE_CLICKED,
                AnalyticsEventNames.READER_VERTICAL_READING_TOGGLED,
                AnalyticsEventNames.READER_FOCUS_AID_CHANGED,
            ),
        )
    }
}
