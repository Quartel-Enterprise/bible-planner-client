package com.quare.bibleplanner.wear.today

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
import kotlin.test.BeforeTest

/*
 * Why: the kicker is the first line of the page, where a round watch is at its narrowest, so it is checked in every language
 * on the smallest and the largest watch.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
internal class WearOverdueKickerTest(
    private val languageTag: String,
    private val screenSize: Int,
    private val fontScale: Float,
) : WearScreenTest() {
    @get:Rule(order = Rule.DEFAULT_ORDER - 1)
    val device = WatchDeviceRule(
        languageTag = languageTag,
        screenQualifiers = "w${screenSize}dp-h${screenSize}dp-small-notlong-round-watch-xhdpi",
    )

    @BeforeTest
    fun setUp() {
        setScreen(fontScale) {
            WearTodayScreen(
                uiState = reading(PlanMode.Behind),
                onEvent = {},
            )
        }
    }

    @Test
    fun `GIVEN an overdue reading WHEN it is drawn THEN the edge cuts no letter and the button keeps its text`() {
        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen(getString(R.string.wear_kicker_behind))
        assertKeepsItsText(getString(R.string.wear_mark_as_read_short))
    }

    private fun getString(id: Int): String = RuntimeEnvironment.getApplication().getString(id)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, {1} dp, text at {2}")
        fun parameters(): List<Array<Any>> = listOf("en-US", "pt-BR", "es").flatMap { languageTag ->
            listOf(192, 227).flatMap { screenSize ->
                listOf(1f, 1.24f).map { fontScale -> arrayOf(languageTag, screenSize, fontScale) }
            }
        }
    }
}
