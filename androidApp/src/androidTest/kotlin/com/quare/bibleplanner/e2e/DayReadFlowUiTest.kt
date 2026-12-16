package com.quare.bibleplanner.e2e

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.isOn
import androidx.compose.ui.test.v2.runComposeUiTest
import com.quare.bibleplanner.e2e.harness.E2eApp
import com.quare.bibleplanner.e2e.harness.E2eWindow
import com.quare.bibleplanner.e2e.harness.awaitGone
import com.quare.bibleplanner.e2e.harness.awaitNode
import com.quare.bibleplanner.e2e.harness.awaitText
import com.quare.bibleplanner.e2e.harness.click
import com.quare.bibleplanner.e2e.harness.clickText
import kotlin.test.AfterTest
import kotlin.test.Test

/**
 * The native day screen's own button: one tap marks every passage of the day as read, and one more takes it back.
 * PlanReadingFlowUiTest covers the same day read chapter by chapter.
 */
@OptIn(ExperimentalTestApi::class)
internal class DayReadFlowUiTest {
    private val app = E2eApp(e2ePlatform = nativeE2ePlatform)

    @AfterTest
    fun tearDown() {
        app.stop()
    }

    @Test
    fun `GIVEN a day marked as read WHEN marking it as unread THEN every passage goes back to unread`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.PORTRAIT)
            markTheDayAsRead()

            // When
            clickText("Mark as unread")

            // Then
            assertTheDayGoesBackToUnread()
        }

    @Test
    fun `GIVEN a wide window WHEN marking a read day as unread THEN every passage goes back to unread`() =
        runComposeUiTest {
            // Given
            prepareScenario(window = E2eWindow.WIDE)
            markTheDayAsRead()

            // When
            clickText("Mark as unread")

            // Then
            assertTheDayGoesBackToUnread()
        }

    private fun ComposeUiTest.markTheDayAsRead() {
        click(planDayRow(globalDayIndex = 1))
        awaitText("Planned read date")
        clickText("Mark as read")
        (1..DAY_CHAPTERS).forEach { chapter -> awaitNode(chapterCheckbox(chapter) and isOn()) }
        awaitText("Completed date")
    }

    private fun ComposeUiTest.assertTheDayGoesBackToUnread() {
        (1..DAY_CHAPTERS).forEach { chapter -> awaitNode(chapterCheckbox(chapter) and isOff()) }
        // Why: the planned date stays on screen either way; only the completed date goes away.
        awaitGone(hasText("Completed date"))
        awaitText("Mark as read")
    }

    private fun chapterCheckbox(chapter: Int): SemanticsMatcher = dayChapterCheckbox(
        book = BOOK,
        chapter = chapter,
    )

    private suspend fun ComposeUiTest.prepareScenario(window: E2eWindow) {
        with(app) {
            launch(
                window = window,
                arrange = {},
            )
        }
    }

    private companion object {
        const val BOOK = "Genesis"
        const val DAY_CHAPTERS = 3
    }
}
