package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.clickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.android.notedrawing.canvas.NoteDrawingTooLargeMessage
import com.quare.bibleplanner.android.notedrawing.canvas.NoteMarginCanvasBox
import com.quare.bibleplanner.android.notedrawing.canvas.UnavailableNoteMarginMessage
import com.quare.bibleplanner.android.notedrawing.canvas.isPen
import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.android.notedrawing.R as NoteDrawingR

private const val TYPED_TEXT_MAX_LINES = 12
private const val EMPTY_LABEL_ALPHA = 0.5f
private val noteTopPadding = 10.dp
private val labelWidth = 40.dp
private val noteTextPadding = 8.dp
private val noteShape = RoundedCornerShape(8.dp)

/*
 * Why: the verse's number has a column of its own, since over the canvas it would take the first of the few lines a
 * short verse leaves, and what is written there starts beside the verse's own first line.
 */
@Composable
internal fun NoteMarginCell(
    state: NoteMarginState,
    chapter: ChapterRef,
    verseNumber: Int,
) {
    if (!state.isReady(chapter)) return
    val notes = state.getNotes(
        chapter = chapter,
        verseNumber = verseNumber,
    )
    FillLastColumn(modifier = Modifier.testTag(getNoteMarginCellTag(verseNumber)).keepPenFromScrolling()) {
        // Why: a verse with no note yet is one empty canvas, which becomes the note's once it is saved.
        (0..notes.lastIndex.coerceAtLeast(0)).forEach { noteIndex ->
            key(noteIndex) {
                NoteMarginNoteBox(
                    state = state,
                    slot = NoteMarginSlot(
                        chapter = chapter,
                        verseNumber = verseNumber,
                        noteIndex = noteIndex,
                    ),
                    note = notes.getOrNull(noteIndex),
                )
            }
        }
    }
}

internal fun getNoteMarginCellTag(verseNumber: Int): String = "note_margin_$verseNumber"

@Composable
private fun NoteMarginNoteBox(
    state: NoteMarginState,
    slot: NoteMarginSlot,
    note: MarginNoteUiModel?,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val openNoteLabel = stringResource(R.string.read_open_verse_note)
    val modifier = if (note == null) {
        // Why: with nothing to open, and only a pen to write with, it would be one empty stop per verse for a screen reader.
        Modifier.semantics { hideFromAccessibility() }
    } else {
        Modifier.clickable(
            interactionSource = interactionSource,
            // Why: a layer of its own shows it, since a clip for its corners would also cut the ink written past them.
            indication = null,
            onClickLabel = openNoteLabel,
            role = Role.Button,
        ) {
            state.openNote(
                chapter = slot.chapter,
                noteId = note.noteId,
            )
        }
    }
    Box(
        modifier = modifier,
        propagateMinConstraints = true,
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(noteShape)
                .indication(
                    interactionSource = interactionSource,
                    indication = ripple(),
                ),
        )
        val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
        Text(
            modifier = Modifier
                .padding(
                    top = noteTopPadding,
                ).wrapContentSize(Alignment.TopStart)
                .widthIn(max = labelWidth),
            text = stringResource(
                R.string.read_note_margin_verse,
                (note?.verseNumbers ?: listOf(slot.verseNumber)).toVerseNumbersLabel(),
            ),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (note == null) labelColor.copy(alpha = EMPTY_LABEL_ALPHA) else labelColor,
        )
        FillLastColumn(modifier = Modifier.padding(start = labelWidth)) {
            if (!note?.typedText.isNullOrBlank()) {
                Text(
                    modifier = Modifier.padding(vertical = noteTextPadding),
                    text = note.typedText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = displaySerifFontFamily,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = TYPED_TEXT_MAX_LINES,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (note?.isDrawingTooLarge == true) NoteDrawingTooLargeMessage()
            if (note == null || note.isDrawingEditable) {
                val drawingDescription = stringResource(NoteDrawingR.string.note_drawing_description)
                NoteMarginCanvasBox(
                    modifier = if (note?.noteDrawing == null) {
                        Modifier
                    } else {
                        Modifier.semantics { contentDescription = drawingDescription }
                    },
                    state = state.getCanvas(slot),
                    canvasGroup = state.canvasGroup,
                )
            } else {
                UnavailableNoteMarginMessage(
                    modifier = Modifier.padding(vertical = noteTextPadding),
                    drawingStatus = note.drawingStatus,
                )
            }
        }
    }
}

// Why: a pen that slides over the typed text or the number is about to write, not to move the page.
private fun Modifier.keepPenFromScrolling(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent()
                .changes
                .filter { change -> change.isPen() && change.pressed && change.positionChanged() }
                .forEach(PointerInputChange::consume)
        }
    }
}
