package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

sealed interface NoteMarginUiEvent : UiEvent {
    // Why: noteId is null on a verse that has no note yet. The drawing is all of the cell's strokes, none once erased.
    data class OnDrawingChange(
        val noteId: String?,
        val verseNumber: Int,
        val noteDrawing: NoteDrawing,
    ) : NoteMarginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.MARGIN_NOTE_SAVED,
                AnalyticsEventNames.VERSE_NOTE_DRAWING_TOO_LARGE,
                AnalyticsEventNames.VERSE_NOTES_LIMIT_REACHED,
            ),
        )
    }

    data class OnNoteClick(
        val noteId: String,
    ) : NoteMarginUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.MARGIN_NOTE_CLICKED,
            params = emptyMap(),
        )
    }
}
