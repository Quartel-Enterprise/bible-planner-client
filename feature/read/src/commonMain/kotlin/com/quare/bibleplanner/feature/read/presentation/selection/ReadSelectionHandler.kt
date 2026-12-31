package com.quare.bibleplanner.feature.read.presentation.selection

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.read.domain.repository.PhraseHintRepository
import com.quare.bibleplanner.feature.read.domain.usecase.ReadSelectionUseCases
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHandle
import com.quare.bibleplanner.feature.read.presentation.model.PhrasePromptsUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import com.quare.bibleplanner.feature.read.presentation.model.VersePick
import com.quare.bibleplanner.feature.read.presentation.model.VerseUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Why: what a gesture over the text selects, whole verses or a phrase; the panel then acts on the selection.
internal class ReadSelectionHandler(
    private val selectionUseCases: ReadSelectionUseCases,
    private val phraseHintRepository: PhraseHintRepository,
    private val navigator: Navigator,
    private val trackEvent: TrackEvent,
    private val phraseHighlighter: ReadPhraseHighlighter,
    private val scope: CoroutineScope,
) {
    private var isHintSetAsSeen = false

    private var dragStart: VersePosition? = null

    // Why: a range starts at the last verse clicked alone, as in the lists of Windows, so another one can shrink it.
    private var rangeStart: Int? = null

    val selection: StateFlow<VerseSelection?> = selectionUseCases.observeVerseSelection()

    // Why: the selection changes at every word a drag crosses, which leaves the prompts as they were.
    val prompts: Flow<PhrasePromptsUiModel> = combine(
        phraseHighlighter.notice,
        phraseHintRepository.observeIsPending(),
        selection,
    ) { notice, isHintPending, selection ->
        PhrasePromptsUiModel(
            highlightNotice = notice,
            // Why: the panel of a selection and the message of a stylus stroke take the place the hint would.
            isHintShowable = isHintPending && selection == null && notice == null,
        )
    }.distinctUntilChanged()

    fun clear() {
        selectionUseCases.clearVerseSelection()
    }

    fun toggleVerse(
        chapter: ChapterRef,
        verseNumber: Int,
    ) {
        val selection = selectionUseCases.toggleVerseSelection(
            chapter = chapter,
            verseNumber = verseNumber,
        )
        rangeStart = verseNumber
        phraseHighlighter.onSelectionOpened()
        if (selection == null) {
            navigator.navigateBack()
        }
        trackVerses(
            verseNumber = verseNumber,
            verseNumbers = selection?.verseNumbers.orEmpty(),
        )
    }

    fun pickVerse(
        chapter: ChapterRef,
        verseNumber: Int,
        pick: VersePick,
        chapters: List<ReadChapterUiModel>,
    ) {
        val current = selection.value?.takeIf { it.chapter == chapter }
        // Why: a click on the only verse selected takes it out, which is how the mouse alone ends a selection.
        val isOnlySelected = current?.isPhrase == false && current.verseNumbers == listOf(verseNumber)
        if (pick == VersePick.TOGGLE || (pick == VersePick.ONLY && isOnlySelected)) {
            toggleVerse(
                chapter = chapter,
                verseNumber = verseNumber,
            )
            return
        }
        val verseNumbers = if (pick == VersePick.RANGE) {
            chapters.getRangeTo(
                chapter = chapter,
                verseNumber = verseNumber,
                selectedNumbers = current?.verseNumbers.orEmpty(),
            )
        } else {
            rangeStart = verseNumber
            listOf(verseNumber)
        }
        phraseHighlighter.onSelectionOpened()
        selectionUseCases.selectVerses(
            chapter = chapter,
            verseNumbers = verseNumbers,
        )
        trackVerses(
            verseNumber = verseNumber,
            verseNumbers = verseNumbers,
        )
    }

    // Why: a verse taken out, or a phrase, leaves no start: the range is then from the farthest end of the selection.
    private fun List<ReadChapterUiModel>.getRangeTo(
        chapter: ChapterRef,
        verseNumber: Int,
        selectedNumbers: List<Int>,
    ): List<Int> {
        val farthest = selectedNumbers.firstOrNull()?.takeIf { first -> first <= verseNumber }
            ?: selectedNumbers.lastOrNull()
            ?: verseNumber
        val start = rangeStart?.takeIf { it in selectedNumbers } ?: farthest
        rangeStart = start
        val range = minOf(start, verseNumber)..maxOf(start, verseNumber)
        return getVerses(chapter)
            .map(VerseUiModel::number)
            .filter { number -> number in range }
            .ifEmpty { listOf(verseNumber) }
    }

    private fun trackVerses(
        verseNumber: Int,
        verseNumbers: List<Int>,
    ) {
        trackEvent(
            name = AnalyticsEventNames.VERSE_SELECTION_TOGGLED,
            params = mapOf(
                AnalyticsParams.IS_SELECTED to (verseNumber in verseNumbers),
                AnalyticsParams.VERSE_COUNT to verseNumbers.size,
            ),
        )
    }

    fun onEvent(
        event: ReadPhraseUiEvent,
        chapters: List<ReadChapterUiModel>,
    ) {
        when (event) {
            is ReadPhraseUiEvent.OnVerseTextClick -> onTextClick(
                event = event,
                chapters = chapters,
            )

            is ReadPhraseUiEvent.OnVerseTextPick -> onTextPick(
                event = event,
                chapters = chapters,
            )

            ReadPhraseUiEvent.OnOutsideTextClick -> clearPhrase(chapters)

            is ReadPhraseUiEvent.OnVerseTextHold -> {
                // Why: the finger may drag on from the word it held, which is still the same phrase.
                dragStart = event.position
                startPhrase(
                    phrase = chapters.getPhrase(
                        chapter = event.chapter,
                        start = event.position,
                        end = event.position,
                    ),
                    method = METHOD_HOLD,
                )
            }

            is ReadPhraseUiEvent.OnPhraseDrag -> dragPhrase(
                event = event,
                chapters = chapters,
            )

            is ReadPhraseUiEvent.OnPhraseHandleMove -> moveHandle(
                event = event,
                chapters = chapters,
            )

            is ReadPhraseUiEvent.OnStylusStroke -> phraseHighlighter.highlight(
                chapters.getPhrase(
                    chapter = event.chapter,
                    start = event.start,
                    end = event.end,
                ),
            )

            ReadPhraseUiEvent.OnPhraseHighlightUndoClick -> phraseHighlighter.undo()

            ReadPhraseUiEvent.OnPhraseHighlightNoticeDismiss -> phraseHighlighter.dismissNotice()

            ReadPhraseUiEvent.OnPhraseHintDismissClick -> setHintAsSeen()
        }
    }

    private fun onTextClick(
        event: ReadPhraseUiEvent.OnVerseTextClick,
        chapters: List<ReadChapterUiModel>,
    ) {
        val word = chapters.getPhrase(
            chapter = event.chapter,
            start = event.position,
            end = event.position,
        )
        val current = selection.value?.takeIf { it.chapter == event.chapter }
        if (current?.isPhrase == true) {
            extendPhrase(
                current = current,
                word = word,
                chapters = chapters,
            )
            return
        }
        // Why: while whole verses are being picked a tap keeps picking verses, highlighted words or not.
        val isHighlightSelected = current == null && selectHighlight(
            chapter = event.chapter,
            position = event.position,
            word = word,
            chapters = chapters,
        )
        if (isHighlightSelected) return
        toggleVerse(
            chapter = event.chapter,
            verseNumber = event.position.verseNumber,
        )
    }

    private fun onTextPick(
        event: ReadPhraseUiEvent.OnVerseTextPick,
        chapters: List<ReadChapterUiModel>,
    ) {
        val current = selection.value?.takeIf { it.chapter == event.chapter }
        val word = chapters.getPhrase(
            chapter = event.chapter,
            start = event.position,
            end = event.position,
        )
        if (event.pick == VersePick.RANGE && current?.isPhrase == true) {
            extendPhrase(
                current = current,
                word = word,
                chapters = chapters,
            )
            return
        }
        val isHighlightSelected = event.pick == VersePick.ONLY && current == null && selectHighlight(
            chapter = event.chapter,
            position = event.position,
            word = word,
            chapters = chapters,
        )
        if (isHighlightSelected) return
        pickVerse(
            chapter = event.chapter,
            verseNumber = event.position.verseNumber,
            pick = event.pick,
            chapters = chapters,
        )
    }

    // Why: false when no highlight is on the word, and the click is then for its verse.
    private fun selectHighlight(
        chapter: ChapterRef,
        position: VersePosition,
        word: List<PhraseFragment>,
        chapters: List<ReadChapterUiModel>,
    ): Boolean {
        val highlighted = chapters.getHighlightedPhrase(
            chapter = chapter,
            position = position,
            word = word,
        )
        startPhrase(
            phrase = highlighted,
            method = METHOD_HIGHLIGHT,
        )
        return highlighted.isNotEmpty()
    }

    // Why: whole verses stay, since they are picked one by one and a tap that misses the next would lose them all.
    private fun clearPhrase(chapters: List<ReadChapterUiModel>) {
        val current = selection.value?.takeIf(VerseSelection::isPhrase) ?: return
        // Why: the selection is shared, and a reader opened over another one's panel shows none of its phrase.
        if (chapters.none { shown -> shown.chapter == current.chapter }) return
        clear()
        // Why: that reader may still show the same chapter, and it must not be popped in the panel's place.
        navigator.close(VerseSelectionNavRoute)
        trackEvent(
            name = AnalyticsEventNames.VERSE_SELECTION_CLEARED,
            params = emptyMap(),
        )
    }

    private fun startPhrase(
        phrase: List<PhraseFragment>,
        method: String,
    ) {
        if (phrase.isEmpty()) return
        phraseHighlighter.onSelectionOpened()
        selectionUseCases.selectPhrase(phrase)
        trackEvent(
            name = AnalyticsEventNames.PHRASE_SELECTED,
            params = mapOf(
                AnalyticsParams.METHOD to method,
                AnalyticsParams.VERSE_COUNT to phrase.size,
            ),
        )
        // Why: whoever selected a phrase by its words already knows the gesture the hint teaches.
        if (method != METHOD_HIGHLIGHT) setHintAsSeen()
    }

    // Why: the start of a drag stays where the pointer went down, so another start is another drag.
    private fun dragPhrase(
        event: ReadPhraseUiEvent.OnPhraseDrag,
        chapters: List<ReadChapterUiModel>,
    ) {
        val phrase = chapters.getPhrase(
            chapter = event.chapter,
            start = event.start,
            end = event.end,
        )
        if (phrase.isEmpty()) return
        val isSameDrag = dragStart == event.start && selection.value?.takeIf { it.isPhrase }?.chapter == event.chapter
        dragStart = event.start
        if (isSameDrag) {
            selectionUseCases.selectPhrase(phrase)
        } else {
            startPhrase(
                phrase = phrase,
                method = METHOD_DRAG,
            )
        }
    }

    // Why: a word before the phrase becomes its new start; any other becomes its last word, also to make it shorter.
    private fun extendPhrase(
        current: VerseSelection,
        word: List<PhraseFragment>,
        chapters: List<ReadChapterUiModel>,
    ) {
        val target = word.firstOrNull() ?: return
        val isBeforePhrase = target.getStart() < current.getPhraseStart()
        val phrase = chapters.getPhrase(
            chapter = current.chapter,
            start = if (isBeforePhrase) target.getStart() else current.getPhraseStart(),
            end = if (isBeforePhrase) current.getPhraseEnd() else target.getEnd(),
        )
        selectionUseCases.selectPhrase(phrase)
        trackEvent(
            name = AnalyticsEventNames.PHRASE_EXTENDED,
            params = mapOf(AnalyticsParams.VERSE_COUNT to phrase.size),
        )
    }

    /*
     * Why: a handle stops at the last word before the other one instead of passing it: the phrase never empties under
     * the finger, and the handle being dragged stays the one the reader is told about.
     */
    private fun moveHandle(
        event: ReadPhraseUiEvent.OnPhraseHandleMove,
        chapters: List<ReadChapterUiModel>,
    ) {
        // Why: in vertical reading a handle dragged into the next chapter reports that chapter's verse numbers.
        val current = selection.value?.takeIf { it.isPhrase && it.chapter == event.chapter } ?: return
        val start = current.getPhraseStart()
        val end = current.getPhraseEnd()
        selectionUseCases.selectPhrase(
            when (event.handle) {
                // Why: a selection keeps the word its start is on, so the start has to be the handle that stays.
                PhraseHandle.START -> chapters.getPhrase(
                    chapter = current.chapter,
                    start = end,
                    end = if (event.position < end) {
                        event.position
                    } else {
                        end.copy(offset = end.offset - 1)
                    },
                )

                PhraseHandle.END -> chapters.getPhrase(
                    chapter = current.chapter,
                    start = start,
                    end = if (start < event.position) {
                        event.position
                    } else {
                        start.copy(offset = start.offset + 1)
                    },
                )
            },
        )
    }

    // Why: a drag asks at every word it crosses, and only the first one has something to write.
    private fun setHintAsSeen() {
        if (isHintSetAsSeen) return
        isHintSetAsSeen = true
        scope.launch {
            if (phraseHintRepository.observeIsPending().first()) phraseHintRepository.setAsSeen()
        }
    }

    private fun List<ReadChapterUiModel>.getPhrase(
        chapter: ChapterRef,
        start: VersePosition,
        end: VersePosition,
    ): List<PhraseFragment> = selectionUseCases.getPhraseFragments(
        selection = PhraseSelection(
            chapter = chapter,
            start = start,
            end = end,
        ),
        // Why: a gesture asks at pointer rate, and only the verses it runs through are read.
        textByVerse = getVerses(chapter)
            .filter { verse -> verse.number in minOf(start, end).verseNumber..maxOf(start, end).verseNumber }
            .associate { verse -> verse.number to verse.text },
    )

    private fun List<ReadChapterUiModel>.getHighlightedPhrase(
        chapter: ChapterRef,
        position: VersePosition,
        word: List<PhraseFragment>,
    ): List<PhraseFragment> {
        val (verseNumber, offset) = position
        val wordStart = word.firstOrNull()?.startOffset ?: offset
        val range = getVerses(chapter)
            .find { verse -> verse.number == verseNumber }
            ?.highlightRanges
            ?.find { range -> wordStart in range.start until range.endExclusive }
            ?: return emptyList()
        return getPhrase(
            chapter = chapter,
            start = VersePosition(
                verseNumber = verseNumber,
                offset = range.start,
            ),
            end = VersePosition(
                verseNumber = verseNumber,
                offset = range.endExclusive,
            ),
        )
    }

    private fun List<ReadChapterUiModel>.getVerses(chapter: ChapterRef): List<VerseUiModel> =
        find { shown -> shown.chapter == chapter }?.verses.orEmpty()

    private companion object {
        const val METHOD_HOLD = "hold"
        const val METHOD_DRAG = "drag"
        const val METHOD_HIGHLIGHT = "highlight"
    }
}
