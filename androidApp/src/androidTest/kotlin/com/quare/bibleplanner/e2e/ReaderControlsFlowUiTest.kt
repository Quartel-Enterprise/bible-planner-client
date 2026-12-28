package com.quare.bibleplanner.e2e

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDisplayed
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeWithVelocity
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitDisplayed
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The native reader's own controls: the read pill takes a chapter back to unread, and the chapter toolbar of the
 * phone layout walks to the neighbouring chapters without leaving the reader. The phone's bar, away while the text
 * scrolls, comes back at the chapter's end.
 */
@OptIn(ExperimentalTestApi::class)
internal class ReaderControlsFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a chapter marked as read WHEN tapping the read pill again THEN the book counts it no more`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openAChapterTheBookCountsAsRead()

            // When
            tapTheReadPillAndGoBack()

            // Then
            awaitNode(bookReadCount(readChapters = 0))
        }

    @Test
    fun `GIVEN a wide window WHEN tapping the read pill of a read chapter THEN the book counts it no more`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.WIDE)
            openAChapterTheBookCountsAsRead()

            // When
            tapTheReadPillAndGoBack()

            // Then
            awaitNode(bookReadCount(readChapters = 0))
        }

    @Test
    fun `GIVEN a chapter open on a phone WHEN tapping next on the chapter toolbar THEN shows the next chapter`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openGenesisChapterFromTheBooksTab(chapter = 3)

            // When
            clickDescription("Next: Genesis 4")

            // Then
            awaitText("WEB Gn 4:1")
        }

    @Test
    fun `GIVEN a chapter open on a phone WHEN tapping previous on the chapter toolbar THEN shows the one before`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openGenesisChapterFromTheBooksTab(chapter = 4)

            // When
            clickDescription("Previous: Genesis 3")

            // Then
            awaitText("WEB Gn 3:1")
        }

    @Test
    fun `GIVEN the bars slid away on a phone WHEN the text ends THEN the read pill comes back and marks the chapter`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            openGenesisChapterFromTheBooksTab(chapter = LONG_CHAPTER)
            swipeTheTextUp()
            val readPill = onNodeWithText("Mark as Read")
            waitUntil(conditionDescription = "the read pill slid away") { !readPill.isDisplayed() }

            // When
            repeat(SWIPES_PAST_THE_END) { swipeTheTextUp() }

            // Then
            awaitDisplayed(hasText("Mark as Read"))
            readPill.performClick()
            awaitDisplayed(hasText("Read"))
            clickDescription("Back")
            awaitNode(bookReadCount(readChapters = 1))
        }

    // Why: the count at 1 proves the mark was saved, so the count back at 0 can only come from the pill.
    private fun ComposeUiTest.openAChapterTheBookCountsAsRead() {
        openGenesisChapterFromTheBooksTab(chapter = CHAPTER)
        clickText("Mark as Read")
        clickDescription("Back")
        awaitNode(bookReadCount(readChapters = 1))
        openChapterOfTheOpenBook(chapter = CHAPTER)
    }

    private fun ComposeUiTest.tapTheReadPillAndGoBack() {
        clickText("Read")
        awaitText("Mark as Read")
        clickDescription("Back")
    }

    private fun ComposeUiTest.swipeTheTextUp() {
        onNodeWithTag("read_chapters").performTouchInput {
            // Why: a swipe that lets go at speed flings the chapter to its end at once.
            swipeWithVelocity(
                start = bottomCenter,
                end = topCenter,
                endVelocity = 0f,
            )
        }
        waitForIdle()
    }

    private suspend fun ComposeUiTest.prepareScenario(window: E2eWindow) {
        with(app) {
            launch(
                window = window,
                arrange = {},
            )
        }
    }

    private companion object {
        const val CHAPTER = 3

        // Why: 67 verses, since the fake verses take one line each and a shorter chapter ends within one swipe.
        const val LONG_CHAPTER = 24

        // Why: more than the chapter needs, so the reader keeps pulling with the end already on screen.
        const val SWIPES_PAST_THE_END = 8
    }
}
