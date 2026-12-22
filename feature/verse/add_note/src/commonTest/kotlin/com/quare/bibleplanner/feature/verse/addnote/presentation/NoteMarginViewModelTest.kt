package com.quare.bibleplanner.feature.verse.addnote.presentation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.presentation.testing.ViewModelTestStore
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.verseannotations.domain.model.MarginNote
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingEdit
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.core.verseannotations.domain.model.SaveVerseNoteResult
import com.quare.bibleplanner.feature.verse.addnote.fake.FakeMarginNoteStore
import com.quare.bibleplanner.feature.verse.addnote.fake.SaveNoteRequest
import com.quare.bibleplanner.feature.verse.addnote.fake.TrackedEvent
import com.quare.bibleplanner.feature.verse.addnote.fake.drawingContent
import com.quare.bibleplanner.feature.verse.addnote.fake.drawnMarginNote
import com.quare.bibleplanner.feature.verse.addnote.fake.noteDrawing
import com.quare.bibleplanner.feature.verse.addnote.fake.testChapter
import com.quare.bibleplanner.feature.verse.addnote.fake.typedMarginNote
import com.quare.bibleplanner.feature.verse.addnote.fake.verseNote
import com.quare.bibleplanner.feature.verse.addnote.presentation.mapper.NoteMarginUiStateMapper
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.MarginNoteUiModel
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiAction
import com.quare.bibleplanner.feature.verse.addnote.presentation.model.NoteMarginUiEvent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
internal class NoteMarginViewModelTest {
    private val saveDelay = 1.seconds
    private val strokeInterval = 300.milliseconds
    private val testDispatcher = UnconfinedTestDispatcher()
    private val viewModelStore = ViewModelTestStore(testDispatcher)
    private val firstDrawing = noteDrawing(strokeCount = 1)
    private val secondDrawing = noteDrawing(strokeCount = 2)
    private val thirdDrawing = noteDrawing(strokeCount = 3)
    private val emptyDrawing = noteDrawing(strokeCount = 0)
    private lateinit var viewModel: NoteMarginViewModel
    private lateinit var noteStore: FakeMarginNoteStore
    private lateinit var actions: List<NoteMarginUiAction>
    private lateinit var commands: List<NavigationCommand>
    private lateinit var trackedEvents: MutableList<TrackedEvent>
    private val marginNotes: List<MarginNoteUiModel>
        get() = viewModel.uiState.value.marginNotes

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN typed and drawn notes WHEN opening the chapter THEN lists them by their first verse`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                notes = listOf(
                    drawnMarginNote(
                        drawing = firstDrawing,
                        id = "late",
                        verseNumbers = listOf(9, 7),
                        text = "",
                    ),
                    typedMarginNote(
                        id = "early",
                        verseNumbers = listOf(2),
                    ),
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(
                    MarginNoteUiModel(
                        noteId = "early",
                        verseNumbers = listOf(2),
                        typedText = "Texto original",
                        noteDrawing = null,
                        drawingStatus = NoteDrawingStatus.NONE,
                        isDrawingEditable = true,
                        isDrawingTooLarge = false,
                    ),
                    MarginNoteUiModel(
                        noteId = "late",
                        verseNumbers = listOf(7, 9),
                        typedText = "",
                        noteDrawing = firstDrawing,
                        drawingStatus = NoteDrawingStatus.READY,
                        isDrawingEditable = true,
                        isDrawingTooLarge = false,
                    ),
                ),
                actual = marginNotes,
            )
        }

    @Test
    fun `GIVEN notes still being read WHEN they arrive empty THEN only then says they are loaded`() =
        viewModelStore.runTest {
            // Given
            val pendingRead = CompletableDeferred<Unit>()
            prepareScenario(pendingRead = pendingRead)
            runCurrent()
            val isLoadedWhileReading = viewModel.uiState.value.isLoaded

            // When
            pendingRead.complete(Unit)
            runCurrent()

            // Then
            assertFalse(isLoadedWhileReading)
            assertTrue(viewModel.uiState.value.isLoaded)
            assertTrue(marginNotes.isEmpty())
        }

    @Test
    fun `GIVEN a verse without a note WHEN drawing beside it THEN shows it at once and does not save yet`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            draw(firstDrawing)
            advanceTimeBy(saveDelay - 1.milliseconds)

            // Then
            assertEquals(firstDrawing, marginNotes.single().noteDrawing)
            assertEquals(listOf(VERSE_NUMBER), marginNotes.single().verseNumbers)
            assertTrue(noteStore.requests.isEmpty())
        }

    @Test
    fun `GIVEN strokes beside a verse without a note WHEN the pen rests THEN saves a new note with them`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            val shownNoteId = marginNotes.single().noteId

            // When
            restPen()

            // Then
            assertEquals(
                expected = listOf(
                    SaveNoteRequest(
                        noteId = shownNoteId,
                        verseNumbers = listOf(VERSE_NUMBER),
                        text = "",
                        drawingEdit = NoteDrawingEdit.Replace(firstDrawing),
                    ),
                ),
                actual = noteStore.requests,
            )
            assertEquals(
                expected = listOf(
                    marginNoteSaved(
                        isExisting = false,
                        hasDrawing = true,
                    ),
                ),
                actual = trackedEvents,
            )
        }

    @Test
    fun `GIVEN several quick strokes WHEN the pen rests THEN saves once with all of them`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        draw(firstDrawing)
        advanceTimeBy(strokeInterval)
        draw(secondDrawing)
        advanceTimeBy(strokeInterval)
        draw(thirdDrawing)

        // When
        restPen()

        // Then
        assertEquals(NoteDrawingEdit.Replace(thirdDrawing), noteStore.requests.single().drawingEdit)
        assertEquals(1, marginNotes.size)
    }

    @Test
    fun `GIVEN a new note saved but not listed yet WHEN drawing on the verse again THEN goes to the same note`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            restPen()

            // When
            draw(secondDrawing)
            restPen()

            // Then
            assertEquals(1, savedNoteIds().size)
            assertEquals(NoteDrawingEdit.Replace(secondDrawing), noteStore.requests.last().drawingEdit)
            assertEquals(secondDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN a new note already listed WHEN drawing on it again THEN goes to the same note`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            restPen()
            noteStore.publish()

            // When
            draw(
                drawing = secondDrawing,
                noteId = marginNotes.single().noteId,
            )
            restPen()

            // Then
            assertEquals(1, savedNoteIds().size)
            assertEquals(secondDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN a save in flight WHEN drawing more THEN saves the new strokes to the same note afterwards`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            val pendingSave = startPendingSave()

            // When
            draw(secondDrawing)
            restPen()
            pendingSave.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, savedNoteIds().size)
            assertEquals(
                expected = listOf<NoteDrawingEdit>(
                    NoteDrawingEdit.Replace(firstDrawing),
                    NoteDrawingEdit.Replace(secondDrawing),
                ),
                actual = noteStore.requests.map { it.drawingEdit },
            )
        }

    @Test
    fun `GIVEN strokes drawn while an earlier save landed WHEN their own save ends THEN stay shown`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            val pendingSave = startPendingSave()
            draw(secondDrawing)
            pendingSave.complete(Unit)
            noteStore.publish()

            // When
            restPen()

            // Then
            assertEquals(NoteDrawingEdit.Replace(secondDrawing), noteStore.requests.last().drawingEdit)
            assertEquals(secondDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN strokes saved WHEN their note is listed as read back THEN stay the ones drawn`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            restPen()
            val savedNote = assertNotNull(noteStore(savedNoteIds().single()))

            // When
            noteStore.putAndPublish(
                drawnMarginNote(
                    drawing = firstDrawing.copy(),
                    id = savedNote.id,
                    verseNumbers = savedNote.verseNumbers,
                    drawingUpdatedAt = savedNote.updatedAtEpochMillis,
                ),
            )
            runCurrent()

            // Then
            assertSame(firstDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN two verses without notes WHEN drawing beside both THEN saves one note for each`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()

            // When
            draw(firstDrawing)
            draw(
                drawing = secondDrawing,
                verseNumber = OTHER_VERSE_NUMBER,
            )
            restPen()

            // Then
            val (firstRequest, secondRequest) = noteStore.requests
            assertNotEquals(firstRequest.noteId, secondRequest.noteId)
            assertEquals(listOf(VERSE_NUMBER), firstRequest.verseNumbers)
            assertEquals(listOf(OTHER_VERSE_NUMBER), secondRequest.verseNumbers)
        }

    @Test
    fun `GIVEN a typed note over two verses WHEN drawing on it THEN keeps its text and verses`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(notes = listOf(typedMarginNote()))

            // When
            draw(
                drawing = firstDrawing,
                noteId = EXISTING_NOTE_ID,
            )
            restPen()

            // Then
            assertEquals(
                expected = listOf(
                    SaveNoteRequest(
                        noteId = EXISTING_NOTE_ID,
                        verseNumbers = listOf(1, 2),
                        text = "Texto original",
                        drawingEdit = NoteDrawingEdit.Replace(firstDrawing),
                    ),
                ),
                actual = noteStore.requests,
            )
            assertEquals("Texto original", marginNotes.single().typedText)
            assertEquals(firstDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN a drawn note WHEN erasing everything THEN clears its drawing`() = viewModelStore.runTest {
        // Given
        prepareScenario(notes = listOf(drawnMarginNote(firstDrawing)))

        // When
        draw(
            drawing = emptyDrawing,
            noteId = EXISTING_NOTE_ID,
        )
        restPen()

        // Then
        assertEquals(NoteDrawingEdit.Clear, noteStore.requests.single().drawingEdit)
        assertNull(marginNotes.single().noteDrawing)
        assertEquals(NoteDrawingStatus.NONE, marginNotes.single().drawingStatus)
        assertEquals(
            expected = listOf(
                marginNoteSaved(
                    isExisting = true,
                    hasDrawing = false,
                ),
            ),
            actual = trackedEvents,
        )
    }

    @Test
    fun `GIVEN a verse without a note WHEN erasing beside it THEN does nothing`() = viewModelStore.runTest {
        // Given
        prepareScenario()

        // When
        draw(emptyDrawing)
        restPen()

        // Then
        assertTrue(marginNotes.isEmpty())
        assertTrue(noteStore.requests.isEmpty())
        assertTrue(trackedEvents.isEmpty())
    }

    @Test
    fun `GIVEN strokes not saved yet beside a verse without a note WHEN erasing them THEN does nothing`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            advanceTimeBy(strokeInterval)

            // When
            draw(emptyDrawing)
            restPen()

            // Then
            assertTrue(marginNotes.isEmpty())
            assertTrue(noteStore.requests.isEmpty())
            assertTrue(trackedEvents.isEmpty())
        }

    @Test
    fun `GIVEN the first save in flight WHEN erasing everything THEN clears the note it wrote`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            val pendingSave = startPendingSave()

            // When
            draw(emptyDrawing)
            restPen()
            pendingSave.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, savedNoteIds().size)
            assertEquals(NoteDrawingEdit.Clear, noteStore.requests.last().drawingEdit)
            assertTrue(marginNotes.isEmpty())
        }

    @Test
    fun `GIVEN the free limit reached WHEN drawing beside a verse without a note THEN discards it and warns`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(maxNotes = 0)

            // When
            draw(firstDrawing)
            restPen()

            // Then
            assertTrue(noteStore.requests.isEmpty())
            assertTrue(marginNotes.isEmpty())
            assertEquals(listOf<NoteMarginUiAction>(NoteMarginUiAction.DiscardStrokes(VERSE_NUMBER)), actions)
            assertEquals(
                expected = listOf(
                    TrackedEvent(
                        name = "verse_notes_limit_reached",
                        params = mapOf(
                            "max_free_notes" to 0,
                            "source" to "reader_margin",
                        ),
                    ),
                ),
                actual = trackedEvents,
            )
            assertEquals(
                expected = listOf<NavigationCommand>(
                    NavigationCommand.Navigate(
                        AddNotesFreeWarningNavRoute(
                            maxFreeNotesAmount = 0,
                            type = AddNotesFreeWarningType.VERSE,
                        ),
                    ),
                ),
                actual = commands,
            )
        }

    @Test
    fun `GIVEN the free limit reached WHEN drawing on an existing note THEN saves it`() = viewModelStore.runTest {
        // Given
        prepareScenario(
            notes = listOf(typedMarginNote()),
            maxNotes = 1,
        )

        // When
        draw(
            drawing = firstDrawing,
            noteId = EXISTING_NOTE_ID,
        )
        restPen()

        // Then
        assertEquals(EXISTING_NOTE_ID, noteStore.requests.single().noteId)
        assertTrue(actions.isEmpty())
        assertTrue(commands.isEmpty())
    }

    @Test
    fun `GIVEN room for one more note WHEN drawing beside two verses at once THEN saves only the first`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(maxNotes = 1)
            val pendingSave = startPendingSave()

            // When
            draw(
                drawing = secondDrawing,
                verseNumber = OTHER_VERSE_NUMBER,
            )
            restPen()
            pendingSave.complete(Unit)
            runCurrent()

            // Then
            assertEquals(listOf(VERSE_NUMBER), noteStore.requests.single().verseNumbers)
            assertEquals(
                expected = listOf<NoteMarginUiAction>(NoteMarginUiAction.DiscardStrokes(OTHER_VERSE_NUMBER)),
                actual = actions,
            )
        }

    @Test
    fun `GIVEN strokes not saved yet WHEN leaving the chapter THEN still saves them`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        draw(firstDrawing)

        // When
        viewModelStore.clear()
        runCurrent()

        // Then
        assertEquals(NoteDrawingEdit.Replace(firstDrawing), noteStore.requests.single().drawingEdit)
    }

    @Test
    fun `GIVEN a save that failed WHEN drawing again THEN keeps the strokes and saves them`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        noteStore.saveFailure = IllegalStateException("No space left on device")
        draw(firstDrawing)
        restPen()
        noteStore.saveFailure = null

        // When
        draw(secondDrawing)
        restPen()

        // Then
        assertEquals(
            expected = listOf(firstDrawing, secondDrawing).map(NoteDrawingEdit::Replace),
            actual = noteStore.requests.map { it.drawingEdit },
        )
    }

    @Test
    fun `GIVEN the free limit reached and strokes not saved yet WHEN leaving the chapter THEN does not warn`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(maxNotes = 0)
            draw(firstDrawing)

            // When
            viewModelStore.clear()
            runCurrent()

            // Then
            assertTrue(noteStore.requests.isEmpty())
            assertTrue(commands.isEmpty())
        }

    @Test
    fun `GIVEN a note with no verses WHEN opening the chapter THEN leaves it out`() = viewModelStore.runTest {
        // Given
        val note = unreadableNote(NoteDrawingStatus.NONE)
        prepareScenario(notes = listOf(note.copy(verseNote = note.verseNote.copy(verseNumbers = emptyList()))))

        // When
        runCurrent()

        // Then
        assertTrue(
            viewModel.uiState.value.marginNotes
                .isEmpty(),
        )
    }

    @Test
    fun `GIVEN strokes already saved WHEN leaving the chapter THEN does not save them again`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            restPen()

            // When
            viewModelStore.clear()
            runCurrent()

            // Then
            assertEquals(1, noteStore.requests.size)
        }

    @Test
    fun `GIVEN a save in flight WHEN leaving the chapter THEN lets it finish without a second one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            val pendingSave = startPendingSave()

            // When
            viewModelStore.clear()
            pendingSave.complete(Unit)
            runCurrent()

            // Then
            assertEquals(1, noteStore.requests.size)
            assertEquals(1, noteStore.noteCount)
        }

    @Test
    fun `GIVEN a drawing over the limit WHEN the pen rests THEN flags only that note and keeps its strokes`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                notes = listOf(
                    typedMarginNote(),
                    typedMarginNote(
                        id = "other",
                        verseNumbers = listOf(OTHER_VERSE_NUMBER),
                    ),
                ),
            )
            noteStore.saveResult = SaveVerseNoteResult.DRAWING_TOO_LARGE

            // When
            draw(
                drawing = firstDrawing,
                noteId = EXISTING_NOTE_ID,
            )
            restPen()

            // Then
            assertEquals(listOf(true, false), marginNotes.map { it.isDrawingTooLarge })
            assertEquals(firstDrawing, marginNotes.first().noteDrawing)
            assertEquals(listOf("verse_note_drawing_too_large"), trackedEvents.map { it.name })
        }

    @Test
    fun `GIVEN a drawing refused for its size WHEN drawing a smaller one THEN saves it without the flag`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            noteStore.saveResult = SaveVerseNoteResult.DRAWING_TOO_LARGE
            draw(secondDrawing)
            restPen()
            noteStore.saveResult = SaveVerseNoteResult.SAVED

            // When
            draw(firstDrawing)
            restPen()

            // Then
            assertFalse(marginNotes.single().isDrawingTooLarge)
            assertEquals(NoteDrawingEdit.Replace(firstDrawing), noteStore.requests.last().drawingEdit)
            assertEquals(1, noteStore.noteCount)
        }

    @Test
    fun `GIVEN a drawing not downloaded WHEN drawing over it THEN ignores the strokes`() = viewModelStore.runTest {
        // Given
        prepareScenario(notes = listOf(unreadableNote(NoteDrawingStatus.NOT_DOWNLOADED)))

        // When
        draw(
            drawing = firstDrawing,
            noteId = EXISTING_NOTE_ID,
        )
        restPen()

        // Then
        assertDrawingUntouched(NoteDrawingStatus.NOT_DOWNLOADED)
    }

    @Test
    fun `GIVEN a drawing from a newer app WHEN drawing over it THEN ignores the strokes`() = viewModelStore.runTest {
        // Given
        prepareScenario(notes = listOf(unreadableNote(NoteDrawingStatus.UNSUPPORTED)))

        // When
        draw(
            drawing = firstDrawing,
            noteId = EXISTING_NOTE_ID,
        )
        restPen()

        // Then
        assertDrawingUntouched(NoteDrawingStatus.UNSUPPORTED)
    }

    @Test
    fun `GIVEN a margin note already listed WHEN it is deleted elsewhere THEN disappears`() = viewModelStore.runTest {
        // Given
        prepareScenario()
        draw(firstDrawing)
        restPen()
        noteStore.publish()

        // When
        noteStore.deleteAllAndPublish()
        runCurrent()

        // Then
        assertTrue(marginNotes.isEmpty())
    }

    @Test
    fun `GIVEN strokes saved on a note since deleted WHEN it comes back with another drawing THEN shows that one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario()
            draw(firstDrawing)
            restPen()
            noteStore.publish()
            runCurrent()
            val savedNote = assertNotNull(noteStore(savedNoteIds().single()))
            noteStore.deleteAllAndPublish()
            runCurrent()

            // When
            noteStore.putAndPublish(
                drawnMarginNote(
                    drawing = secondDrawing,
                    id = savedNote.id,
                    verseNumbers = savedNote.verseNumbers,
                    drawingUpdatedAt = savedNote.updatedAtEpochMillis,
                ),
            )
            runCurrent()

            // Then
            assertEquals(secondDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN strokes already saved WHEN a newer drawing arrives from another device THEN shows the newer one`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(notes = listOf(drawnMarginNote(firstDrawing)))
            draw(
                drawing = secondDrawing,
                noteId = EXISTING_NOTE_ID,
            )
            restPen()

            // When
            publishDrawingFromAnotherDevice()

            // Then
            assertEquals(thirdDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN strokes not saved yet WHEN a newer drawing arrives from another device THEN keeps the strokes`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(notes = listOf(drawnMarginNote(firstDrawing)))
            draw(
                drawing = secondDrawing,
                noteId = EXISTING_NOTE_ID,
            )

            // When
            publishDrawingFromAnotherDevice()

            // Then
            assertEquals(secondDrawing, marginNotes.single().noteDrawing)
        }

    @Test
    fun `GIVEN a note in the margin WHEN tapping it THEN opens its editor with its verses`() = viewModelStore.runTest {
        // Given
        prepareScenario(notes = listOf(typedMarginNote()))

        // When
        viewModel.onEvent(NoteMarginUiEvent.OnNoteClick(EXISTING_NOTE_ID))
        runCurrent()

        // Then
        assertEquals(
            expected = listOf<NavigationCommand>(
                NavigationCommand.Navigate(
                    VerseNoteNavRoute(
                        bibleVersionId = testChapter.bibleVersionId,
                        bookId = testChapter.bookId.name,
                        chapterNumber = testChapter.chapterNumber,
                        verseNumbers = listOf(1, 2),
                        noteId = EXISTING_NOTE_ID,
                        phraseQuote = null,
                    ),
                ),
            ),
            actual = commands,
        )
        assertEquals(listOf("margin_note_clicked"), trackedEvents.map { it.name })
    }

    @Test
    fun `GIVEN strokes not saved yet WHEN tapping their note THEN saves them before the editor opens`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(notes = listOf(typedMarginNote()))
            draw(
                drawing = secondDrawing,
                noteId = EXISTING_NOTE_ID,
            )

            // When
            viewModel.onEvent(NoteMarginUiEvent.OnNoteClick(EXISTING_NOTE_ID))
            runCurrent()
            val requestsWhenOpening = noteStore.requests.size
            restPen()

            // Then
            assertEquals(1, requestsWhenOpening)
            assertEquals(NoteDrawingEdit.Replace(secondDrawing), noteStore.requests.single().drawingEdit)
            assertEquals(1, commands.size)
        }

    @Test
    fun `GIVEN strokes not saved yet WHEN their note is deleted THEN does not bring it back`() =
        viewModelStore.runTest {
            // Given
            prepareScenario(
                notes = listOf(typedMarginNote()),
                maxNotes = 0,
            )
            draw(
                drawing = secondDrawing,
                noteId = EXISTING_NOTE_ID,
            )

            // When
            noteStore.deleteAllAndPublish()
            restPen()

            // Then
            assertTrue(noteStore.requests.isEmpty())
            assertTrue(marginNotes.isEmpty())
            assertTrue(commands.isEmpty())
        }

    private fun draw(
        drawing: NoteDrawing,
        noteId: String? = null,
        verseNumber: Int = VERSE_NUMBER,
    ) {
        viewModel.onEvent(
            NoteMarginUiEvent.OnDrawingChange(
                noteId = noteId,
                verseNumber = verseNumber,
                noteDrawing = drawing,
            ),
        )
    }

    private fun TestScope.restPen() {
        advanceTimeBy(saveDelay)
        runCurrent()
    }

    private fun TestScope.startPendingSave(): CompletableDeferred<Unit> {
        val pendingSave = CompletableDeferred<Unit>()
        noteStore.pendingSave = pendingSave
        draw(firstDrawing)
        restPen()
        return pendingSave
    }

    private fun publishDrawingFromAnotherDevice() {
        noteStore.putAndPublish(
            drawnMarginNote(
                drawing = thirdDrawing,
                drawingUpdatedAt = 5_000L,
            ),
        )
    }

    private fun savedNoteIds(): Set<String> = noteStore.requests.map { assertNotNull(it.noteId) }.toSet()

    private fun marginNoteSaved(
        isExisting: Boolean,
        hasDrawing: Boolean,
    ): TrackedEvent = TrackedEvent(
        name = "margin_note_saved",
        params = mapOf(
            "is_existing" to isExisting,
            "has_drawing" to hasDrawing,
        ),
    )

    private fun unreadableNote(status: NoteDrawingStatus): MarginNote = MarginNote(
        verseNote = verseNote(drawingUpdatedAt = 1L),
        drawingContent = drawingContent(status),
    )

    private fun assertDrawingUntouched(status: NoteDrawingStatus) {
        assertFalse(marginNotes.single().isDrawingEditable)
        assertNull(marginNotes.single().noteDrawing)
        assertEquals(status, marginNotes.single().drawingStatus)
        assertTrue(noteStore.requests.isEmpty())
    }

    private fun TestScope.prepareScenario(
        notes: List<MarginNote> = emptyList(),
        maxNotes: Int = 10,
        pendingRead: CompletableDeferred<Unit>? = null,
    ) {
        val navigator = Navigator()
        noteStore = FakeMarginNoteStore(notes).also { it.pendingRead = pendingRead }
        trackedEvents = mutableListOf()
        viewModel = viewModelStore.create(NoteMarginViewModel::class) {
            NoteMarginViewModel(
                chapter = testChapter,
                getVerseNote = noteStore,
                saveVerseNote = noteStore,
                shouldBlockAddVerseNote = { noteStore.noteCount >= maxNotes },
                getMaxFreeVerseNotesAmount = { maxNotes },
                navigator = navigator,
                applicationScope = ApplicationScope(backgroundScope),
                uiStateMapper = NoteMarginUiStateMapper(),
                observeChapterMarginNotes = noteStore,
                trackEvent = { name, params ->
                    trackedEvents += TrackedEvent(
                        name = name,
                        params = params,
                    )
                },
            )
        }
        actions = mutableListOf<NoteMarginUiAction>().also { collected ->
            backgroundScope.launch { viewModel.uiAction.collect { collected += it } }
        }
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { collected += it } }
        }
    }

    private companion object {
        const val EXISTING_NOTE_ID = "note-1"
        const val VERSE_NUMBER = 4
        const val OTHER_VERSE_NUMBER = 8
    }
}
