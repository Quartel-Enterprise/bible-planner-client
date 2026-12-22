@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.feature.verse.addnote.presentation.NoteMarginViewModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent
import org.koin.core.parameter.parametersOf
import org.koin.mp.KoinPlatform

/*
 * Why: firstVerseNumber is the verse the note goes beside and verseNumbers all it covers ("1-3, 5"). text is empty in a
 * note written only by hand; drawing and drawingStatus are those of JsVerseNoteState.
 */
class JsMarginNote internal constructor(
    val noteId: String,
    val firstVerseNumber: Int,
    val verseNumbers: String,
    val text: String,
    val drawing: JsNoteDrawing?,
    val drawingStatus: String,
)

/*
 * Why: the notes of one chapter for the margin beside its text, by the names a JsReadChapter carries. A browser only
 * shows what other devices wrote by hand, so nothing here draws.
 */
class NoteMarginPresenter(
    bibleVersionId: String,
    bookId: String,
    chapterNumber: Int,
) {
    private val holder = ViewModelHolder(NoteMarginViewModel::class) {
        KoinPlatform.getKoin().get {
            parametersOf(
                ChapterRef(
                    bibleVersionId = bibleVersionId,
                    bookId = BookId.valueOf(bookId),
                    chapterNumber = chapterNumber,
                ),
            )
        }
    }

    // Why: any note's change sends them all again, and a drawing is long to map and to draw; by note id.
    private var mappedDrawings: Map<String, Pair<NoteDrawing, JsNoteDrawing>> = emptyMap()

    fun observeNotes(onChange: (Array<JsMarginNote>) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            onChange(toJsNotes(state.marginNotes))
        }
        return JsWatch(watch::cancel)
    }

    fun handleNoteClick(noteId: String) {
        holder.viewModel.onEvent(NoteMarginUiEvent.OnNoteClick(noteId))
    }

    fun dispose() {
        holder.clear()
    }

    private fun toJsNotes(notes: List<MarginNoteUiModel>): Array<JsMarginNote> {
        mappedDrawings = notes
            .mapNotNull { note ->
                note.noteDrawing?.let { drawing ->
                    val mapped = mappedDrawings[note.noteId]?.takeIf { (source, _) -> source == drawing }
                    note.noteId to (mapped ?: (drawing to drawing.toJs()))
                }
            }.toMap()
        return notes.map { note -> note.toJs(mappedDrawings[note.noteId]?.second) }.toTypedArray()
    }
}
