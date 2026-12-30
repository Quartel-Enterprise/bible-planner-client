package com.quare.bibleplanner.wear.today

import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.WatchDeviceRule
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.reading
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.math.sqrt
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/*
 * Why: the kicker is the first line of the page, where a round watch is at its narrowest, so it is checked in every language
 * on the smallest and the largest watch.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
internal class WearKickerTest(
    private val languageTag: String,
    private val screenSize: Int,
    private val fontScale: Float,
) : WearScreenTest() {
    @get:Rule(order = Rule.DEFAULT_ORDER - 1)
    val device = WatchDeviceRule(
        languageTag = languageTag,
        screenQualifiers = "w${screenSize}dp-h${screenSize}dp-small-notlong-round-watch-xhdpi",
    )

    @Test
    fun `GIVEN any reading WHEN it is drawn THEN no text is cut and the buttons stay apart`() {
        // Given
        val modes = listOf(PlanMode.New, PlanMode.OnTrack, PlanMode.Behind, PlanMode.Ahead)
        val drawnMode = mutableStateOf<PlanMode>(modes.first())
        setScreen(fontScale) {
            // Why: a new screen for each, as one that already scrolled keeps its button's size.
            key(drawnMode.value) {
                WearTodayScreen(
                    uiState = reading(drawnMode.value),
                    nowPlaying = null,
                    onEvent = {},
                    onNowPlayingClick = {},
                )
            }
        }

        modes.forEach { mode ->
            // When
            drawnMode.value = mode
            compose.waitForIdle()

            // Then
            val kicker = getString(mode.toKickerRes())
            assertFitsRoundScreen(kicker)
            assertClearsTheClock(kicker)
            assertIsWhole(getString(R.string.wear_read))
            assertIsWhole(getString(R.string.wear_listen))
            val button = getString(R.string.wear_mark_as_read_short)
            assertIsWhole(button)
            assertKeepsItsText(button)
            assertTrue(getButtonBounds(getString(R.string.wear_listen)).bottom < getButtonBounds(button).top)
        }
    }

    // Why: the clock is curved, so its ends hang lower than its middle, and it paints a background over what is under it.
    private fun assertClearsTheClock(text: String) {
        val radius = screenSize / 2f
        val clockInnerRadius = radius - CLOCK_EDGE_PADDING - CLOCK_LINE_HEIGHT * fontScale
        val clockHalfWidth = CLOCK_HALF_WIDTH * fontScale
        val clockBottom = radius - sqrt(clockInnerRadius * clockInnerRadius - clockHalfWidth * clockHalfWidth)
        val lettersTop = getBounds(text).top.value + SPACE_ABOVE_CAPITALS * fontScale
        assertTrue(
            actual = lettersTop >= clockBottom - 1f,
            message = "\"$text\" starts at $lettersTop dp and the clock ends at $clockBottom dp",
        )
    }

    private fun assertIsWhole(text: String) {
        val layout = getTextLayout(text)
        assertEquals(
            expected = 1,
            actual = layout.lineCount,
            message = "\"$text\" takes more than one line",
        )
        assertFalse(
            actual = layout.isLineEllipsized(0),
            message = "\"$text\" is shortened",
        )
    }

    private fun getString(id: Int): String = RuntimeEnvironment.getApplication().getString(id)

    companion object {
        // Why: the measures of the library's TimeText, and of the "16:53" of a 24-hour clock.
        private const val CLOCK_EDGE_PADDING = 2f
        private const val CLOCK_LINE_HEIGHT = 18f
        private const val CLOCK_HALF_WIDTH = 21f
        private const val SPACE_ABOVE_CAPITALS = 2.5f

        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, {1} dp, text at {2}")
        fun parameters(): List<Array<Any>> = listOf("en-US", "pt-BR", "es").flatMap { languageTag ->
            listOf(192, 227).flatMap { screenSize ->
                listOf(1f, 1.24f).map { fontScale -> arrayOf(languageTag, screenSize, fontScale) }
            }
        }
    }
}
