package com.quare.bibleplanner.feature.read.presentation.model

import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.EventAnalytics
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition

/*
 * Why: the native reader only says where in the text something happened, with the offset its text layout gives for the
 * point; finding the word, and what the gesture does with it, happens here.
 */
sealed interface ReadPhraseUiEvent : ReadUiEvent {
    /*
     * Why: every tap on the words of a verse, a stylus one included. It extends an open phrase, selects a highlighted
     * phrase again, or selects the verse. A tap with no word under it (the number, the heading) is OnVerseClick.
     */
    data class OnVerseTextClick(
        val chapter: ChapterRef,
        val position: VersePosition,
    ) : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.VERSE_SELECTION_TOGGLED,
                AnalyticsEventNames.PHRASE_SELECTED,
                AnalyticsEventNames.PHRASE_EXTENDED,
            ),
        )
    }

    /*
     * Why: OnVerseTextClick for a click that says what becomes of the selection (see OnVersePick). It leaves an open
     * phrase for the verse, unless it asks for a range: then it takes the phrase up to the word.
     */
    data class OnVerseTextPick(
        val chapter: ChapterRef,
        val position: VersePosition,
        val pick: VersePick,
    ) : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            setOf(
                AnalyticsEventNames.VERSE_SELECTION_TOGGLED,
                AnalyticsEventNames.PHRASE_SELECTED,
                AnalyticsEventNames.PHRASE_EXTENDED,
            ),
        )
    }

    // Why: a tap around the verses (the chapter's header, a heading, the margins), which only ends an open phrase.
    data object OnOutsideTextClick : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.VERSE_SELECTION_CLEARED,
        )
    }

    data class OnVerseTextHold(
        val chapter: ChapterRef,
        val position: VersePosition,
    ) : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PHRASE_SELECTED,
        )
    }

    /*
     * Why: a drag over the text with a mouse, or with the finger that held a word. It may be sent as the pointer moves,
     * and counts once: when it opens the phrase. The start stays where the pointer went down, even in a drag backwards,
     * since another start is another drag.
     */
    data class OnPhraseDrag(
        val chapter: ChapterRef,
        val start: VersePosition,
        val end: VersePosition,
    ) : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PHRASE_SELECTED,
        )
    }

    // Why: sent as the handle moves, so it is not a click; what the user does with the phrase is what gets counted.
    data class OnPhraseHandleMove(
        val chapter: ChapterRef,
        val handle: PhraseHandle,
        val position: VersePosition,
    ) : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data class OnStylusStroke(
        val chapter: ChapterRef,
        val start: VersePosition,
        val end: VersePosition,
    ) : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PHRASE_HIGHLIGHT_APPLIED,
        )
    }

    data object OnPhraseHighlightUndoClick : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Manual(
            AnalyticsEventNames.PHRASE_HIGHLIGHT_UNDONE,
        )
    }

    data object OnPhraseHighlightNoticeDismiss : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.NotTracked
    }

    data object OnPhraseHintDismissClick : ReadPhraseUiEvent {
        override val analytics: EventAnalytics = EventAnalytics.Track.Automatic(
            name = AnalyticsEventNames.PHRASE_HINT_DISMISSED,
            params = emptyMap(),
        )
    }
}
