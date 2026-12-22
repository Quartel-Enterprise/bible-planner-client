package com.quare.bibleplanner.feature.verse.addnote.presentation.model

import com.quare.bibleplanner.core.presentation.UiEvent
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing

sealed interface VerseNoteUiEvent : UiEvent {
    // Why: typing is not an action to attribute; only the explicit save is tracked.
    data class OnTextChange(
        val text: String,
    ) : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnInputModeClick(
        val inputMode: VerseNoteInputMode,
    ) : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.VERSE_NOTE_MODE_CHANGED,
            params = mapOf(AnalyticsParams.MODE to inputMode.name.lowercase()),
        )
    }

    // Why: sent on each stroke, undo and redo; like typing, only the explicit save is tracked.
    data class OnDrawingChange(
        val noteDrawing: NoteDrawing,
    ) : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    // Why: on an empty canvas there is nothing to clear, so the click neither asks nor counts.
    data object OnClearDrawingClick : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.VERSE_NOTE_CLEAR_OPENED,
        )
    }

    // Why: a second tap as the dialog leaves clears nothing, and must not count as another clear.
    data object OnClearDrawingConfirm : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.VERSE_NOTE_CLEAR_CONFIRMED,
        )
    }

    data object OnClearDrawingCancel : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.VERSE_NOTE_CLEAR_CANCELLED,
            params = emptyMap(),
        )
    }

    data object OnSaveClick : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.VERSE_NOTE_SAVED,
                AnalyticsEventNames.VERSE_NOTE_DRAWING_TOO_LARGE,
            ),
        )
    }

    data object OnDeleteClick : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.VERSE_NOTE_DELETE_OPENED,
            params = emptyMap(),
        )
    }

    data object OnDeleteConfirm : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.VERSE_NOTE_DELETED,
        )
    }

    data object OnDeleteCancel : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.VERSE_NOTE_DELETE_CANCELLED,
            params = emptyMap(),
        )
    }

    data object OnDismiss : VerseNoteUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.VERSE_NOTE_DISMISSED,
            params = emptyMap(),
        )
    }
}
