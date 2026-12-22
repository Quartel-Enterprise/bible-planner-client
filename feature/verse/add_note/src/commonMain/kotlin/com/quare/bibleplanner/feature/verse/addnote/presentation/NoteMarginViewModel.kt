package com.quare.bibleplanner.feature.verse.addnote.presentation

import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.TrackedViewModel
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.utils.suspendRunCatching
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetMaxFreeVerseNotesAmount
import com.quare.bibleplanner.core.verseannotations.domain.usecase.GetVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ObserveChapterMarginNotes
import com.quare.bibleplanner.core.verseannotations.domain.usecase.SaveVerseNote
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ShouldBlockAddVerseNote
import com.quare.bibleplanner.feature.verse.addnote.presentation.mapper.NoteMarginUiStateMapper
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginDrawingDraft
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiAction
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiState
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.SavedMarginDrawing
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

// Why: the reader's margin has no save button, so what is drawn beside a verse is saved once the pen rests.
class NoteMarginViewModel internal constructor(
    private val chapter: ChapterRef,
    private val getVerseNote: GetVerseNote,
    private val saveVerseNote: SaveVerseNote,
    private val shouldBlockAddVerseNote: ShouldBlockAddVerseNote,
    private val getMaxFreeVerseNotesAmount: GetMaxFreeVerseNotesAmount,
    private val navigator: Navigator,
    private val applicationScope: ApplicationScope,
    uiStateMapper: NoteMarginUiStateMapper,
    observeChapterMarginNotes: ObserveChapterMarginNotes,
    trackEvent: TrackEvent,
) : TrackedViewModel<NoteMarginUiEvent>(trackEvent) {
    private val logger = Logger.withTag("NoteMargin")
    private val saveDelay: Duration = 1.seconds
    private val drafts = MutableStateFlow(emptyMap<String, MarginDrawingDraft>())
    private val savedDrawings = MutableStateFlow(emptyMap<String, SavedMarginDrawing>())
    private val saveJobs = mutableMapOf<String, Job>()
    private val newNoteIdByVerse = mutableMapOf<Int, String>()

    // Why: the free limit counts the notes already written, so two new ones must not be checked side by side.
    private val saveMutex = Mutex()

    // Why: a save outlives the reader, and what it finds must not then open over the screen the person moved to.
    private var isReaderGone = false

    // Why: null until the notes are read.
    private val notes: StateFlow<List<MarginNote>?> = observeChapterMarginNotes(chapter).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    val uiAction: SharedFlow<NoteMarginUiAction>
        field = MutableSharedFlow<NoteMarginUiAction>()

    val uiState: StateFlow<NoteMarginUiState> = combine(
        notes,
        drafts,
        savedDrawings,
        uiStateMapper::map,
    ).stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = NoteMarginUiState(
            isLoaded = false,
            marginNotes = emptyList(),
        ),
    )

    val stateWatcher: FlowWatcher<NoteMarginUiState> by lazy { FlowWatcher(uiState, viewModelScope) }

    val actionWatcher: FlowWatcher<NoteMarginUiAction> by lazy { FlowWatcher(uiAction, viewModelScope) }

    init {
        viewModelScope.launch {
            var listedNoteIds = emptySet<String>()
            notes.filterNotNull().collect { marginNotes ->
                dropLandedDrafts()
                dropPassedDrawings(listedNoteIds)
                listedNoteIds = marginNotes.map { it.verseNote.id }.toSet()
            }
        }
    }

    override fun handleEvent(event: NoteMarginUiEvent) {
        when (event) {
            is NoteMarginUiEvent.OnDrawingChange -> updateDrawing(event)
            is NoteMarginUiEvent.OnNoteClick -> openNote(event.noteId)
        }
    }

    // Why: turning the page or closing the margin must not lose the last strokes to the delay.
    override fun onCleared() {
        isReaderGone = true
        val unsavedIds = drafts.value.values
            .filterNot { it.isSaved || it.isTooLarge }
            .map { it.noteId }
        unsavedIds.forEach { noteId -> applicationScope.launch { saveDraft(noteId) } }
        super.onCleared()
    }

    private fun updateDrawing(event: NoteMarginUiEvent.OnDrawingChange) {
        val noteId = event.noteId ?: findNewNoteId(event.verseNumber) ?: createNewNoteId(event.verseNumber)
        // Why: drawing over one that hasn't arrived, or that this version can't read, would replace it unseen.
        if (uiState.value.marginNotes.any { it.noteId == noteId && !it.isDrawingEditable }) return
        val storedNote = findNote(noteId)
        if (event.noteDrawing.strokes.isEmpty() && storedNote == null && noteId !in drafts.value) return
        drafts.update { current ->
            current + (
                noteId to MarginDrawingDraft(
                    noteId = noteId,
                    verseNumber = event.verseNumber,
                    noteDrawing = event.noteDrawing,
                    isNewNote = storedNote == null,
                    isSaved = false,
                    savedAt = null,
                    isTooLarge = false,
                )
            )
        }
        saveJobs[noteId]?.cancel()
        saveJobs[noteId] = viewModelScope.launch {
            delay(saveDelay)
            // Why: the next stroke cancels the delay, never a save already writing the note and its file.
            applicationScope.launch { saveDraft(noteId) }
        }
    }

    /*
     * Why: the canvas learns a new note's id only once the note is listed, so strokes still arrive without one until
     * then. A note since deleted no longer counts, and the verse starts another.
     */
    private fun findNewNoteId(verseNumber: Int): String? =
        newNoteIdByVerse[verseNumber]?.takeIf { noteId -> noteId in drafts.value || findNote(noteId) != null }

    private fun createNewNoteId(verseNumber: Int): String = Uuid.random().toString().also { noteId ->
        newNoteIdByVerse[verseNumber] = noteId
    }

    private fun findNote(noteId: String): MarginNote? = notes.value?.find { it.verseNote.id == noteId }

    /*
     * Why: it runs in the app's scope, where a failure nobody catches (a full disk) would close the app. The draft stays
     * unsaved, so the next stroke or leaving the reader tries it again.
     */
    private suspend fun saveDraft(noteId: String) {
        suspendRunCatching { writeDraft(noteId) }
            .onFailure { error -> logger.e(error) { "Could not save the drawing of note $noteId" } }
    }

    private suspend fun writeDraft(noteId: String) {
        saveMutex.withLock {
            val draft = drafts.value[noteId]?.takeUnless { it.isSaved } ?: return
            val storedNote = getVerseNote(noteId)
            // Why: strokes on a note someone has just deleted must not bring it back without its text.
            if (storedNote == null && (!draft.isNewNote || draft.noteDrawing.strokes.isEmpty())) {
                drafts.update { current -> if (current[noteId] == draft) current - noteId else current }
                return
            }
            if (storedNote == null && shouldBlockAddVerseNote()) {
                blockNewNote(draft)
                return
            }
            val result = saveVerseNote(
                noteId = noteId,
                chapter = chapter,
                verseNumbers = storedNote?.verseNumbers ?: listOf(draft.verseNumber),
                text = storedNote?.text.orEmpty(),
                drawingEdit = if (draft.noteDrawing.strokes.isEmpty()) {
                    NoteDrawingEdit.Clear
                } else {
                    NoteDrawingEdit.Replace(draft.noteDrawing)
                },
            )
            finishSave(
                draft = draft,
                result = result,
                isExisting = storedNote != null,
                savedAt = getVerseNote(noteId)?.updatedAtEpochMillis,
            )
        }
    }

    // Why: strokes drawn while the save ran made another draft, which stays unsaved for its own turn.
    private fun finishSave(
        draft: MarginDrawingDraft,
        result: SaveVerseNoteResult,
        isExisting: Boolean,
        savedAt: Long?,
    ) {
        val isSaved = result == SaveVerseNoteResult.SAVED
        if (isSaved && savedAt != null && draft.noteDrawing.strokes.isNotEmpty()) {
            savedDrawings.update { current ->
                current + (
                    draft.noteId to SavedMarginDrawing(
                        noteUpdatedAtEpochMillis = savedAt,
                        noteDrawing = draft.noteDrawing,
                    )
                )
            }
        }
        drafts.update { current ->
            if (current[draft.noteId] == draft) {
                current + (
                    draft.noteId to draft.copy(
                        isSaved = isSaved,
                        savedAt = savedAt,
                        isTooLarge = !isSaved,
                    )
                )
            } else {
                current
            }
        }
        dropLandedDrafts()
        if (isSaved) {
            trackEvent(
                name = AnalyticsEventNames.MARGIN_NOTE_SAVED,
                params = mapOf(
                    AnalyticsParams.IS_EXISTING to isExisting,
                    AnalyticsParams.HAS_DRAWING to draft.noteDrawing.strokes.isNotEmpty(),
                ),
            )
        } else {
            trackEvent(
                name = AnalyticsEventNames.VERSE_NOTE_DRAWING_TOO_LARGE,
                params = emptyMap(),
            )
        }
    }

    // Why: a draft kept past its note's arrival would bring the note back on screen after someone deletes it.
    private fun dropLandedDrafts() {
        drafts.update { current ->
            current.filterValues { draft -> !draft.hasLanded(findNote(draft.noteId)?.verseNote) }
        }
    }

    // Why: a note just saved for the first time may not be listed yet, and still needs its drawing when it is.
    private fun dropPassedDrawings(previousNoteIds: Set<String>) {
        savedDrawings.update { current ->
            current.filter { (noteId, saved) ->
                val listedNote = findNote(noteId)?.verseNote
                if (listedNote == null) {
                    noteId !in previousNoteIds
                } else {
                    listedNote.updatedAtEpochMillis <= saved.noteUpdatedAtEpochMillis
                }
            }
        }
    }

    private suspend fun blockNewNote(draft: MarginDrawingDraft) {
        drafts.update { it - draft.noteId }
        if (isReaderGone) return
        val maxFreeVerseNotes = getMaxFreeVerseNotesAmount()
        trackEvent(
            name = AnalyticsEventNames.VERSE_NOTES_LIMIT_REACHED,
            params = mapOf(
                AnalyticsParams.MAX_FREE_NOTES to maxFreeVerseNotes,
                AnalyticsParams.SOURCE to MARGIN_SOURCE,
            ),
        )
        uiAction.emit(NoteMarginUiAction.DiscardStrokes(draft.verseNumber))
        navigator.navigate(
            AddNotesFreeWarningNavRoute(
                maxFreeNotesAmount = maxFreeVerseNotes,
                type = AddNotesFreeWarningType.VERSE,
            ),
        )
    }

    private fun openNote(noteId: String) {
        viewModelScope.launch {
            saveUnsavedStrokes(noteId)
            getVerseNote(noteId)?.let(::navigateToNote)
        }
    }

    // Why: the editor reads the stored drawing, and strokes saved after it opened would overwrite what is done there.
    private suspend fun saveUnsavedStrokes(noteId: String) {
        val draft = drafts.value[noteId] ?: return
        if (draft.isSaved || draft.isTooLarge) return
        saveJobs[noteId]?.cancel()
        applicationScope.launch { saveDraft(noteId) }.join()
    }

    private fun navigateToNote(note: VerseNote) {
        navigator.navigate(
            VerseNoteNavRoute(
                bibleVersionId = chapter.bibleVersionId,
                bookId = chapter.bookId.name,
                chapterNumber = chapter.chapterNumber,
                verseNumbers = note.verseNumbers,
                noteId = note.id,
                phraseQuote = null,
            ),
        )
    }

    private companion object {
        const val MARGIN_SOURCE = "reader_margin"
    }
}
