package com.quare.bibleplanner.android.feature.versenote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.foldLayoutMinWidth
import com.quare.bibleplanner.android.designsystem.fold.rememberTabletopFold
import com.quare.bibleplanner.android.designsystem.sheet.AppModalBottomSheet
import com.quare.bibleplanner.android.designsystem.sheet.LocalSheetForm
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseGuard
import com.quare.bibleplanner.android.designsystem.sheet.SheetForm
import com.quare.bibleplanner.android.designsystem.text.SyncedTextFieldState
import com.quare.bibleplanner.android.designsystem.text.rememberSyncedTextFieldState
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasBar
import com.quare.bibleplanner.android.notedrawing.canvas.NoteCanvasState
import com.quare.bibleplanner.android.notedrawing.canvas.rememberNoteCanvasState
import com.quare.bibleplanner.core.books.util.getVerseReferenceLabel
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteInputMode
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState

private val sheetMaxWidth = 600.dp
private val dialogMaxWidth = 520.dp
private val headerToggleWidth = 280.dp
private val pageMinHeight = 200.dp
private val shortPageMinHeight = 112.dp

@Composable
internal fun VerseNoteContent(
    uiState: VerseNoteUiState,
    onEvent: (VerseNoteUiEvent) -> Unit,
) {
    // Why: held outside the sheet, whose form changes as the window turns, so neither text nor strokes are lost with it.
    val synced = rememberSyncedTextFieldState(
        value = uiState.text,
        onValueChange = { text -> onEvent(VerseNoteUiEvent.OnTextChange(text)) },
    )
    val canvasState = rememberNoteCanvasState(
        noteDrawing = uiState.noteDrawing,
        onDrawingChange = { noteDrawing -> onEvent(VerseNoteUiEvent.OnDrawingChange(noteDrawing)) },
    )
    val sheetForm = LocalSheetForm.current
    val isTabletop = sheetForm == SheetForm.BOTTOM_SHEET && rememberTabletopFold(foldLayoutMinWidth) != null
    val isShort = isTabletop || sheetForm == SheetForm.SIDE_CARD
    val hasCanvas = uiState.isDrawingEditable && uiState.inputMode == VerseNoteInputMode.HANDWRITING
    // Why: under the tools like in the text's page, except where the page is too short to spare its height to it.
    val isDeleteInFooter = uiState.isExisting && hasCanvas && !isShort
    val reference = getVerseReferenceLabel(
        bookId = uiState.bookId,
        chapterNumber = uiState.chapterNumber,
        verseNumbers = uiState.verseNumbers,
    )
    AppModalBottomSheet(
        title = stringResource(if (uiState.isExisting) R.string.verse_note_edit_title else R.string.verse_note_title),
        subtitle = if (uiState.isPhraseQuote) {
            stringResource(
                R.string.verse_note_phrase_reference,
                reference,
            )
        } else {
            reference
        },
        onDismiss = { onEvent(VerseNoteUiEvent.OnDismiss) },
        sheetMaxWidth = if (sheetForm == SheetForm.DIALOG) dialogMaxWidth else sheetMaxWidth,
        // Why: the side of a writing hand lands outside often, and closing would lose what is being written.
        isTapOutsideIgnored = true,
        headerAction = { sheetCloseGuard ->
            // Why: half a window is too low for a row of its own, which would come out of the room to write.
            if (isTabletop) {
                VerseNoteInputModeToggle(
                    modifier = Modifier
                        .width(headerToggleWidth)
                        .padding(end = 12.dp),
                    selectedMode = uiState.inputMode,
                    onModeClick = { inputMode -> onEvent(VerseNoteUiEvent.OnInputModeClick(inputMode)) },
                )
            }
            SaveButton(
                // Why: the typed text reaches the view model a frame later, so the field decides; the click sends it.
                isEnabled = synced.textFieldState.text.isNotBlank() || uiState.drawingStatus != NoteDrawingStatus.NONE,
                onClick = {
                    sheetCloseGuard.close {
                        synced.sendLatest()
                        onEvent(VerseNoteUiEvent.OnSaveClick)
                    }
                },
            )
        },
        // Why: a drag on the canvas draws instead of scrolling, so a tall drawing must not push the tools out of reach.
        footer = if (hasCanvas) {
            {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (uiState.isDrawingTooLarge) TooLargeMessage()
                    NoteCanvasBar(
                        state = canvasState,
                        onClearClick = { onEvent(VerseNoteUiEvent.OnClearDrawingClick) },
                    )
                    if (isDeleteInFooter) {
                        DeleteButton(onClick = { onEvent(VerseNoteUiEvent.OnDeleteClick) })
                    }
                }
            }
        } else {
            null
        },
    ) { sheetCloseGuard ->
        VerseNoteEditorContent(
            uiState = uiState,
            synced = synced,
            canvasState = canvasState,
            isShort = isShort,
            hasToggle = !isTabletop,
            hasDeleteButton = uiState.isExisting && !isDeleteInFooter,
            onEvent = onEvent,
        )
        VerseNoteDialogOverlay(
            uiState = uiState,
            canvasState = canvasState,
            reference = reference,
            sheetCloseGuard = sheetCloseGuard,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun SaveButton(
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    Button(
        enabled = isEnabled,
        onClick = onClick,
    ) {
        Text(text = stringResource(R.string.verse_note_save))
    }
}

// Why: where the page is short and the Scripture shows beside or above it, the quote would only repeat it.
@Composable
private fun VerseNoteEditorContent(
    uiState: VerseNoteUiState,
    synced: SyncedTextFieldState,
    canvasState: NoteCanvasState,
    isShort: Boolean,
    hasToggle: Boolean,
    hasDeleteButton: Boolean,
    onEvent: (VerseNoteUiEvent) -> Unit,
) {
    val minHeight = if (isShort) shortPageMinHeight else pageMinHeight
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (uiState.quote.isNotEmpty() && !isShort) {
            VerseNoteQuoteCard(quote = uiState.quote)
        }
        if (hasToggle) {
            VerseNoteInputModeToggle(
                selectedMode = uiState.inputMode,
                onModeClick = { inputMode -> onEvent(VerseNoteUiEvent.OnInputModeClick(inputMode)) },
            )
        }
        when (uiState.inputMode) {
            VerseNoteInputMode.TEXT -> VerseNoteTextSection(
                textFieldState = synced.textFieldState,
                minHeight = minHeight,
                isFocusRequested = !uiState.isLoadingDrawing(),
            )

            VerseNoteInputMode.HANDWRITING -> VerseNoteHandwritingSection(
                uiState = uiState,
                canvasState = canvasState,
                canvasMinHeight = minHeight,
            )
        }
        // Why: Save is on both pages, and a note it refuses must say so on either; the canvas's page says it by its tools.
        if (uiState.isDrawingTooLarge && uiState.inputMode == VerseNoteInputMode.TEXT) TooLargeMessage()
        if (hasDeleteButton) {
            DeleteButton(onClick = { onEvent(VerseNoteUiEvent.OnDeleteClick) })
        }
    }
}

// Why: a note that is only handwriting opens on it a moment later, and the keyboard would flash up before that.
private fun VerseNoteUiState.isLoadingDrawing(): Boolean = drawingStatus == NoteDrawingStatus.NONE && !isDrawingEditable

@Composable
private fun TooLargeMessage() {
    Text(
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        text = stringResource(R.string.verse_note_too_large),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}

@Composable
private fun DeleteButton(onClick: () -> Unit) {
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    ) {
        Icon(
            modifier = Modifier.size(ButtonDefaults.IconSize),
            imageVector = Icons.Outlined.Delete,
            contentDescription = null,
        )
        Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
        Text(text = stringResource(R.string.verse_note_delete))
    }
}

@Composable
private fun VerseNoteDialogOverlay(
    uiState: VerseNoteUiState,
    canvasState: NoteCanvasState,
    reference: String,
    sheetCloseGuard: SheetCloseGuard,
    onEvent: (VerseNoteUiEvent) -> Unit,
) {
    if (uiState.isDeleteConfirmationVisible) {
        DeleteVerseNoteDialog(
            reference = reference,
            onConfirm = { sheetCloseGuard.close { onEvent(VerseNoteUiEvent.OnDeleteConfirm) } },
            onDismiss = { onEvent(VerseNoteUiEvent.OnDeleteCancel) },
        )
    }
    if (uiState.isClearDrawingConfirmationVisible) {
        ClearNoteDrawingDialog(
            onConfirm = {
                canvasState.prepareForClear()
                onEvent(VerseNoteUiEvent.OnClearDrawingConfirm)
            },
            onDismiss = { onEvent(VerseNoteUiEvent.OnClearDrawingCancel) },
        )
    }
}
