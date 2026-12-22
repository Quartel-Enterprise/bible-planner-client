package com.quare.bibleplanner.feature.verse.addnote.presentation

import com.quare.bibleplanner.core.books.domain.model.VersesShareContentModel
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.feature.verse.addnote.fake.drawingContent
import com.quare.bibleplanner.feature.verse.addnote.fake.testChapter
import com.quare.bibleplanner.feature.verse.addnote.fake.verseNote
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.VerseNoteUiEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class VerseNoteViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val verseNumbers = listOf(1, 2)
    private lateinit var viewModel: VerseNoteViewModel
    private val navigator = Navigator()
    private lateinit var commands: List<NavigationCommand>
    private lateinit var savedNotes: MutableList<Pair<String?, String>>
    private lateinit var deletedNoteIds: MutableList<String>
    private lateinit var trackedEvents: MutableList<String>

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a passage without a note WHEN opening the editor THEN starts empty`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = "",
            actual = viewModel.uiState.value.text,
        )
        assertFalse(viewModel.uiState.value.isSaveEnabled)
        assertFalse(viewModel.uiState.value.isExisting)
    }

    @Test
    fun `GIVEN an existing note WHEN opening the editor THEN loads its text`() = runTest(testDispatcher) {
        // Given
        prepareScenario(existingNote = verseNote())

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = "Texto original",
            actual = viewModel.uiState.value.text,
        )
        assertTrue(viewModel.uiState.value.isSaveEnabled)
    }

    @Test
    fun `GIVEN a passage WHEN opening the editor THEN shows the passage text as the quote`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertEquals(
            expected = "1 Primeiro 2 Segundo",
            actual = viewModel.uiState.value.quote,
        )
    }

    @Test
    fun `GIVEN a passage WHEN opening the editor THEN its quote is not a phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        runCurrent()

        // Then
        assertFalse(viewModel.uiState.value.isPhraseQuote)
    }

    @Test
    fun `GIVEN a selected phrase WHEN opening the editor THEN quotes the phrase over its verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(phraseQuote = "Primeiro")

            // When
            runCurrent()

            // Then
            val state = viewModel.uiState.value
            assertEquals(
                expected = "Primeiro",
                actual = state.quote,
            )
            assertTrue(state.isPhraseQuote)
            assertEquals(
                expected = verseNumbers,
                actual = state.verseNumbers,
            )
        }

    @Test
    fun `GIVEN a typed text WHEN saving THEN writes the note and leaves`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(VerseNoteUiEvent.OnTextChange("Minha reflexao"))

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
        runCurrent()

        // Then
        val (savedNoteId, savedText) = savedNotes.single()
        assertNull(savedNoteId)
        assertEquals(
            expected = "Minha reflexao",
            actual = savedText,
        )
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = commands,
        )
        assertTrue(trackedEvents.contains("verse_note_saved"))
    }

    @Test
    fun `GIVEN the editor WHEN dismissing it THEN leaves without writing anything`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnDismiss)
        runCurrent()

        // Then
        assertTrue(savedNotes.isEmpty())
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN an existing note WHEN tapping delete THEN asks before deleting it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(existingNote = verseNote())

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnDeleteClick)
        runCurrent()

        // Then
        assertTrue(viewModel.uiState.value.isDeleteConfirmationVisible)
        assertTrue(deletedNoteIds.isEmpty())
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN the delete confirmation WHEN confirming THEN removes the note tracks it and leaves`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(existingNote = verseNote())
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteClick)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteConfirm)
            runCurrent()

            // Then
            assertEquals(
                expected = listOf("note-1"),
                actual = deletedNoteIds,
            )
            assertTrue(savedNotes.isEmpty())
            assertTrue(trackedEvents.contains("verse_note_deleted"))
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the delete confirmation WHEN cancelling THEN keeps the note and the editor open`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(existingNote = verseNote())
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteClick)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteCancel)
            runCurrent()

            // Then
            assertFalse(viewModel.uiState.value.isDeleteConfirmationVisible)
            assertTrue(deletedNoteIds.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN an existing note WHEN opening the editor THEN offers editing and deleting it`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(existingNote = verseNote())

            // When
            runCurrent()

            // Then
            assertTrue(viewModel.uiState.value.isExisting)
        }

    @Test
    fun `GIVEN a save in flight WHEN tapping save again THEN writes the note once and leaves once`() =
        runTest(testDispatcher) {
            // Given
            val pendingWrite = CompletableDeferred<Unit>()
            prepareScenario(pendingWrite = pendingWrite)
            viewModel.onEvent(VerseNoteUiEvent.OnTextChange("Minha reflexao"))
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)
            pendingWrite.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = savedNotes.size,
            )
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN a delete in flight WHEN confirming again THEN removes the note once and leaves once`() =
        runTest(testDispatcher) {
            // Given
            val pendingWrite = CompletableDeferred<Unit>()
            prepareScenario(
                existingNote = verseNote(),
                pendingWrite = pendingWrite,
            )
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteClick)
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteConfirm)

            // When
            viewModel.onEvent(VerseNoteUiEvent.OnDeleteConfirm)
            pendingWrite.complete(Unit)
            runCurrent()

            // Then
            assertEquals(
                expected = 1,
                actual = deletedNoteIds.size,
            )
            assertEquals(
                expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN a save in flight WHEN dismissing the editor THEN leaves only once`() = runTest(testDispatcher) {
        // Given
        val pendingWrite = CompletableDeferred<Unit>()
        prepareScenario(pendingWrite = pendingWrite)
        viewModel.onEvent(VerseNoteUiEvent.OnTextChange("Minha reflexao"))
        viewModel.onEvent(VerseNoteUiEvent.OnSaveClick)

        // When
        viewModel.onEvent(VerseNoteUiEvent.OnDismiss)
        pendingWrite.complete(Unit)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = commands,
        )
    }

    @Test
    fun `GIVEN a note still loading WHEN the user types first THEN keeps the typed text once it loads`() =
        runTest(testDispatcher) {
            // Given
            val pendingNote = CompletableDeferred<VerseNote?>()
            prepareScenario(
                existingNote = verseNote(),
                pendingNote = pendingNote,
            )
            viewModel.onEvent(VerseNoteUiEvent.OnTextChange("Digitado antes"))

            // When
            pendingNote.complete(verseNote())
            runCurrent()

            // Then
            assertEquals(
                expected = "Digitado antes",
                actual = viewModel.uiState.value.text,
            )
            assertTrue(viewModel.uiState.value.isSaveEnabled)
        }

    private fun TestScope.prepareScenario(
        existingNote: VerseNote? = null,
        pendingWrite: CompletableDeferred<Unit>? = null,
        pendingNote: CompletableDeferred<VerseNote?>? = null,
        phraseQuote: String? = null,
    ) {
        savedNotes = mutableListOf()
        deletedNoteIds = mutableListOf()
        trackedEvents = mutableListOf()
        viewModel = VerseNoteViewModel(
            route = VerseNoteNavRoute(
                bibleVersionId = testChapter.bibleVersionId,
                bookId = testChapter.bookId.name,
                chapterNumber = testChapter.chapterNumber,
                verseNumbers = verseNumbers,
                noteId = existingNote?.id,
                phraseQuote = phraseQuote,
            ),
            getVerseNote = { pendingNote?.await() ?: existingNote },
            saveVerseNote = { noteId, _, _, text, _ ->
                savedNotes += noteId to text
                pendingWrite?.await()
                SaveVerseNoteResult.SAVED
            },
            observeNoteDrawing = {
                flowOf(drawingContent(NoteDrawingStatus.NONE))
            },
            deleteVerseNote = { noteId ->
                deletedNoteIds += noteId
                pendingWrite?.await()
            },
            getVersesShareContent = { _, _, _ ->
                VersesShareContentModel(
                    text = "1 Primeiro 2 Segundo",
                    reference = "Gênesis 3:1-2",
                    versionAbbreviation = "ARC",
                )
            },
            navigator = navigator,
            trackEvent = { name, _ -> trackedEvents += name },
        )
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
    }
}
