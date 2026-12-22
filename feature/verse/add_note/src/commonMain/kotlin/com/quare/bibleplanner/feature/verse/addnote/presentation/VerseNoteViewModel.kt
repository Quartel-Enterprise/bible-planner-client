package com.quare.bibleplanner.feature.verse.addnote.presentation

import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.books.domain.usecase.GetVersesShareContent
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.core.verseannotations.domain.usecase.DeleteVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveNoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteInputMode
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class VerseNoteViewModel internal constructor(
    private val getVerseNote: GetVerseNote,
    private val saveVerseNote: SaveVerseNote,
    private val deleteVerseNote: DeleteVerseNote,
    private val getVersesShareContent: GetVersesShareContent,
    private val observeNoteDrawing: ObserveNoteDrawing,
    private val navigator: Navigator,
    route: VerseNoteNavRoute,
    trackEvent: TrackEvent,
) : TrackedViewModel<VerseNoteUiEvent>(trackEvent) {
    private val noteId = route.noteId
    private val chapter = ChapterRef(
        bibleVersionId = route.bibleVersionId,
        bookId = BookId.valueOf(route.bookId),
        chapterNumber = route.chapterNumber,
    )
    private val verseNumbers = route.verseNumbers
    private val phraseQuote = route.phraseQuote

    // Why: a second save or delete tap before the write finishes would write twice and leave twice.
    private var writeJob: Job? = null

    // Why: a note that loads after the user started typing must not replace what they typed.
    private var isTextEdited = false

    // Why: the same for a drawing that arrives after the user started writing by hand.
    private var isDrawingEdited = false
    private var isInputModeChosen = false

    val uiState: StateFlow<VerseNoteUiState>
        field = MutableStateFlow(
            VerseNoteUiState(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
                verseNumbers = verseNumbers,
                quote = phraseQuote.orEmpty(),
                isPhraseQuote = phraseQuote != null,
                text = "",
                inputMode = VerseNoteInputMode.TEXT,
                noteDrawing = null,
                drawingStatus = NoteDrawingStatus.NONE,
                // Why: until the stored note says whether it has a drawing, strokes could replace one unseen.
                isDrawingEditable = route.noteId == null,
                isDrawingTooLarge = false,
                isSaveEnabled = false,
                isExisting = noteId != null,
                isDeleteConfirmationVisible = false,
                isClearDrawingConfirmationVisible = false,
            ),
        )

    val stateWatcher: FlowWatcher<VerseNoteUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    init {
        loadNote()
        loadQuote()
    }

    override fun handleEvent(event: VerseNoteUiEvent) {
        when (event) {
            is VerseNoteUiEvent.OnTextChange -> {
                isTextEdited = true
                uiState.update { it.copy(text = event.text).withSaveEnabled() }
            }

            is VerseNoteUiEvent.OnInputModeClick -> {
                isInputModeChosen = true
                uiState.update { it.copy(inputMode = event.inputMode) }
            }

            is VerseNoteUiEvent.OnDrawingChange -> updateDrawing(event.noteDrawing)

            VerseNoteUiEvent.OnClearDrawingClick -> openClearConfirmation()

            VerseNoteUiEvent.OnClearDrawingConfirm -> clearDrawing()

            VerseNoteUiEvent.OnClearDrawingCancel -> uiState.update {
                it.copy(isClearDrawingConfirmationVisible = false)
            }

            VerseNoteUiEvent.OnSaveClick -> saveNote()

            VerseNoteUiEvent.OnDeleteClick -> uiState.update { it.copy(isDeleteConfirmationVisible = true) }

            VerseNoteUiEvent.OnDeleteConfirm -> deleteNote()

            VerseNoteUiEvent.OnDeleteCancel -> uiState.update { it.copy(isDeleteConfirmationVisible = false) }

            // Why: a save or delete in flight leaves on its own; leaving now too would pop the screen below.
            VerseNoteUiEvent.OnDismiss -> if (writeJob?.isActive != true) navigator.navigateBack()
        }
    }

    private fun loadNote() {
        val existingNoteId = noteId ?: return
        viewModelScope.launch {
            val note = getVerseNote(existingNoteId)
            if (note != null && !isTextEdited) {
                uiState.update { it.copy(text = note.text).withSaveEnabled() }
            }
            loadDrawing(
                noteId = existingNoteId,
                hasText = !note?.text.isNullOrBlank(),
            )
        }
    }

    // Why: a note written by hand alone opens on its drawing; the text's page would look like an empty note.
    private suspend fun loadDrawing(
        noteId: String,
        hasText: Boolean,
    ) {
        observeNoteDrawing(noteId)
            .takeWhile { !isDrawingEdited }
            .collect { content ->
                val hasDrawing = content.drawingStatus != NoteDrawingStatus.NONE
                uiState.update { state ->
                    state
                        .copy(
                            noteDrawing = content.drawing,
                            drawingStatus = content.drawingStatus,
                            isDrawingEditable = content.drawingStatus.isEditable,
                            inputMode = if (hasDrawing && !hasText && !isInputModeChosen) {
                                VerseNoteInputMode.HANDWRITING
                            } else {
                                state.inputMode
                            },
                        ).withSaveEnabled()
                }
            }
    }

    private fun updateDrawing(noteDrawing: NoteDrawing) {
        if (!uiState.value.isDrawingEditable) return
        isDrawingEdited = true
        val isEmpty = noteDrawing.strokes.isEmpty()
        uiState.update { state ->
            state
                .copy(
                    noteDrawing = noteDrawing.takeUnless { isEmpty },
                    drawingStatus = if (isEmpty) NoteDrawingStatus.NONE else NoteDrawingStatus.READY,
                    isDrawingTooLarge = false,
                ).withSaveEnabled()
        }
    }

    private fun openClearConfirmation() {
        if (!canClearDrawing()) return
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_CLEAR_OPENED,
            params = emptyMap(),
        )
        uiState.update { it.copy(isClearDrawingConfirmationVisible = true) }
    }

    // Why: one this version can't read, or that hasn't arrived, would be erased without anyone having seen it.
    private fun canClearDrawing(): Boolean = uiState.value.drawingStatus == NoteDrawingStatus.READY

    // Why: like erasing the text, it only reaches the note on save, so leaving without saving keeps the drawing.
    private fun clearDrawing() {
        if (!canClearDrawing()) return
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_CLEAR_CONFIRMED,
            params = emptyMap(),
        )
        isDrawingEdited = true
        uiState.update { state ->
            state
                .copy(
                    noteDrawing = null,
                    drawingStatus = NoteDrawingStatus.NONE,
                    isDrawingEditable = true,
                    isDrawingTooLarge = false,
                    isClearDrawingConfirmationVisible = false,
                ).withSaveEnabled()
        }
    }

    private fun VerseNoteUiState.withSaveEnabled(): VerseNoteUiState = copy(
        isSaveEnabled = text.isNotBlank() || drawingStatus != NoteDrawingStatus.NONE,
    )

    private fun loadQuote() {
        if (phraseQuote != null) return
        viewModelScope.launch {
            val shareContent = getVersesShareContent(
                bookId = chapter.bookId,
                chapterNumber = chapter.chapterNumber,
                verseNumbers = verseNumbers,
            ) ?: return@launch
            uiState.update { it.copy(quote = shareContent.text) }
        }
    }

    private fun saveNote() {
        if (writeJob?.isActive == true) return
        val state = uiState.value
        writeJob = viewModelScope.launch {
            val result = saveVerseNote(
                noteId = noteId,
                chapter = chapter,
                verseNumbers = verseNumbers,
                text = state.text,
                drawingEdit = createDrawingEdit(state.noteDrawing),
            )
            when (result) {
                SaveVerseNoteResult.SAVED -> {
                    trackSaved(state)
                    navigator.navigateBack()
                }

                SaveVerseNoteResult.DRAWING_TOO_LARGE -> {
                    trackEvent(
                        name = AnalyticsEventNames.VERSE_NOTE_DRAWING_TOO_LARGE,
                        params = emptyMap(),
                    )
                    uiState.update { it.copy(isDrawingTooLarge = true) }
                }
            }
        }
    }

    private fun createDrawingEdit(noteDrawing: NoteDrawing?): NoteDrawingEdit = when {
        !isDrawingEdited -> NoteDrawingEdit.Keep
        noteDrawing == null -> NoteDrawingEdit.Clear
        else -> NoteDrawingEdit.Replace(noteDrawing)
    }

    private fun trackSaved(state: VerseNoteUiState) {
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_SAVED,
            params = mapOf(
                AnalyticsParams.NOTE_LENGTH to state.text.length,
                AnalyticsParams.VERSE_COUNT to verseNumbers.size,
                AnalyticsParams.IS_EXISTING to (noteId != null),
                AnalyticsParams.HAS_DRAWING to (state.drawingStatus != NoteDrawingStatus.NONE),
            ),
        )
    }

    private fun deleteNote() {
        val existingNoteId = noteId ?: return
        if (writeJob?.isActive == true) return
        uiState.update { it.copy(isDeleteConfirmationVisible = false) }
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTE_DELETED,
            params = mapOf(AnalyticsParams.VERSE_COUNT to verseNumbers.size),
        )
        writeJob = viewModelScope.launch {
            deleteVerseNote(existingNoteId)
            navigator.navigateBack()
        }
    }
}
