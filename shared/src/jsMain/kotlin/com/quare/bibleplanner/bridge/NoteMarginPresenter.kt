@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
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

    fun observeNotes(onChange: (Array<JsMarginNote>) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { state ->
            onChange(state.marginNotes.map(MarginNoteUiModel::toJs).toTypedArray())
        }
        return JsWatch(watch::cancel)
    }

    fun handleNoteClick(noteId: String) {
        holder.viewModel.onEvent(NoteMarginUiEvent.OnNoteClick(noteId))
    }

    fun dispose() {
        holder.clear()
    }
}
