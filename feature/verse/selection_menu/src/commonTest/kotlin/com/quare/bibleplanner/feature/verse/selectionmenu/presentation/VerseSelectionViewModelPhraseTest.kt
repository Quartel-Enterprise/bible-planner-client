package com.quare.bibleplanner.feature.verse.selectionmenu.presentation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningNavRoute
import com.quare.bibleplanner.core.model.route.AddNotesFreeWarningType
import com.quare.bibleplanner.core.model.route.NavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserNavRoute
import com.quare.bibleplanner.core.model.route.PaywallTeaserReason
import com.quare.bibleplanner.core.model.route.ShareVerseNavRoute
import com.quare.bibleplanner.core.model.route.VerseNoteNavRoute
import com.quare.bibleplanner.core.verseannotations.domain.model.ChapterAnnotations
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseHighlightRange
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseSelection
import com.quare.bibleplanner.feature.verse.selectionmenu.fixture.VerseSelectionPanel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiAction
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The panel over a phrase, and what whole verses keep doing beside it. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class VerseSelectionViewModelPhraseTest {
    private val testChapter = ChapterRef(
        bibleVersionId = "ACF",
        bookId = BookId.GEN,
        chapterNumber = 3,
    )
    private val yellow = HighlightColor.Preset(PresetHighlightColor.YELLOW)
    private val green = HighlightColor.Preset(PresetHighlightColor.GREEN)

    // The phrase runs from the middle of verse 2 to the middle of verse 3.
    private val firstFragment = fragment(
        verseNumber = 2,
        startOffset = 10,
        quote = "of the fruit",
    )
    private val secondFragment = fragment(
        verseNumber = 3,
        startOffset = 0,
        quote = "But of the tree",
    )
    private val phrase = VerseSelection(
        chapter = testChapter,
        verseNumbers = listOf(2, 3),
        phrase = listOf(firstFragment, secondFragment),
    )
    private val wholeVerses = phrase.copy(phrase = emptyList())

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var panel: VerseSelectionPanel
    private val viewModel: VerseSelectionViewModel
        get() = panel.viewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        panel.viewModelStore.clear()
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN a phrase across two verses WHEN the state settles THEN shows it as one quote with its verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = phrase)

            // When
            runCurrent()

            // Then
            val state = assertNotNull(viewModel.uiState.value)
            assertEquals(
                expected = "of the fruit But of the tree",
                actual = state.phraseQuote,
            )
            assertEquals(
                expected = "2-3",
                actual = state.verseNumbersLabel,
            )
        }

    @Test
    fun `GIVEN whole verses WHEN the state settles THEN has no phrase quote`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        runCurrent()

        // Then
        assertNull(assertNotNull(viewModel.uiState.value).phraseQuote)
    }

    @Test
    fun `GIVEN one color over every whole fragment WHEN the state settles THEN that color is active`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                ranges = listOf(
                    firstFragment.toRange(yellow).copy(startOffset = 0),
                    secondFragment.toRange(yellow),
                ),
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = yellow,
                actual = getActiveColor(),
            )
        }

    @Test
    fun `GIVEN a fragment covered only in part WHEN the state settles THEN no color is active`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                ranges = listOf(
                    firstFragment.toRange(yellow),
                    secondFragment.toRange(yellow).copy(endOffset = secondFragment.endOffset - 1),
                ),
            )

            // When
            runCurrent()

            // Then
            assertNull(getActiveColor())
        }

    @Test
    fun `GIVEN a fragment without a highlight WHEN the state settles THEN no color is active`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                ranges = listOf(firstFragment.toRange(yellow)),
            )

            // When
            runCurrent()

            // Then
            assertNull(getActiveColor())
        }

    @Test
    fun `GIVEN fragments of different colors WHEN the state settles THEN no color is active`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                ranges = listOf(
                    firstFragment.toRange(yellow),
                    secondFragment.toRange(green),
                ),
            )

            // When
            runCurrent()

            // Then
            assertNull(getActiveColor())
        }

    @Test
    fun `GIVEN whole verses highlighted under a phrase WHEN the state settles THEN no color is active`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                highlightColorByVerse = mapOf(
                    2 to yellow,
                    3 to yellow,
                ),
            )

            // When
            runCurrent()

            // Then
            assertNull(getActiveColor())
        }

    @Test
    fun `GIVEN whole verses with only phrases highlighted WHEN the state settles THEN no color is active`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = wholeVerses,
                ranges = listOf(
                    firstFragment.toRange(yellow),
                    secondFragment.toRange(yellow),
                ),
            )

            // When
            runCurrent()

            // Then
            assertNull(getActiveColor())
        }

    @Test
    fun `GIVEN highlighted verses with a phrase of another color WHEN the state settles THEN ignores the phrase`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = wholeVerses,
                highlightColorByVerse = mapOf(
                    2 to yellow,
                    3 to yellow,
                ),
                ranges = listOf(firstFragment.toRange(green)),
            )

            // When
            runCurrent()

            // Then
            assertEquals(
                expected = yellow,
                actual = getActiveColor(),
            )
        }

    @Test
    fun `GIVEN a phrase WHEN tapping a color THEN highlights its fragments and not its verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = phrase)

            // When
            onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

            // Then
            assertEquals(
                expected = listOf<Pair<List<PhraseFragment>, HighlightColor>>(phrase.phrase to yellow),
                actual = panel.toggledPhrases,
            )
            assertTrue(panel.appliedHighlights.isEmpty())
        }

    @Test
    fun `GIVEN whole verses WHEN tapping a color THEN highlights the verses and no phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

        // Then
        assertEquals(
            expected = listOf(2, 3),
            actual = panel.appliedHighlights
                .single()
                .first
                .map(VerseRef::verseNumber),
        )
        assertTrue(panel.toggledPhrases.isEmpty())
    }

    @Test
    fun `GIVEN a phrase WHEN a color is applied THEN tracks it as a phrase from the panel`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = phrase)

        // When
        onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

        // Then
        assertOnlyTracked(
            name = "phrase_highlight_applied",
            params = mapOf(
                "color" to "yellow",
                "is_custom" to false,
                "verse_count" to 2,
                "source" to "panel",
            ),
        )
    }

    @Test
    fun `GIVEN a phrase with the color WHEN tapping it THEN tracks the phrase highlight removed without a source`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                isColorApplied = false,
            )

            // When
            onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

            // Then
            assertOnlyTracked(
                name = "phrase_highlight_removed",
                params = mapOf(
                    "color" to "yellow",
                    "is_custom" to false,
                    "verse_count" to 2,
                ),
            )
        }

    @Test
    fun `GIVEN whole verses WHEN a color is applied THEN tracks the verses without a source`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = wholeVerses)

            // When
            onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

            // Then
            assertOnlyTracked(
                name = "verse_highlight_applied",
                params = mapOf(
                    "color" to "yellow",
                    "is_custom" to false,
                    "verse_count" to 2,
                ),
            )
        }

    @Test
    fun `GIVEN whole verses with the color WHEN tapping it THEN tracks the removal without a source`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = wholeVerses,
                isColorApplied = false,
            )

            // When
            onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

            // Then
            assertOnlyTracked(
                name = "verse_highlight_removed",
                params = mapOf(
                    "color" to "yellow",
                    "is_custom" to false,
                    "verse_count" to 2,
                ),
            )
        }

    @Test
    fun `GIVEN a phrase WHEN a color is applied THEN it becomes the last color used`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = phrase)

        // When
        onEvent(VerseSelectionUiEvent.OnHighlightColorClick(green))

        // Then
        assertEquals(
            expected = listOf<HighlightColor>(green),
            actual = panel.savedLastColors,
        )
    }

    @Test
    fun `GIVEN whole verses WHEN a color is applied THEN it becomes the last color used`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        onEvent(VerseSelectionUiEvent.OnHighlightColorClick(green))

        // Then
        assertEquals(
            expected = listOf<HighlightColor>(green),
            actual = panel.savedLastColors,
        )
    }

    @Test
    fun `GIVEN a phrase with the color WHEN removing it THEN keeps the last color used`() = runTest(testDispatcher) {
        // Given
        prepareScenario(
            selection = phrase,
            isColorApplied = false,
        )

        // When
        onEvent(VerseSelectionUiEvent.OnHighlightColorClick(green))

        // Then
        assertTrue(panel.savedLastColors.isEmpty())
    }

    @Test
    fun `GIVEN whole verses with the color WHEN removing it THEN keeps the last color used`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = wholeVerses,
                isColorApplied = false,
            )

            // When
            onEvent(VerseSelectionUiEvent.OnHighlightColorClick(green))

            // Then
            assertTrue(panel.savedLastColors.isEmpty())
        }

    @Test
    fun `GIVEN a custom color mixed over a phrase WHEN applying it THEN highlights the phrase as the last color`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = phrase)
            onEvent(VerseSelectionUiEvent.OnCustomColorPickerOpen)

            // When
            onEvent(VerseSelectionUiEvent.OnCustomColorApplyClick)

            // Then
            val customColor = panel.addedCustomColors.single()
            assertEquals(
                expected = listOf<Pair<List<PhraseFragment>, HighlightColor>>(phrase.phrase to customColor),
                actual = panel.toggledPhrases,
            )
            assertEquals(
                expected = listOf<HighlightColor>(customColor),
                actual = panel.savedLastColors,
            )
            assertEquals(
                expected = mapOf(
                    "color" to customColor.key,
                    "is_custom" to true,
                    "verse_count" to 2,
                    "source" to "panel",
                ),
                actual = panel.trackedParams["phrase_highlight_applied"],
            )
        }

    @Test
    fun `GIVEN a custom color mixed over whole verses WHEN applying it THEN it becomes the last color used`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = wholeVerses)
            onEvent(VerseSelectionUiEvent.OnCustomColorPickerOpen)

            // When
            onEvent(VerseSelectionUiEvent.OnCustomColorApplyClick)

            // Then
            assertEquals(
                expected = listOf<HighlightColor>(panel.addedCustomColors.single()),
                actual = panel.savedLastColors,
            )
        }

    @Test
    fun `GIVEN a free user with a phrase WHEN tapping a free color THEN highlights it without a paywall`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                isPro = false,
            )

            // When
            onEvent(VerseSelectionUiEvent.OnHighlightColorClick(yellow))

            // Then
            assertEquals(
                expected = 1,
                actual = panel.toggledPhrases.size,
            )
            assertTrue(panel.commands.isEmpty())
        }

    @Test
    fun `GIVEN a free user with a phrase WHEN tapping a locked color THEN opens the paywall and highlights nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                isPro = false,
            )

            // When
            onEvent(VerseSelectionUiEvent.OnLockedColorClick)

            // Then
            assertNavigated(PaywallTeaserNavRoute(PaywallTeaserReason.HIGHLIGHT_CUSTOM_COLOR))
            assertTrue(panel.toggledPhrases.isEmpty())
        }

    @Test
    fun `GIVEN a phrase WHEN choosing the whole verse THEN selects its verses and keeps the panel open`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = phrase)

            // When
            onEvent(VerseSelectionUiEvent.OnWholeVersesClick)

            // Then
            val state = assertNotNull(viewModel.uiState.value)
            assertNull(state.phraseQuote)
            assertEquals(
                expected = listOf(2, 3),
                actual = state.verseNumbers,
            )
            assertTrue(panel.clearedCount.isEmpty())
            assertTrue(panel.commands.isEmpty())
            assertOnlyTracked(
                name = "phrase_expanded_to_verses",
                params = mapOf("verse_count" to 2),
            )
        }

    @Test
    fun `GIVEN whole verses WHEN choosing the whole verse THEN does nothing and tracks nothing`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = wholeVerses)

            // When
            onEvent(VerseSelectionUiEvent.OnWholeVersesClick)

            // Then
            assertTrue(panel.wholeVersesCount.isEmpty())
            assertTrue(panel.trackedEvents.isEmpty())
            assertEquals(
                expected = wholeVerses,
                actual = panel.selection.value,
            )
        }

    @Test
    fun `GIVEN a phrase WHEN saving THEN saves its whole verses`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = phrase)

        // When
        onEvent(VerseSelectionUiEvent.OnToggleSavedClick)

        // Then
        assertEquals(
            expected = listOf(phrase.refs),
            actual = panel.toggledSavedRefs.toList(),
        )
        assertOnlyTracked(
            name = "verse_saved_toggled",
            params = mapOf(
                "is_saved" to true,
                "verse_count" to 2,
                "is_phrase" to true,
            ),
        )
    }

    @Test
    fun `GIVEN a phrase WHEN copying THEN copies the phrase with the reference of its verses`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = phrase)

            // When
            onEvent(VerseSelectionUiEvent.OnCopyClick)

            // Then
            assertEquals(
                expected = listOf(
                    VerseSelectionUiAction.CopyToClipboard("Gênesis 3:2-3 ARC\nof the fruit But of the tree"),
                    VerseSelectionUiAction.NotifyCopied,
                ),
                actual = panel.actions,
            )
            assertOnlyTracked(
                name = "verses_copied",
                params = mapOf(
                    "verse_count" to 2,
                    "is_phrase" to true,
                ),
            )
        }

    @Test
    fun `GIVEN a phrase WHEN sharing THEN opens sharing with the phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = phrase)

        // When
        onEvent(VerseSelectionUiEvent.OnShareClick)

        // Then
        assertNavigated(
            ShareVerseNavRoute(
                bookId = BookId.GEN.name,
                chapterNumber = 3,
                verseNumbers = listOf(2, 3),
                phraseQuote = "of the fruit But of the tree",
            ),
        )
        assertOnlyTracked(
            name = "verse_share_opened",
            params = mapOf(
                "verse_count" to 2,
                "is_phrase" to true,
            ),
        )
    }

    @Test
    fun `GIVEN a phrase without a note WHEN tapping note THEN opens the editor with the phrase`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(selection = phrase)

            // When
            onEvent(VerseSelectionUiEvent.OnNoteClick)

            // Then
            assertNavigated(
                noteRoute(
                    verseNumbers = listOf(2, 3),
                    noteId = null,
                    phraseQuote = "of the fruit But of the tree",
                ),
            )
            assertOnlyTracked(
                name = "verse_note_opened",
                params = mapOf(
                    "is_existing" to false,
                    "verse_count" to 2,
                    "is_phrase" to true,
                ),
            )
        }

    @Test
    fun `GIVEN a phrase over a verse with a note WHEN tapping note THEN opens that note without the phrase`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                noteIdByVerse = mapOf(
                    3 to "note-1",
                    4 to "note-1",
                    5 to "note-1",
                ),
            )

            // When
            onEvent(VerseSelectionUiEvent.OnNoteClick)

            // Then
            assertNavigated(
                noteRoute(
                    verseNumbers = listOf(3, 4, 5),
                    noteId = "note-1",
                    phraseQuote = null,
                ),
            )
            assertOnlyTracked(
                name = "verse_note_opened",
                params = mapOf(
                    "is_existing" to true,
                    "verse_count" to 3,
                    "is_phrase" to true,
                ),
            )
        }

    @Test
    fun `GIVEN a phrase at the free notes limit WHEN tapping note THEN sends to the free warning`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(
                selection = phrase,
                isPro = false,
                isAddVerseNoteBlocked = true,
            )

            // When
            onEvent(VerseSelectionUiEvent.OnNoteClick)

            // Then
            assertNavigated(
                AddNotesFreeWarningNavRoute(
                    maxFreeNotesAmount = VerseSelectionPanel.MAX_FREE_VERSE_NOTES,
                    type = AddNotesFreeWarningType.VERSE,
                ),
            )
        }

    @Test
    fun `GIVEN whole verses WHEN copying THEN tracks that it is not a phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        onEvent(VerseSelectionUiEvent.OnCopyClick)

        // Then
        assertIsNotPhrase("verses_copied")
    }

    @Test
    fun `GIVEN whole verses WHEN sharing THEN tracks that it is not a phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        onEvent(VerseSelectionUiEvent.OnShareClick)

        // Then
        assertIsNotPhrase("verse_share_opened")
    }

    @Test
    fun `GIVEN whole verses WHEN saving THEN tracks that it is not a phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        onEvent(VerseSelectionUiEvent.OnToggleSavedClick)

        // Then
        assertIsNotPhrase("verse_saved_toggled")
    }

    @Test
    fun `GIVEN whole verses WHEN tapping note THEN tracks that it is not a phrase`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = wholeVerses)

        // When
        onEvent(VerseSelectionUiEvent.OnNoteClick)

        // Then
        assertIsNotPhrase("verse_note_opened")
    }

    @Test
    fun `GIVEN a phrase WHEN closing the panel THEN clears the phrase and leaves`() = runTest(testDispatcher) {
        // Given
        prepareScenario(selection = phrase)

        // When
        onEvent(VerseSelectionUiEvent.OnClearSelectionClick)

        // Then
        assertNull(panel.selection.value)
        assertNull(viewModel.uiState.value)
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.NavigateBack),
            actual = panel.commands,
        )
    }

    private fun getActiveColor(): HighlightColor? = assertNotNull(viewModel.uiState.value).activeColor

    private fun TestScope.onEvent(event: VerseSelectionUiEvent) {
        viewModel.onEvent(event)
        runCurrent()
    }

    private fun assertOnlyTracked(
        name: String,
        params: Map<String, Any>,
    ) {
        assertEquals(
            expected = listOf(name),
            actual = panel.trackedEvents,
        )
        assertEquals(
            expected = params,
            actual = panel.trackedParams[name],
        )
    }

    private fun assertIsNotPhrase(eventName: String) {
        val params = assertNotNull(panel.trackedParams[eventName])
        assertEquals<Any?>(
            expected = false,
            actual = params["is_phrase"],
        )
    }

    private fun assertNavigated(route: NavRoute) {
        assertEquals(
            expected = listOf<NavigationCommand>(NavigationCommand.Navigate(route)),
            actual = panel.commands,
        )
    }

    private fun noteRoute(
        verseNumbers: List<Int>,
        noteId: String?,
        phraseQuote: String?,
    ): VerseNoteNavRoute = VerseNoteNavRoute(
        bibleVersionId = testChapter.bibleVersionId,
        bookId = testChapter.bookId.name,
        chapterNumber = testChapter.chapterNumber,
        verseNumbers = verseNumbers,
        noteId = noteId,
        phraseQuote = phraseQuote,
    )

    private fun fragment(
        verseNumber: Int,
        startOffset: Int,
        quote: String,
    ): PhraseFragment = PhraseFragment(
        ref = VerseRef(
            chapter = testChapter,
            verseNumber = verseNumber,
        ),
        startOffset = startOffset,
        endOffset = startOffset + quote.length,
        quote = quote,
    )

    private fun PhraseFragment.toRange(color: HighlightColor): VerseHighlightRange = VerseHighlightRange(
        ref = ref,
        startOffset = startOffset,
        endOffset = endOffset,
        color = color,
        quote = quote,
        updatedAtEpochMillis = 0L,
    )

    private fun TestScope.prepareScenario(
        selection: VerseSelection,
        highlightColorByVerse: Map<Int, HighlightColor> = emptyMap(),
        ranges: List<VerseHighlightRange> = emptyList(),
        noteIdByVerse: Map<Int, String> = emptyMap(),
        isPro: Boolean = true,
        isColorApplied: Boolean = true,
        isAddVerseNoteBlocked: Boolean = false,
    ) {
        panel = VerseSelectionPanel(
            testScope = this,
            initialSelection = selection,
            annotations = ChapterAnnotations(
                highlightColorByVerse = highlightColorByVerse,
                highlightRangesByVerse = ranges.groupBy { range -> range.ref.verseNumber },
                savedVerseNumbers = emptySet(),
                noteIdByVerse = noteIdByVerse,
                noteVerseNumbersById = noteIdByVerse.entries.groupBy(
                    keySelector = { it.value },
                    valueTransform = { it.key },
                ),
                handwrittenNoteIds = emptySet(),
            ),
            isPro = isPro,
            isColorApplied = isColorApplied,
            isAddVerseNoteBlocked = isAddVerseNoteBlocked,
        )
    }
}
