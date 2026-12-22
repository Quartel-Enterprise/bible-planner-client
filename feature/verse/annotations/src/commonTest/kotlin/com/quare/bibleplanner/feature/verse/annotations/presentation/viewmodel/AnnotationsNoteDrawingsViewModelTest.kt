package com.quare.bibleplanner.feature.verse.annotations.presentation.viewmodel

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.provider.platform.Platform
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawing
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingStatus
import com.quare.bibleplanner.feature.verse.annotations.fixture.sampleNow
import com.quare.bibleplanner.feature.verse.annotations.fixture.samplePassage
import com.quare.bibleplanner.feature.verse.annotations.fixture.toEntry
import com.quare.bibleplanner.feature.verse.annotations.fixture.utcLocalDateTimeProvider
import com.quare.bibleplanner.feature.verse.annotations.presentation.factory.AnnotationsContentFactory
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AnnotationsNoteDrawingsViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val firstDrawing = readyDrawing(canvasWidth = 100.0)
    private val secondDrawing = readyDrawing(canvasWidth = 200.0)
    private val notDownloaded = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.NOT_DOWNLOADED,
        drawing = null,
    )
    private val unsupported = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.UNSUPPORTED,
        drawing = null,
    )
    private lateinit var firstNote: MutableStateFlow<NoteDrawingContent>
    private lateinit var secondNote: MutableStateFlow<NoteDrawingContent>
    private lateinit var observedNoteIds: MutableList<String>
    private lateinit var trackedEventNames: MutableList<String>
    private lateinit var viewModel: AnnotationsViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN notes with drawings WHEN no row has asked for one THEN exposes and observes none`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            val drawings = shownDrawings()

            // Then
            assertEquals(
                expected = emptyMap(),
                actual = drawings,
            )
            assertEquals(
                expected = emptyList(),
                actual = observedNoteIds,
            )
        }

    @Test
    fun `GIVEN a note with a drawing WHEN its row appears THEN exposes the drawing under the note id`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()

            // When
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))

            // Then
            assertEquals(
                expected = mapOf(FIRST_NOTE_ID to firstDrawing),
                actual = shownDrawings(),
            )
        }

    @Test
    fun `GIVEN drawings that cannot be shown WHEN their rows appear THEN exposes the status of each`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                firstContent = notDownloaded,
                secondContent = unsupported,
            )

            // When
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(SECOND_NOTE_ID))

            // Then
            assertEquals(
                expected = mapOf(
                    FIRST_NOTE_ID to notDownloaded,
                    SECOND_NOTE_ID to unsupported,
                ),
                actual = shownDrawings(),
            )
        }

    @Test
    fun `GIVEN a row whose drawing is not downloaded WHEN it downloads THEN replaces it with the drawing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(firstContent = notDownloaded)
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))

            // When
            firstNote.value = firstDrawing

            // Then
            assertEquals(
                expected = mapOf(FIRST_NOTE_ID to firstDrawing),
                actual = shownDrawings(),
            )
        }

    @Test
    fun `GIVEN two rows on screen WHEN the drawing of one changes THEN the other keeps its own`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(SECOND_NOTE_ID))
            val editedDrawing = readyDrawing(canvasWidth = 300.0)

            // When
            firstNote.value = editedDrawing

            // Then
            assertEquals(
                expected = mapOf(
                    FIRST_NOTE_ID to editedDrawing,
                    SECOND_NOTE_ID to secondDrawing,
                ),
                actual = shownDrawings(),
            )
        }

    @Test
    fun `GIVEN two rows on screen WHEN one leaves THEN drops only its drawing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(SECOND_NOTE_ID))

        // When
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingHidden(FIRST_NOTE_ID))

        // Then
        assertEquals(
            expected = mapOf(SECOND_NOTE_ID to secondDrawing),
            actual = shownDrawings(),
        )
    }

    @Test
    fun `GIVEN a row that left WHEN its drawing changes THEN it stays out of the state`() = runTest(testDispatcher) {
        // Given
        prepareScenario(firstContent = notDownloaded)
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingHidden(FIRST_NOTE_ID))

        // When
        firstNote.value = firstDrawing

        // Then
        assertEquals(
            expected = emptyMap(),
            actual = shownDrawings(),
        )
        assertEquals(
            expected = 0,
            actual = firstNote.subscriptionCount.value,
        )
    }

    @Test
    fun `GIVEN a row on screen WHEN its note is shown again THEN keeps a single observation`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario()
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))

            // When
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))

            // Then
            assertEquals(
                expected = listOf(FIRST_NOTE_ID),
                actual = observedNoteIds,
            )
            assertEquals(
                expected = 1,
                actual = firstNote.subscriptionCount.value,
            )
            assertEquals(
                expected = mapOf(FIRST_NOTE_ID to firstDrawing),
                actual = shownDrawings(),
            )
        }

    @Test
    fun `GIVEN a row that left WHEN it appears again THEN brings back the drawing as it is now`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(firstContent = notDownloaded)
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingHidden(FIRST_NOTE_ID))
            firstNote.value = firstDrawing

            // When
            viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))

            // Then
            assertEquals(
                expected = mapOf(FIRST_NOTE_ID to firstDrawing),
                actual = shownDrawings(),
            )
        }

    @Test
    fun `GIVEN a note with a drawing WHEN its row appears and leaves THEN tracks nothing`() = runTest(testDispatcher) {
        // Given
        prepareScenario()

        // When
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingShown(FIRST_NOTE_ID))
        viewModel.onEvent(AnnotationsUiEvent.OnNoteDrawingHidden(FIRST_NOTE_ID))

        // Then
        assertEquals(
            expected = emptyList(),
            actual = trackedEventNames,
        )
    }

    private fun shownDrawings(): Map<String, NoteDrawingContent> = viewModel.uiState.value.noteDrawings

    private fun readyDrawing(canvasWidth: Double): NoteDrawingContent = NoteDrawingContent(
        drawingStatus = NoteDrawingStatus.READY,
        drawing = NoteDrawing(
            canvasWidth = canvasWidth,
            canvasHeight = 240.0,
            strokes = emptyList(),
        ),
    )

    private fun TestScope.prepareScenario(
        firstContent: NoteDrawingContent = firstDrawing,
        secondContent: NoteDrawingContent = secondDrawing,
    ) {
        firstNote = MutableStateFlow(firstContent)
        secondNote = MutableStateFlow(secondContent)
        observedNoteIds = mutableListOf()
        trackedEventNames = mutableListOf()
        val drawingsByNoteId = mapOf(
            FIRST_NOTE_ID to firstNote,
            SECOND_NOTE_ID to secondNote,
        )
        viewModel = AnnotationsViewModel(
            observeNoteDrawing = { noteId ->
                observedNoteIds += noteId
                drawingsByNoteId.getValue(noteId)
            },
            trackEvent = { name, _ -> trackedEventNames += name },
            observeAnnotationEntries = {
                flowOf(
                    listOf(1, 2).map {
                        samplePassage(
                            chapterNumber = it,
                            noteText = "",
                        ).toEntry()
                    },
                )
            },
            observeOtherVersionAnnotationCounts = { flowOf(emptyList()) },
            contentFactory = AnnotationsContentFactory(
                currentTimestampProvider = { sampleNow },
                localDateTimeProvider = utcLocalDateTimeProvider,
            ),
            navigator = Navigator(),
            platform = Platform.Android,
            removePassageAnnotations = { error("unused") },
            isWholeChapterRead = { _, _ -> error("unused") },
            setSelectedVersion = { error("unused") },
            shouldBlockAddVerseNote = { error("unused") },
            getMaxFreeVerseNotesAmount = { error("unused") },
        )
        backgroundScope.launch { viewModel.uiState.collect {} }
    }

    private companion object {
        // Note: the ids samplePassage gives the notes of Genesis 1:1 and 2:1.
        const val FIRST_NOTE_ID = "note-GEN-1-1"
        const val SECOND_NOTE_ID = "note-GEN-2-1"
    }
}
