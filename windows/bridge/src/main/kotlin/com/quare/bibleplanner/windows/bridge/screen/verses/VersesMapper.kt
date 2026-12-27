package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorUiAction
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorUiModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiAction
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiState
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiAction
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState

internal class VersesMapper {
    fun mapSelection(state: VerseSelectionUiState): VerseSelectionState = VerseSelectionState(
        bookId = state.chapter.bookId.name,
        chapterNumber = state.chapter.chapterNumber,
        verseNumbers = state.verseNumbersLabel,
        verseCount = state.verseNumbers.size,
        presets = PresetHighlightColor.entries.map { preset -> HighlightColor.Preset(preset).toState() },
        lockedColorKeys = PresetHighlightColor.entries
            .filter { preset -> preset.requiresPro && !state.isProUser }
            .map(PresetHighlightColor::key),
        customColors = state.customColors.map { color -> color.toState() },
        canCreateColors = state.isProUser,
        picker = state.customColorPicker?.let(::mapPicker),
        activeColorKey = state.activeColor?.key,
        isSaved = state.isSelectionSaved,
        hasNote = state.note != null,
        phraseQuote = state.phraseQuote,
    )

    // Why: null for a color this app doesn't know, and for a preset, which is never removed.
    fun mapSelectionEventOrNull(event: VerseSelectionEvent): VerseSelectionUiEvent? = when (event) {
        VerseSelectionEvent.Close -> VerseSelectionUiEvent.OnClearSelectionClick

        VerseSelectionEvent.SelectWholeVerses -> VerseSelectionUiEvent.OnWholeVersesClick

        is VerseSelectionEvent.Highlight ->
            HighlightColor
                .fromKey(event.colorKey)
                ?.let(VerseSelectionUiEvent::OnHighlightColorClick)

        VerseSelectionEvent.OpenLockedColor -> VerseSelectionUiEvent.OnLockedColorClick

        VerseSelectionEvent.OpenPicker -> VerseSelectionUiEvent.OnCustomColorPickerOpen

        is VerseSelectionEvent.ChangeColor -> VerseSelectionUiEvent.OnCustomColorChange(
            hue = event.hue,
            saturation = event.saturation,
            lightness = event.lightness,
        )

        is VerseSelectionEvent.ChangeCode -> VerseSelectionUiEvent.OnCustomColorCodeChange(event.code)

        VerseSelectionEvent.ApplyColor -> VerseSelectionUiEvent.OnCustomColorApplyClick

        VerseSelectionEvent.CancelPicker -> VerseSelectionUiEvent.OnCustomColorCancelClick

        is VerseSelectionEvent.RemoveColor ->
            (HighlightColor.fromKey(event.colorKey) as? HighlightColor.Custom)
                ?.let(VerseSelectionUiEvent::OnCustomColorLongClick)

        VerseSelectionEvent.ToggleSaved -> VerseSelectionUiEvent.OnToggleSavedClick

        VerseSelectionEvent.OpenNote -> VerseSelectionUiEvent.OnNoteClick

        VerseSelectionEvent.Share -> VerseSelectionUiEvent.OnShareClick

        VerseSelectionEvent.Copy -> VerseSelectionUiEvent.OnCopyClick
    }

    // Why: the app says the verses were copied once Windows took them, so the notice the shared code sends is left out.
    fun mapSelectionActionOrNull(action: VerseSelectionUiAction): VerseSelectionAction? = when (action) {
        is VerseSelectionUiAction.CopyToClipboard -> VerseSelectionAction.Copy(action.text)
        VerseSelectionUiAction.NotifyCopied -> null
    }

    fun mapDeleteColorEvent(event: DeleteColorEvent): DeleteHighlightColorUiEvent = when (event) {
        is DeleteColorEvent.Delete -> DeleteHighlightColorUiEvent.OnConfirmClick(event.keepsHighlights)
        DeleteColorEvent.Cancel -> DeleteHighlightColorUiEvent.OnCancelClick
    }

    fun mapDeleteColorAction(action: DeleteHighlightColorUiAction): DeleteColorAction = when (action) {
        is DeleteHighlightColorUiAction.NotifyDeletion -> DeleteColorAction.Deleted(action.hasKeptHighlights)
    }

    private fun mapPicker(picker: CustomColorUiModel): ColorPickerState = ColorPickerState(
        hue = picker.hue,
        saturation = picker.saturation,
        lightness = picker.lightness,
        lowestLightness = HighlightColor.Custom.MIN_LIGHTNESS,
        highestLightness = HighlightColor.Custom.MAX_LIGHTNESS,
        code = picker.code,
        codeError = picker.codeError,
        canApply = picker.isApplyEnabled,
    )

    fun mapNote(state: VerseNoteUiState): VerseNoteState = VerseNoteState(
        bookId = state.bookId.name,
        chapterNumber = state.chapterNumber,
        verseNumbers = state.verseNumbers.toVerseNumbersLabel(),
        quote = state.quote,
        isPhraseQuote = state.isPhraseQuote,
        text = state.text,
        isSaveEnabled = state.isSaveEnabled,
        isExisting = state.isExisting,
        isConfirmingDelete = state.isDeleteConfirmationVisible,
    )

    fun mapNoteEvent(event: VerseNoteEvent): VerseNoteUiEvent = when (event) {
        is VerseNoteEvent.ChangeText -> VerseNoteUiEvent.OnTextChange(event.text)
        VerseNoteEvent.Save -> VerseNoteUiEvent.OnSaveClick
        VerseNoteEvent.Delete -> VerseNoteUiEvent.OnDeleteClick
        VerseNoteEvent.ConfirmDelete -> VerseNoteUiEvent.OnDeleteConfirm
        VerseNoteEvent.CancelDelete -> VerseNoteUiEvent.OnDeleteCancel
        VerseNoteEvent.Dismiss -> VerseNoteUiEvent.OnDismiss
    }

    fun mapShare(state: ShareVerseUiState): ShareVerseState = ShareVerseState(
        reference = state.reference,
        isReady = state.isReady,
    )

    fun mapShareEvent(event: ShareVerseEvent): ShareVerseUiEvent = when (event) {
        ShareVerseEvent.ShareText -> ShareVerseUiEvent.OnShareAsTextClick
        ShareVerseEvent.ShareImage -> ShareVerseUiEvent.OnShareAsImageClick
        ShareVerseEvent.Dismiss -> ShareVerseUiEvent.OnDismiss
    }

    // Why: null for what the image composer does, which is another screen.
    fun mapShareActionOrNull(action: ShareVerseUiAction): ShareVerseAction? =
        (action as? ShareVerseUiAction.ShareText)?.let { shared ->
            ShareVerseAction.ShareText(shared.content.shareText)
        }
}
