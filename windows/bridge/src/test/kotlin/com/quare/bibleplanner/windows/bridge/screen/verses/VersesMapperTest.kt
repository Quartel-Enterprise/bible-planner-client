package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.books.domain.model.VersesShareContentModel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.font.ShareCardFont
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorUiAction
import com.quare.bibleplanner.feature.read.presentation.deletecolor.DeleteHighlightColorUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteInputMode
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorCodeError
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorInput
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.CustomColorUiModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.SelectionNoteUiModel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiAction
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiState
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiAction
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiEvent
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareVerseUiState
import kotlin.test.Test
import kotlin.test.assertEquals

internal class VersesMapperTest {
    private val mapper = VersesMapper()
    private val customColor = HighlightColor.Custom(
        hue = 200,
        saturation = 80,
        lightness = 60,
    )
    private val shareContent = VersesShareContentModel(
        text = "A verse",
        reference = "Genesis 2:4",
        versionAbbreviation = "NVI",
    )

    @Test
    fun `GIVEN a free user and a Pro one WHEN mapping the selection THEN both get every preset in order`() {
        // Given
        val states = listOf(false, true).map { isProUser -> selection(isProUser = isProUser) }

        // When
        val keys = states.map { state -> mapper.mapSelection(state).presets.map(HighlightColorState::key) }

        // Then
        assertEquals(List(2) { listOf("teal", "green", "yellow", "pink", "orange", "purple") }, keys)
    }

    @Test
    fun `GIVEN a free user and a Pro one WHEN mapping the selection THEN only the free one has locked presets`() {
        // Given
        val states = listOf(false, true).map { isProUser -> selection(isProUser = isProUser) }

        // When
        val lockedKeys = states.map { state -> mapper.mapSelection(state).lockedColorKeys }

        // Then
        assertEquals(listOf(listOf("pink", "orange", "purple"), emptyList()), lockedKeys)
    }

    @Test
    fun `GIVEN a free user and a Pro one WHEN mapping the selection THEN only the Pro one creates colors`() {
        // Given
        val states = listOf(false, true).map { isProUser -> selection(isProUser = isProUser) }

        // When
        val canCreate = states.map { state -> mapper.mapSelection(state).canCreateColors }

        // Then
        assertEquals(listOf(false, true), canCreate)
    }

    @Test
    fun `GIVEN no color being made WHEN mapping the selection THEN there is no picker`() {
        // Given
        val state = selection(customColorPicker = null)

        // When
        val picker = mapper.mapSelection(state).picker

        // Then
        assertEquals(null, picker)
    }

    @Test
    fun `GIVEN a color being made WHEN mapping the selection THEN the picker has its values and the limits`() {
        // Given
        val state = selection(
            customColorPicker = picker(
                code = "#3A7BD5",
                codeError = null,
                isApplyEnabled = true,
            ),
        )

        // When
        val picker = mapper.mapSelection(state).picker

        // Then
        assertEquals(
            ColorPickerState(
                hue = 265,
                saturation = 70,
                lightness = 62,
                lowestLightness = 30,
                highestLightness = 85,
                code = "#3A7BD5",
                codeError = null,
                canApply = true,
            ),
            picker,
        )
    }

    @Test
    fun `GIVEN codes that are not colors WHEN mapping the selection THEN each is as typed with its error`() {
        // Given
        val states = listOf(
            " #12" to CustomColorCodeError.NOT_A_CODE,
            "300, 0, 0" to CustomColorCodeError.RGB_OUT_OF_RANGE,
        ).map { (code, error) ->
            selection(
                customColorPicker = picker(
                    code = code,
                    codeError = error,
                    isApplyEnabled = false,
                ),
            )
        }

        // When
        val codes = states.map { state ->
            mapper.mapSelection(state).picker?.let { picker ->
                listOf(picker.code, picker.codeError, picker.canApply)
            }
        }

        // Then
        assertEquals(
            listOf<List<Any?>?>(
                listOf(" #12", CustomColorCodeError.NOT_A_CODE, false),
                listOf("300, 0, 0", CustomColorCodeError.RGB_OUT_OF_RANGE, false),
            ),
            codes,
        )
    }

    @Test
    fun `GIVEN verses with gaps WHEN mapping the selection THEN has their chapter with their label and count`() {
        // Given
        val state = selection(verseNumbers = listOf(1, 2, 3, 5))

        // When
        val selection = mapper.mapSelection(state)

        // Then
        assertEquals("GEN", selection.bookId)
        assertEquals(2, selection.chapterNumber)
        assertEquals("1-3, 5", selection.verseNumbers)
        assertEquals(4, selection.verseCount)
    }

    @Test
    fun `GIVEN custom colors WHEN mapping the selection THEN gets them in order with their values`() {
        // Given
        val state = selection(
            customColors = listOf(
                customColor,
                HighlightColor.Custom(
                    hue = 10,
                    saturation = 80,
                    lightness = 50,
                ),
            ),
        )

        // When
        val customColors = mapper.mapSelection(state).customColors

        // Then
        assertEquals(
            listOf(
                HighlightColorState(
                    key = "c:200:60",
                    hue = 200,
                    saturation = 80,
                    lightness = 60,
                ),
                HighlightColorState(
                    key = "c:10:50",
                    hue = 10,
                    saturation = 80,
                    lightness = 50,
                ),
            ),
            customColors,
        )
    }

    @Test
    fun `GIVEN verses of one color and verses that differ WHEN mapping the selection THEN only the first have a key`() {
        // Given
        val states = listOf(
            HighlightColor.Preset(PresetHighlightColor.GREEN),
            customColor,
            null,
        ).map { activeColor -> selection(activeColor = activeColor) }

        // When
        val keys = states.map { state -> mapper.mapSelection(state).activeColorKey }

        // Then
        assertEquals(listOf("green", "c:200:60", null), keys)
    }

    @Test
    fun `GIVEN a saved selection and one that is not WHEN mapping the selection THEN only the first is saved`() {
        // Given
        val states = listOf(true, false).map { isSaved -> selection(isSelectionSaved = isSaved) }

        // When
        val saved = states.map { state -> mapper.mapSelection(state).isSaved }

        // Then
        assertEquals(listOf(true, false), saved)
    }

    @Test
    fun `GIVEN a selection with a note and one without WHEN mapping the selection THEN only the first has a note`() {
        // Given
        val states = listOf(
            SelectionNoteUiModel(
                noteId = "note-1",
                verseNumbers = listOf(4),
            ),
            null,
        ).map { note -> selection(note = note) }

        // When
        val hasNotes = states.map { state -> mapper.mapSelection(state).hasNote }

        // Then
        assertEquals(listOf(true, false), hasNotes)
    }

    @Test
    fun `GIVEN a phrase and whole verses WHEN mapping the selection THEN only the phrase has a quote`() {
        // Given
        val states = listOf("A phrase", null).map { quote -> selection(phraseQuote = quote) }

        // When
        val quotes = states.map { state -> mapper.mapSelection(state).phraseQuote }

        // Then
        assertEquals(listOf("A phrase", null), quotes)
    }

    @Test
    fun `GIVEN every selection event WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val selectionEvents = listOf(
            VerseSelectionEvent.Close,
            VerseSelectionEvent.SelectWholeVerses,
            VerseSelectionEvent.Highlight(colorKey = "yellow"),
            VerseSelectionEvent.Highlight(colorKey = "c:200:60"),
            VerseSelectionEvent.OpenLockedColor,
            VerseSelectionEvent.OpenPicker,
            VerseSelectionEvent.ChangeColor(
                hue = 200,
                saturation = 70,
                lightness = 50,
            ),
            VerseSelectionEvent.ChangeCode(code = "#3A7BD5"),
            VerseSelectionEvent.ApplyColor,
            VerseSelectionEvent.CancelPicker,
            VerseSelectionEvent.RemoveColor(colorKey = "c:200:60"),
            VerseSelectionEvent.ToggleSaved,
            VerseSelectionEvent.OpenNote,
            VerseSelectionEvent.Share,
            VerseSelectionEvent.Copy,
        )

        // When
        val events = selectionEvents.map(mapper::mapSelectionEventOrNull)

        // Then
        assertEquals(
            listOf<VerseSelectionUiEvent?>(
                VerseSelectionUiEvent.OnClearSelectionClick,
                VerseSelectionUiEvent.OnWholeVersesClick,
                VerseSelectionUiEvent.OnHighlightColorClick(HighlightColor.Preset(PresetHighlightColor.YELLOW)),
                VerseSelectionUiEvent.OnHighlightColorClick(customColor),
                VerseSelectionUiEvent.OnLockedColorClick,
                VerseSelectionUiEvent.OnCustomColorPickerOpen,
                VerseSelectionUiEvent.OnCustomColorChange(
                    hue = 200,
                    saturation = 70,
                    lightness = 50,
                ),
                VerseSelectionUiEvent.OnCustomColorCodeChange("#3A7BD5"),
                VerseSelectionUiEvent.OnCustomColorApplyClick,
                VerseSelectionUiEvent.OnCustomColorCancelClick,
                VerseSelectionUiEvent.OnCustomColorLongClick(customColor),
                VerseSelectionUiEvent.OnToggleSavedClick,
                VerseSelectionUiEvent.OnNoteClick,
                VerseSelectionUiEvent.OnShareClick,
                VerseSelectionUiEvent.OnCopyClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN color keys the app does not know WHEN highlighting THEN there is no event`() {
        // Given
        val keys = listOf("", "blue", "c:200", "c:red:60")

        // When
        val events = keys.mapNotNull { key ->
            mapper.mapSelectionEventOrNull(VerseSelectionEvent.Highlight(colorKey = key))
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN the keys of presets and of no color WHEN removing them THEN there is no event`() {
        // Given
        val keys = PresetHighlightColor.entries.map(PresetHighlightColor::key) + listOf("", "blue", "c:200", "c:red:60")

        // When
        val events = keys.mapNotNull { key ->
            mapper.mapSelectionEventOrNull(VerseSelectionEvent.RemoveColor(colorKey = key))
        }

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN every event of deleting a color WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val deleteEvents = listOf(
            DeleteColorEvent.Delete(keepsHighlights = true),
            DeleteColorEvent.Delete(keepsHighlights = false),
            DeleteColorEvent.Cancel,
        )

        // When
        val events = deleteEvents.map(mapper::mapDeleteColorEvent)

        // Then
        assertEquals(
            listOf(
                DeleteHighlightColorUiEvent.OnConfirmClick(shouldKeepHighlights = true),
                DeleteHighlightColorUiEvent.OnConfirmClick(shouldKeepHighlights = false),
                DeleteHighlightColorUiEvent.OnCancelClick,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN colors deleted with and without their highlights WHEN mapping THEN says which kept them`() {
        // Given
        val uiActions = listOf(true, false).map(DeleteHighlightColorUiAction::NotifyDeletion)

        // When
        val actions = uiActions.map(mapper::mapDeleteColorAction)

        // Then
        assertEquals(
            listOf<DeleteColorAction>(
                DeleteColorAction.Deleted(keptHighlights = true),
                DeleteColorAction.Deleted(keptHighlights = false),
            ),
            actions,
        )
    }

    @Test
    fun `GIVEN every selection action WHEN mapping THEN only the copy crosses with its text`() {
        // Given
        val uiActions = listOf(
            VerseSelectionUiAction.CopyToClipboard(text = "A verse"),
            VerseSelectionUiAction.NotifyCopied,
        )

        // When
        val actions = uiActions.map(mapper::mapSelectionActionOrNull)

        // Then
        assertEquals(listOf(VerseSelectionAction.Copy(text = "A verse"), null), actions)
    }

    @Test
    fun `GIVEN a note WHEN mapping it THEN has its passage and its text`() {
        // Given
        val state = note(verseNumbers = listOf(1, 2, 3, 5))

        // When
        val note = mapper.mapNote(state)

        // Then
        assertEquals(
            VerseNoteState(
                bookId = "GEN",
                chapterNumber = 2,
                verseNumbers = "1-3, 5",
                quote = "A quote",
                isPhraseQuote = false,
                text = "A note",
                isSaveEnabled = false,
                isExisting = false,
                isConfirmingDelete = false,
            ),
            note,
        )
    }

    @Test
    fun `GIVEN a note with one flag on at a time WHEN mapping it THEN only that flag is set`() {
        // Given
        val states = listOf(
            note(isPhraseQuote = true),
            note(isSaveEnabled = true),
            note(isExisting = true),
            note(isDeleteConfirmationVisible = true),
        )

        // When
        val flags = states.map(mapper::mapNote).map { note ->
            listOf(note.isPhraseQuote, note.isSaveEnabled, note.isExisting, note.isConfirmingDelete)
        }

        // Then
        assertEquals(
            listOf(
                listOf(true, false, false, false),
                listOf(false, true, false, false),
                listOf(false, false, true, false),
                listOf(false, false, false, true),
            ),
            flags,
        )
    }

    @Test
    fun `GIVEN every note event WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val noteEvents = listOf(
            VerseNoteEvent.ChangeText(text = "A note"),
            VerseNoteEvent.Save,
            VerseNoteEvent.Delete,
            VerseNoteEvent.ConfirmDelete,
            VerseNoteEvent.CancelDelete,
            VerseNoteEvent.Dismiss,
        )

        // When
        val events = noteEvents.map(mapper::mapNoteEvent)

        // Then
        assertEquals(
            listOf(
                VerseNoteUiEvent.OnTextChange("A note"),
                VerseNoteUiEvent.OnSaveClick,
                VerseNoteUiEvent.OnDeleteClick,
                VerseNoteUiEvent.OnDeleteConfirm,
                VerseNoteUiEvent.OnDeleteCancel,
                VerseNoteUiEvent.OnDismiss,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a passage that loads and one that loaded WHEN mapping the share THEN only the second is ready`() {
        // Given
        val states = listOf(false, true).map(::share)

        // When
        val shares = states.map(mapper::mapShare)

        // Then
        assertEquals(
            listOf(
                ShareVerseState(
                    reference = "Genesis 2:4",
                    isReady = false,
                ),
                ShareVerseState(
                    reference = "Genesis 2:4",
                    isReady = true,
                ),
            ),
            shares,
        )
    }

    @Test
    fun `GIVEN every share event WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val shareEvents = listOf(
            ShareVerseEvent.ShareText,
            ShareVerseEvent.ShareImage,
            ShareVerseEvent.Dismiss,
        )

        // When
        val events = shareEvents.map(mapper::mapShareEvent)

        // Then
        assertEquals(
            listOf(
                ShareVerseUiEvent.OnShareAsTextClick,
                ShareVerseUiEvent.OnShareAsImageClick,
                ShareVerseUiEvent.OnDismiss,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a passage shared as text WHEN mapping the action THEN crosses with its reference and version`() {
        // Given
        val uiAction = ShareVerseUiAction.ShareText(content = shareContent)

        // When
        val action = mapper.mapShareActionOrNull(uiAction)

        // Then
        assertEquals(ShareVerseAction.ShareText(text = "Genesis 2:4 NVI\nA verse"), action)
    }

    @Test
    fun `GIVEN the actions of the image composer WHEN mapping them THEN none crosses`() {
        // Given
        val uiActions = listOf(
            ShareVerseUiAction.ShareImage(
                content = shareContent,
                imageBytes = byteArrayOf(1),
            ),
            ShareVerseUiAction.SaveImage(
                imageBytes = byteArrayOf(1),
                fileName = "verse.png",
            ),
            ShareVerseUiAction.LaunchPhotoPicker,
            ShareVerseUiAction.NotifyPhotoLoadFailed,
        )

        // When
        val actions = uiActions.mapNotNull(mapper::mapShareActionOrNull)

        // Then
        assertEquals(emptyList(), actions)
    }

    private fun selection(
        verseNumbers: List<Int> = listOf(4),
        phraseQuote: String? = null,
        customColors: List<HighlightColor.Custom> = emptyList(),
        activeColor: HighlightColor? = null,
        isSelectionSaved: Boolean = false,
        note: SelectionNoteUiModel? = null,
        customColorPicker: CustomColorUiModel? = null,
        isProUser: Boolean = false,
    ): VerseSelectionUiState = VerseSelectionUiState(
        chapter = ChapterRef(
            bibleVersionId = "NVI",
            bookId = BookId.GEN,
            chapterNumber = 2,
        ),
        verseNumbers = verseNumbers,
        phraseQuote = phraseQuote,
        customColors = customColors,
        activeColor = activeColor,
        isSelectionSaved = isSelectionSaved,
        note = note,
        customColorPicker = customColorPicker,
        isProUser = isProUser,
    )

    private fun picker(
        code: String,
        codeError: CustomColorCodeError?,
        isApplyEnabled: Boolean,
    ): CustomColorUiModel = CustomColorUiModel(
        hue = 265,
        saturation = 70,
        lightness = 62,
        code = code,
        codeError = codeError,
        isApplyEnabled = isApplyEnabled,
        input = CustomColorInput.CODE,
    )

    private fun note(
        verseNumbers: List<Int> = listOf(4),
        isPhraseQuote: Boolean = false,
        isSaveEnabled: Boolean = false,
        isExisting: Boolean = false,
        isDeleteConfirmationVisible: Boolean = false,
    ): VerseNoteUiState = VerseNoteUiState(
        bookId = BookId.GEN,
        chapterNumber = 2,
        verseNumbers = verseNumbers,
        quote = "A quote",
        isPhraseQuote = isPhraseQuote,
        text = "A note",
        inputMode = VerseNoteInputMode.TEXT,
        noteDrawing = null,
        drawingStatus = NoteDrawingStatus.NONE,
        isDrawingEditable = true,
        isDrawingTooLarge = false,
        isSaveEnabled = isSaveEnabled,
        isExisting = isExisting,
        isDeleteConfirmationVisible = isDeleteConfirmationVisible,
        isClearDrawingConfirmationVisible = false,
    )

    private fun share(isReady: Boolean): ShareVerseUiState = ShareVerseUiState(
        quote = "A verse",
        reference = "Genesis 2:4",
        versionAbbreviation = "NVI",
        shareText = "Genesis 2:4 NVI\nA verse",
        background = ShareCardBackgroundUiModel.Preset(ShareCardBackground.VIOLET),
        customColor = ShareCardCustomColor(
            hue = 200,
            lightness = 50,
        ),
        isColorPickerOpen = false,
        font = ShareCardFont.LORA,
        isWatermarkShown = true,
        streakDays = 0,
        isStreakShown = false,
        isProUser = false,
        isReady = isReady,
    )
}
