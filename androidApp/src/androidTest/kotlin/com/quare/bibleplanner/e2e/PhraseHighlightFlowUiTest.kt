package com.quare.bibleplanner.e2e

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import com.quare.bibleplanner.core.books.domain.usecase.GetSelectedVersionIdFlow
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseFragment
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseRef
import com.quare.bibleplanner.core.verseannotations.domain.usecase.ApplyPhraseHighlight
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitGone
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.click
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import kotlinx.coroutines.flow.first
import org.koin.core.Koin
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * A phrase inside a verse on the native root: holding a word selects it, a tap or a handle takes the phrase further, a
 * colour stays on it, and Annotations lists only its words. The fake verses all read "WEB Gn 1:3".
 */
@OptIn(ExperimentalTestApi::class)
internal class PhraseHighlightFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)

    // Why: the palette's colours have no label, so the first one is the panel's first button that says nothing.
    private val firstColor = hasClickAction() and
        SemanticsMatcher.keyNotDefined(SemanticsProperties.Text) and
        SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription) and
        hasAnySibling(hasClickAction()) and
        hasAnyAncestor(hasAnySibling(hasText(PHRASE_SELECTED)))

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a chapter WHEN holding a word and tapping a later one THEN selects from the first to the second`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)

            // When
            holdTheFirstWord()
            tapWord(offset = LAST_WORD_OFFSET)

            // Then
            awaitText("“$VERSE”")
            awaitText(PHRASE_SELECTED)
        }

    @Test
    fun `GIVEN a wide window WHEN holding a word THEN the panel beside the text quotes it`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.WIDE)

        // When
        holdTheFirstWord()

        // Then
        awaitText(PHRASE_SELECTED)
    }

    @Test
    fun `GIVEN a held word WHEN the finger moves on without lifting THEN the phrase follows it`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)

        // When
        holdTheFirstWordAndSlideToTheSecond()

        // Then
        awaitText("“WEB Gn”")
    }

    // Why: the panel takes room from a phone on its side, which swaps the reader's wide layout for the narrow one.
    @Test
    fun `GIVEN a wide window WHEN the finger that held a word moves on THEN the phrase follows it`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.WIDE)

            // When
            holdTheFirstWordAndSlideToTheSecond()

            // Then
            awaitText("“WEB Gn”")
        }

    @Test
    fun `GIVEN a phrase WHEN dragging its end handle over the next word THEN the phrase takes that word in`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            holdTheFirstWord()

            // When
            val handle = verseText().getPointBelowOffset(offset = "WEB".length)
            val nextWordEnd = verseText().getPointBelowOffset(offset = "WEB Gn".length)
            verseText().performTouchInput {
                down(handle)
                moveTo(handle + (nextWordEnd - handle) / 2f)
                moveTo(nextWordEnd)
                up()
            }

            // Then
            awaitText("“WEB Gn”")
        }

    @Test
    fun `GIVEN a phrase WHEN asking for the whole verse THEN selects the verse instead`() = runComposeUiTest {
        // Given
        prepareScenario(window = E2eWindow.PORTRAIT)
        holdTheFirstWord()

        // When
        clickText("Whole verse")

        // Then
        awaitGone(hasText(PHRASE_SELECTED))
        awaitText("Genesis 1:3")
    }

    @Test
    fun `GIVEN a phrase given a colour WHEN closing the panel and tapping it THEN selects the phrase again`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            holdTheFirstWord()
            click(firstColor)
            clickDescription("Close")
            awaitGone(hasText(PHRASE_SELECTED))

            // When
            tapWord(offset = 1)

            // Then
            awaitText("“WEB”")
        }

    @Test
    fun `GIVEN a highlighted phrase WHEN opening the annotations THEN lists only its words`() = runComposeUiTest {
        // Given
        prepareScenario(
            window = E2eWindow.PORTRAIT,
            arrange = { highlightTheFirstWord() },
            isReaderOpen = false,
        )

        // When
        clickText("Profile")
        clickText("Annotations")

        // Then
        awaitText("Genesis 1:3")
        awaitText("“WEB”")
        awaitGone(hasText(VERSE))
    }

    private fun ComposeUiTest.holdTheFirstWord() {
        val point = verseText().getPointInWord(offset = 1)
        verseText().performTouchInput { longClick(point) }
        awaitText("“WEB”")
    }

    // Why: aimed again after the hold, since the panel that opens may move the verse.
    private fun ComposeUiTest.holdTheFirstWordAndSlideToTheSecond() {
        val start = verseText().getPointInWord(offset = 1)
        verseText().performTouchInput {
            down(start)
            advanceEventTime(HOLD_MILLIS)
            move()
        }
        awaitText("“WEB”")
        waitForIdle()
        val end = verseText().getPointInWord(offset = SECOND_WORD_OFFSET)
        verseText().performTouchInput {
            moveTo(end)
            up()
        }
    }

    private fun ComposeUiTest.tapWord(offset: Int) {
        val point = verseText().getPointInWord(offset = offset)
        verseText().performTouchInput { click(point) }
    }

    // Why: the row merges its number and its words, and only the words' own node answers for where a word is.
    private fun ComposeUiTest.verseText(): SemanticsNodeInteraction = onAllNodes(
        matcher = hasText(VERSE) and SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult),
        useUnmergedTree = true,
    ).onFirst()

    private fun SemanticsNodeInteraction.getPointInWord(offset: Int): Offset =
        getTextLayout().getBoundingBox(offset).center

    // Why: a handle hangs under the line, right below where the phrase starts or ends.
    private fun SemanticsNodeInteraction.getPointBelowOffset(offset: Int): Offset =
        getTextLayout().getBoundingBox(offset - 1).bottomRight

    private fun SemanticsNodeInteraction.getTextLayout(): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]
            .action
            ?.invoke(layouts)
        return layouts.single()
    }

    private suspend fun Koin.highlightTheFirstWord() {
        get<ApplyPhraseHighlight>().invoke(
            fragments = listOf(
                PhraseFragment(
                    ref = VerseRef(
                        chapter = ChapterRef(
                            bibleVersionId = get<GetSelectedVersionIdFlow>().invoke().first(),
                            bookId = BookId.GEN,
                            chapterNumber = 1,
                        ),
                        verseNumber = 3,
                    ),
                    startOffset = 0,
                    endOffset = "WEB".length,
                    quote = "WEB",
                ),
            ),
            color = HighlightColor.Preset(PresetHighlightColor.YELLOW),
        )
    }

    private suspend fun ComposeUiTest.prepareScenario(
        window: E2eWindow,
        arrange: suspend Koin.() -> Unit = {},
        isReaderOpen: Boolean = true,
    ) {
        with(app) {
            launch(
                window = window,
                arrange = arrange,
            )
        }
        if (isReaderOpen) {
            openGenesisChapterFromTheBooksTab(chapter = 1)
            awaitText(VERSE)
        }
    }

    private companion object {
        const val VERSE = "WEB Gn 1:3"
        const val PHRASE_SELECTED = "Phrase selected"
        const val SECOND_WORD_OFFSET = 5
        const val LAST_WORD_OFFSET = 9
        const val HOLD_MILLIS = 1_000L
    }
}
