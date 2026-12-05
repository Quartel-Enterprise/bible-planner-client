package com.quare.bibleplanner.e2e

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.clickDescription
import com.quare.bibleplanner.e2e.harness.clickText
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The native reader's own controls: the read pill takes a chapter back to unread, and the chapter toolbar of the
 * phone layout walks to the neighbouring chapters without leaving the reader.
 */
@OptIn(ExperimentalTestApi::class)
internal class NativeReaderControlsFlowUiTest {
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
    }
}
