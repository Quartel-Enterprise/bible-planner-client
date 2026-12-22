package com.quare.bibleplanner.feature.verse.addnote.presentation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.feature.verse.addnote.fake.FakeMarginNoteStore
import com.quare.bibleplanner.feature.verse.addnote.fake.TrackedEvent
import com.quare.bibleplanner.feature.verse.addnote.fake.drawingContent
import com.quare.bibleplanner.feature.verse.addnote.fake.noteDrawing
import com.quare.bibleplanner.feature.verse.addnote.fake.testChapter
import com.quare.bibleplanner.feature.verse.addnote.fake.verseNote
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteInputMode
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class VerseNoteDrawingViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val storedDrawing = noteDrawing(strokeCount = 1)
    private val newDrawing = noteDrawing(strokeCount = 2)
    private val emptyDrawing = noteDrawing(strokeCount = 0)
    private val noDrawing = drawingContent(NoteDrawingStatus.NONE)
    private val storedContent = drawingContent(
        status = NoteDrawingStatus.READY,
        drawing = storedDrawing,
    )
    private lateinit var viewModel: VerseNoteViewModel
    private lateinit var noteStore: FakeMarginNoteStore
    private lateinit var drawingFlow: MutableStateFlow<NoteDrawingContent>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: MutableList<TrackedEvent>
    private val state: VerseNoteUiState
        get() = viewModel.uiState.value

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a passage without a note WHEN opening the editor THEN starts on text with an empty canvas to draw on`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isExisting = false)

            // When
            runCurrent()

            // Then
            assertEquals(VerseNoteInputMode.TEXT, state.inputMode)
            assertNull(state.noteDrawing)
            assertTrue(state.isDrawingEditable)
            assertFalse(state.isSaveEnabled)
        }

    @Test
    fun `GIVEN a note with text and a drawing WHEN opening the editor THEN shows the drawing but starts on text`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(content = storedContent)

            // When
            runCurrent()

            // Then
            assertEquals(VerseNoteInputMode.TEXT, state.inputMode)
            assertEquals(storedDrawing, state.noteDrawing)
            assertEquals(NoteDrawingStatus.READY, state.drawingStatus)
            assertTrue(state.isDrawingEditable)
        }

    @Test
    fun `GIVEN a note with only a drawing WHEN opening the editor THEN starts on handwriting ready to save`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                text = "",
                content = storedContent,
            )

            // When
            runCurrent()

            // Then
            assertEquals(VerseNoteInputMode.HANDWRITING, state.inputMode)
            assertTrue(state.isSaveEnabled)
        }

    @Test
    fun `GIVEN the user already picked text WHEN the drawing of a note without text arrives THEN stays on text`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(text = "")
            viewModel.onEvent(VerseNoteUiEvent.OnInputModeClick(VerseNoteInputMode.TEXT))

            // When
            drawingFlow.value = storedContent
            runCurrent()

            // Then
            assertEquals(VerseNoteInputMode.TEXT, state.inputMode)
            assertEquals(storedDrawing, state.noteDrawing)
        }

    @Test
    fun `GIVEN the editor on text WHEN picking by hand THEN shows the handwriting side`() = viewModelStore.runTest {
        // Given
        prepareScenario(isExisting = false)

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnInputModeClick(VerseNoteInputMode.HANDWRITING))

        // Then
        assertEquals(VerseNoteInputMode.HANDWRITING, state.inputMode)
        assertEquals(
            expected = listOf(
                TrackedEvent(
                    name = "verse_note_mode_changed",
                    params = mapOf("mode" to "handwriting"),
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a drawing still to download WHEN it arrives THEN shows it and allows drawing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(content = drawingContent(NoteDrawingStatus.NOT_DOWNLOADED))

            // When
            drawingFlow.value = storedContent
            runCurrent()

            // Then
            assertEquals(storedDrawing, state.noteDrawing)
            assertTrue(state.isDrawingEditable)
        }

    @Test
    fun `GIVEN a drawing not downloaded WHEN drawing over it THEN ignores the strokes`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            text = "",
            content = drawingContent(NoteDrawingStatus.NOT_DOWNLOADED),
        )

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))

        // Then
        assertFalse(state.isDrawingEditable)
        assertNull(state.noteDrawing)
        assertEquals(NoteDrawingStatus.NOT_DOWNLOADED, state.drawingStatus)
    }

    @Test
    fun `GIVEN a drawing not downloaded and ignored strokes WHEN saving THEN is allowed and keeps the drawing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                text = "",
                content = drawingContent(NoteDrawingStatus.NOT_DOWNLOADED),
            )
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))
            val isSaveEnabled = state.isSaveEnabled

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            runCurrent()

            // Then
            assertTrue(isSaveEnabled)
            assertEquals(NoteDrawingEdit.Keep, savedEdit())
            assertEquals(true, savedEventParams()["has_drawing"])
        }

    @Test
    fun `GIVEN a drawing from a newer app WHEN drawing over it THEN ignores the strokes`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            text = "",
            content = drawingContent(NoteDrawingStatus.UNSUPPORTED),
        )

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))

        // Then
        assertFalse(state.isDrawingEditable)
        assertNull(state.noteDrawing)
        assertEquals(NoteDrawingStatus.UNSUPPORTED, state.drawingStatus)
    }

    @Test
    fun `GIVEN a drawing from a newer app and ignored strokes WHEN saving THEN is allowed and keeps the drawing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                text = "",
                content = drawingContent(NoteDrawingStatus.UNSUPPORTED),
            )
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))
            val isSaveEnabled = state.isSaveEnabled

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            runCurrent()

            // Then
            assertTrue(isSaveEnabled)
            assertEquals(NoteDrawingEdit.Keep, savedEdit())
            assertEquals(true, savedEventParams()["has_drawing"])
        }

    @Test
    fun `GIVEN a drawing WHEN every stroke is erased THEN shows no drawing and disables saving`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isExisting = false)
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))
            val isSaveEnabledWithDrawing = state.isSaveEnabled

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(emptyDrawing))

            // Then
            assertTrue(isSaveEnabledWithDrawing)
            assertNull(state.noteDrawing)
            assertEquals(NoteDrawingStatus.NONE, state.drawingStatus)
            assertFalse(state.isSaveEnabled)
        }

    @Test
    fun `GIVEN a stored drawing WHEN the user draws THEN shows the new drawing in its place`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(content = storedContent)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))

            // Then
            assertEquals(newDrawing, state.noteDrawing)
            assertEquals(NoteDrawingStatus.READY, state.drawingStatus)
        }

    @Test
    fun `GIVEN strokes already drawn WHEN another drawing arrives THEN keeps what the user drew`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))

            // When
            drawingFlow.value = storedContent
            runCurrent()

            // Then
            assertEquals(newDrawing, state.noteDrawing)
        }

    @Test
    fun `GIVEN an empty canvas WHEN tapping clear THEN neither asks nor tracks`() = viewModelStore.runTest {
        // Given
        prepareScenario(isExisting = false)

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)

        // Then
        assertFalse(state.isClearDrawingConfirmationVisible)
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN a drawing nobody could see WHEN clearing THEN neither asks nor erases it`() = viewModelStore.runTest {
        listOf(NoteDrawingStatus.UNSUPPORTED, NoteDrawingStatus.NOT_DOWNLOADED).forEach { status ->
            // Given
            prepareScenario(content = drawingContent(status))

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)
            viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingConfirm)

            // Then
            assertEquals(status, state.drawingStatus)
            assertFalse(state.isClearDrawingConfirmationVisible)
            assertFalse(state.isDrawingEditable)
        }
    }

    @Test
    fun `GIVEN a drawing WHEN tapping clear THEN asks first and keeps it`() = viewModelStore.runTest {
        // Given
        prepareScenario(content = storedContent)

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)

        // Then
        assertTrue(state.isClearDrawingConfirmationVisible)
        assertEquals(storedDrawing, state.noteDrawing)
        assertEquals(listOf("verse_note_clear_opened"), trackedEvents.map { it.name })
    }

    @Test
    fun `GIVEN the clear confirmation WHEN confirming THEN empties the canvas without saving`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(content = storedContent)
            viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingConfirm)
            runCurrent()

            // Then
            assertFalse(state.isClearDrawingConfirmationVisible)
            assertNull(state.noteDrawing)
            assertEquals(NoteDrawingStatus.NONE, state.drawingStatus)
            assertTrue(noteStore.requests.isEmpty())
        }

    @Test
    fun `GIVEN the clear confirmation WHEN confirming twice THEN tracks one clear`() = viewModelStore.runTest {
        // Given
        prepareScenario(content = storedContent)
        viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)

        // When
        repeat(2) { viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingConfirm) }
        runCurrent()

        // Then
        assertEquals(1, trackedEvents.count { it.name == "verse_note_clear_confirmed" })
    }

    @Test
    fun `GIVEN the clear confirmation WHEN cancelling THEN keeps the drawing`() = viewModelStore.runTest {
        // Given
        prepareScenario(content = storedContent)
        viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingCancel)

        // Then
        assertFalse(state.isClearDrawingConfirmationVisible)
        assertEquals(storedDrawing, state.noteDrawing)
    }

    @Test
    fun `GIVEN an untouched drawing WHEN saving THEN keeps it and tracks that the note has one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(content = storedContent)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            runCurrent()

            // Then
            assertEquals(NoteDrawingEdit.Keep, savedEdit())
            assertEquals(true, savedEventParams()["has_drawing"])
        }

    @Test
    fun `GIVEN a new drawing WHEN saving THEN sends it and leaves`() = viewModelStore.runTest {
        // Given
        prepareScenario(isExisting = false)
        viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
        runCurrent()

        // Then
        assertEquals(NoteDrawingEdit.Replace(newDrawing), savedEdit())
        assertEquals(
            expected = mapOf(
                "note_length" to 0,
                "verse_count" to 2,
                "is_existing" to false,
                "has_drawing" to true,
            ),
            actual = savedEventParams(),
        )
        assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
    }

    @Test
    fun `GIVEN a cleared drawing WHEN saving THEN clears it and tracks that the note has none`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(content = storedContent)
            viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingClick)
            viewModel.onEvent(VerseNoteUiEvent.OnClearDrawingConfirm)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            runCurrent()

            // Then
            assertEquals(NoteDrawingEdit.Clear, savedEdit())
            assertEquals(false, savedEventParams()["has_drawing"])
        }

    @Test
    fun `GIVEN a drawing over the limit WHEN saving THEN stays open with the drawing and says so`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isExisting = false)
            noteStore.saveResult = SaveVerseNoteResult.DRAWING_TOO_LARGE
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            runCurrent()

            // Then
            assertTrue(state.isDrawingTooLarge)
            assertEquals(newDrawing, state.noteDrawing)
            assertTrue(commands.isEmpty())
            assertEquals(listOf("verse_note_drawing_too_large"), trackedEvents.map { it.name })
        }

    @Test
    fun `GIVEN a drawing refused for its size WHEN it changes THEN stops saying it is too large`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isExisting = false)
            refuseDrawingForItsSize()

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(storedDrawing))

            // Then
            assertFalse(state.isDrawingTooLarge)
        }

    @Test
    fun `GIVEN a drawing refused for its size WHEN saving a smaller one THEN writes it and leaves`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(isExisting = false)
            refuseDrawingForItsSize()
            viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(storedDrawing))
            noteStore.saveResult = SaveVerseNoteResult.SAVED

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            runCurrent()

            // Then
            assertEquals(NoteDrawingEdit.Replace(storedDrawing), noteStore.requests.last().drawingEdit)
            assertEquals(listOf<NavigationCommand>(NavigationCommand.NavigateBack), commands)
        }

    private fun TestScope.refuseDrawingForItsSize() {
        noteStore.saveResult = SaveVerseNoteResult.DRAWING_TOO_LARGE
        viewModel.onEvent(VerseNoteUiEvent.OnDrawingChange(newDrawing))
        viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
        runCurrent()
    }

    private fun savedEdit(): NoteDrawingEdit = noteStore.requests.single().drawingEdit

    private fun savedEventParams(): Map<String, Any> = trackedEvents.single { it.name == "verse_note_saved" }.params

    private fun TestScope.prepareScenario(
        isExisting: Boolean = true,
        text: String = "Texto original",
        content: NoteDrawingContent = noDrawing,
    ) {
        val note = verseNote(text = text).takeIf { isExisting }
        val navigator = Navigator()
        drawingFlow = MutableStateFlow(content)
        trackedEvents = mutableListOf()
        noteStore = FakeMarginNoteStore(
            initialNotes = listOfNotNull(note).map { existingNote ->
                MarginNote(
                    verseNote = existingNote,
                    drawingContent = content,
                )
            },
        )
        viewModel = viewModelStore.create(VerseNoteViewModel::class) {
            VerseNoteViewModel(
                getVerseNote = noteStore,
                saveVerseNote = noteStore,
                deleteVerseNote = { error("unused") },
                getVersesShareContent = { _, _, _ -> null },
                observeNoteDrawing = { drawingFlow },
                navigator = navigator,
                route = VerseNoteNavRoute(
                    bibleVersionId = testChapter.bibleVersionId,
                    bookId = testChapter.bookId.name,
                    chapterNumber = testChapter.chapterNumber,
                    verseNumbers = listOf(1, 2),
                    noteId = note?.id,
                    phraseQuote = null,
                ),
                trackEvent = { name, params ->
                    trackedEvents += TrackedEvent(
                        name = name,
                        params = params,
                    )
                },
            )
        }
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
    }
}
