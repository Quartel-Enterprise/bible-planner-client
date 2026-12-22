package com.quare.bibleplanner.feature.verse.selectionmenu.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesShareContent
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.provider.billing.domain.usecase.ObserveIsProUser
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.verseannotations.domain.model.ChapterAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.AddCustomHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ClearVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetMaxFreeVerseNotesAmount
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveHighlightPalette
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveVerseSelection
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveLastHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SelectWholeVerses
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ShouldBlockAddVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.TogglePhraseHighlight
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ToggleSavedVerses
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorUiModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.SelectionNoteUiModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiAction
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiState
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.utils.CustomColorCodeEditor
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VerseSelectionViewModel internal constructor(
    private val observeVerseSelection: ObserveVerseSelection,
    private val clearVerseSelection: ClearVerseSelection,
    private val selectWholeVerses: SelectWholeVerses,
    private val applyHighlightColor: ApplyHighlightColor,
    private val togglePhraseHighlight: TogglePhraseHighlight,
    private val saveLastHighlightColor: SaveLastHighlightColor,
    private val addCustomHighlightColor: AddCustomHighlightColor,
    private val toggleSavedVerses: ToggleSavedVerses,
    private val getVersesShareContent: GetVersesShareContent,
    private val shouldBlockAddVerseNote: ShouldBlockAddVerseNote,
    private val getMaxFreeVerseNotesAmount: GetMaxFreeVerseNotesAmount,
    val platform: Platform,
    private val navigator: Navigator,
    private val customColorCodeEditor: CustomColorCodeEditor,
    observeChapterAnnotations: ObserveChapterAnnotations,
    observeHighlightPalette: ObserveHighlightPalette,
    observeIsProUser: ObserveIsProUser,
    trackEvent: TrackEvent,
) : TrackedViewModel<VerseSelectionUiEvent>(trackEvent) {
    private val defaultCustomColor = customColorCodeEditor.fromSliders(
        hue = 265,
        saturation = HighlightColor.Custom.DEFAULT_SATURATION,
        lightness = 62,
    )
    private val customColorPicker = MutableStateFlow<CustomColorUiModel?>(null)

    /*
     * Why: the panel opens on the selection alone instead of waiting for Room, which
     * delayed the sheet noticeably; annotations fill in when they land.
     */
    private val emptyAnnotations = ChapterAnnotations(
        highlightColorByVerse = emptyMap(),
        highlightRangesByVerse = emptyMap(),
        savedVerseNumbers = emptySet(),
        noteIdByVerse = emptyMap(),
        noteVerseNumbersById = emptyMap(),
        handwrittenNoteIds = emptySet(),
    )

    val uiAction: SharedFlow<VerseSelectionUiAction>
        field = MutableSharedFlow<VerseSelectionUiAction>()

    val uiState: StateFlow<VerseSelectionUiState?> = combine(
        observeVerseSelection()
            .map { selection -> selection?.chapter }
            // Why: a phrase changes at every word a drag crosses, and its chapter's annotations stay the same.
            .distinctUntilChanged()
            .flatMapLatest { chapter ->
                chapter?.let { safeChapter -> observeChapterAnnotations(safeChapter) } ?: flowOf(emptyAnnotations)
            }.onStart { emit(emptyAnnotations) },
        observeVerseSelection(),
        observeHighlightPalette().onStart { emit(emptyList()) },
        customColorPicker,
        observeIsProUser().onStart { emit(false) },
    ) { annotations, selection, customColors, picker, isPro ->
        if (selection == null) {
            null
        } else {
            VerseSelectionUiState(
                chapter = selection.chapter,
                verseNumbers = selection.verseNumbers,
                phraseQuote = selection.phraseQuote,
                customColors = customColors,
                activeColor = annotations.getActiveColorOrNull(selection),
                isSelectionSaved = selection.verseNumbers.all { it in annotations.savedVerseNumbers },
                note = selection.verseNumbers
                    .firstNotNullOfOrNull { annotations.noteIdByVerse[it] }
                    ?.let { noteId -> annotations.toSelectionNote(noteId) },
                customColorPicker = picker,
                isProUser = isPro,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    /*
     * Why: SwiftUI can't collect a Flow; it observes the panel through these, built only when it asks for them. An
     * emptied selection pops the panel's route, so the SwiftUI panel never needs the null state.
     */
    val stateWatcher: FlowWatcher<VerseSelectionUiState> by lazy {
        FlowWatcher(uiState.filterNotNull(), viewModelScope)
    }

    val actionWatcher: FlowWatcher<VerseSelectionUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    /*
     * Why: system back drops this entry without the close button, so the selection is
     * cleared here. Never close by watching the selection empty: that back would also
     * pop the reader.
     */
    override fun onCleared() {
        clearVerseSelection()
        super.onCleared()
    }

    override fun handleEvent(event: VerseSelectionUiEvent) {
        when (event) {
            VerseSelectionUiEvent.OnClearSelectionClick -> close()

            VerseSelectionUiEvent.OnWholeVersesClick -> expandToWholeVerses()

            is VerseSelectionUiEvent.OnHighlightColorClick -> applyColor(event.color)

            VerseSelectionUiEvent.OnCustomColorPickerOpen -> openCustomColorPicker()

            VerseSelectionUiEvent.OnLockedColorClick -> openColorPaywall()

            is VerseSelectionUiEvent.OnCustomColorChange -> {
                // Why: a slider event that lands after Cancel or Apply must not bring the picker back.
                customColorPicker.update { picker ->
                    picker?.let {
                        customColorCodeEditor.fromSliders(
                            hue = event.hue,
                            saturation = event.saturation,
                            lightness = event.lightness,
                        )
                    }
                }
            }

            is VerseSelectionUiEvent.OnCustomColorCodeChange -> customColorPicker.update { picker ->
                picker?.let {
                    customColorCodeEditor.fromCode(
                        code = event.code,
                        current = it,
                    )
                }
            }

            VerseSelectionUiEvent.OnCustomColorApplyClick -> applyCustomColor()

            VerseSelectionUiEvent.OnCustomColorCancelClick -> customColorPicker.update { null }

            is VerseSelectionUiEvent.OnCustomColorLongClick -> navigator.navigate(
                DeleteHighlightColorNavRoute(colorKey = event.color.key),
            )

            VerseSelectionUiEvent.OnToggleSavedClick -> toggleSaved()

            VerseSelectionUiEvent.OnNoteClick -> openNote()

            VerseSelectionUiEvent.OnCopyClick -> copySelection()

            VerseSelectionUiEvent.OnShareClick -> shareSelection()
        }
    }

    private fun close() {
        clearVerseSelection()
        navigator.navigateBack()
    }

    private fun expandToWholeVerses() {
        val selection = getCurrentSelection()?.takeIf(VerseSelection::isPhrase) ?: return
        selectWholeVerses()
        trackEvent(
            name = AnalyticsEventNames.PHRASE_EXPANDED_TO_VERSES,
            params = mapOf(AnalyticsParams.VERSE_COUNT to selection.verseNumbers.size),
        )
    }

    private fun openCustomColorPicker() {
        if (uiState.value?.isProUser == false) {
            openColorPaywall()
            return
        }
        trackEvent(
            name = AnalyticsEventNames.HIGHLIGHT_COLOR_PICKER_OPENED,
            params = emptyMap(),
        )
        customColorPicker.update { defaultCustomColor }
    }

    private fun openColorPaywall() {
        trackEvent(
            name = AnalyticsEventNames.HIGHLIGHT_CUSTOM_COLOR_LOCKED_CLICKED,
            params = emptyMap(),
        )
        navigator.navigate(PaywallTeaserNavRoute(PaywallTeaserReason.HIGHLIGHT_CUSTOM_COLOR))
    }

    private fun applyColor(color: HighlightColor) {
        val selection = getCurrentSelection() ?: return
        viewModelScope.launch {
            val isApplied = if (selection.isPhrase) {
                togglePhraseHighlight(
                    fragments = selection.phrase,
                    color = color,
                ).isApplied
            } else {
                applyHighlightColor(
                    refs = selection.refs,
                    color = color,
                )
            }
            trackEvent(
                name = getHighlightEventName(
                    isApplied = isApplied,
                    isPhrase = selection.isPhrase,
                ),
                params = buildMap {
                    put(AnalyticsParams.COLOR, color.key)
                    put(AnalyticsParams.IS_CUSTOM, color is HighlightColor.Custom)
                    put(AnalyticsParams.VERSE_COUNT, selection.verseNumbers.size)
                    if (selection.isPhrase && isApplied) put(AnalyticsParams.SOURCE, PHRASE_HIGHLIGHT_SOURCE)
                },
            )
            if (isApplied) saveLastHighlightColor(color)
        }
    }

    private fun getHighlightEventName(
        isApplied: Boolean,
        isPhrase: Boolean,
    ): String = when {
        isPhrase && isApplied -> AnalyticsEventNames.PHRASE_HIGHLIGHT_APPLIED
        isPhrase -> AnalyticsEventNames.PHRASE_HIGHLIGHT_REMOVED
        isApplied -> AnalyticsEventNames.VERSE_HIGHLIGHT_APPLIED
        else -> AnalyticsEventNames.VERSE_HIGHLIGHT_REMOVED
    }

    private fun applyCustomColor() {
        val picker = customColorPicker.value?.takeIf(CustomColorUiModel::isApplyEnabled) ?: return
        val color = HighlightColor.Custom(
            hue = picker.hue,
            saturation = picker.saturation,
            lightness = picker.lightness,
        )
        customColorPicker.update { null }
        viewModelScope.launch {
            addCustomHighlightColor(color)
            trackEvent(
                name = AnalyticsEventNames.HIGHLIGHT_CUSTOM_COLOR_CREATED,
                params = mapOf(
                    AnalyticsParams.COLOR to color.key,
                    AnalyticsParams.SATURATION to color.saturation,
                    AnalyticsParams.INPUT to picker.input.key,
                ),
            )
        }
        applyColor(color)
    }

    private fun toggleSaved() {
        val selection = getCurrentSelection() ?: return
        viewModelScope.launch {
            val isSaved = toggleSavedVerses(selection.refs)
            trackEvent(
                name = AnalyticsEventNames.VERSE_SAVED_TOGGLED,
                params = mapOf(
                    AnalyticsParams.IS_SAVED to isSaved,
                    AnalyticsParams.VERSE_COUNT to selection.verseNumbers.size,
                    AnalyticsParams.IS_PHRASE to selection.isPhrase,
                ),
            )
        }
    }

    /*
     * Why: a selection that touches a note opens that note over its own verses, so viewing it
     * never rewrites the passage it was written for.
     */
    private fun openNote() {
        val selection = getCurrentSelection() ?: return
        val note = uiState.value?.note
        val verseNumbers = note?.verseNumbers ?: selection.verseNumbers
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_OPENED,
            params = mapOf(
                AnalyticsParams.IS_EXISTING to (note != null),
                AnalyticsParams.VERSE_COUNT to verseNumbers.size,
                AnalyticsParams.IS_PHRASE to selection.isPhrase,
            ),
        )
        viewModelScope.launch {
            if (note == null && shouldBlockAddVerseNote()) {
                blockAddVerseNote()
            } else {
                navigator.navigate(
                    VerseNoteNavRoute(
                        bibleVersionId = selection.chapter.bibleVersionId,
                        bookId = selection.chapter.bookId.name,
                        chapterNumber = selection.chapter.chapterNumber,
                        verseNumbers = verseNumbers,
                        noteId = note?.noteId,
                        phraseQuote = selection.phraseQuote.takeIf { note == null },
                    ),
                )
            }
        }
    }

    private suspend fun blockAddVerseNote() {
        val maxFreeVerseNotes = getMaxFreeVerseNotesAmount()
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTES_LIMIT_REACHED,
            params = mapOf(
                AnalyticsParams.MAX_FREE_NOTES to maxFreeVerseNotes,
                AnalyticsParams.SOURCE to VERSE_NOTES_LIMIT_SOURCE,
            ),
        )
        navigator.navigate(
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = maxFreeVerseNotes,
                type = AddNotesFreeWarningType.VERSE,
            ),
        )
    }

    private fun copySelection() {
        val selection = getCurrentSelection() ?: return
        viewModelScope.launch {
            val shareContent = getVersesShareContent(
                bookId = selection.chapter.bookId,
                chapterNumber = selection.chapter.chapterNumber,
                verseNumbers = selection.verseNumbers,
            )?.withPhrase(selection.phraseQuote) ?: return@launch
            trackEvent(
                name = AnalyticsEventNames.VERSES_COPIED,
                params = mapOf(
                    AnalyticsParams.VERSE_COUNT to selection.verseNumbers.size,
                    AnalyticsParams.IS_PHRASE to selection.isPhrase,
                ),
            )
            uiAction.emit(
                VerseSelectionUiAction.CopyToClipboard(shareContent.shareText),
            )
            uiAction.emit(VerseSelectionUiAction.NotifyCopied)
        }
    }

    private fun shareSelection() {
        val selection = getCurrentSelection() ?: return
        trackEvent(
            name = AnalyticsEventNames.VERSE_SHARE_OPENED,
            params = mapOf(
                AnalyticsParams.VERSE_COUNT to selection.verseNumbers.size,
                AnalyticsParams.IS_PHRASE to selection.isPhrase,
            ),
        )
        navigator.navigate(
            ShareVerseNavRoute(
                bookId = selection.chapter.bookId.name,
                chapterNumber = selection.chapter.chapterNumber,
                verseNumbers = selection.verseNumbers,
                phraseQuote = selection.phraseQuote,
            ),
        )
    }

    private fun ChapterAnnotations.getActiveColorOrNull(selection: VerseSelection): HighlightColor? {
        val colors = if (selection.isPhrase) {
            selection.phrase.map { fragment ->
                fragment.getActiveColorOrNull(highlightRangesByVerse[fragment.ref.verseNumber].orEmpty())
            }
        } else {
            selection.verseNumbers.map { verseNumber -> highlightColorByVerse[verseNumber] }
        }
        return colors.distinct().singleOrNull()
    }

    private fun ChapterAnnotations.toSelectionNote(noteId: String): SelectionNoteUiModel = SelectionNoteUiModel(
        noteId = noteId,
        verseNumbers = noteVerseNumbersById.getValue(noteId),
    )

    private fun getCurrentSelection(): VerseSelection? = observeVerseSelection().value

    private fun emitAction(action: VerseSelectionUiAction) {
        viewModelScope.launch { uiAction.emit(action) }
    }

    companion object {
        private const val VERSE_NOTES_LIMIT_SOURCE = "selection_menu"
        private const val PHRASE_HIGHLIGHT_SOURCE = "panel"
    }
}
