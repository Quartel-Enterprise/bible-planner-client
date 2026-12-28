package com.quare.bibleplanner.wear.today

import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.WearScreenTest
import com.quare.bibleplanner.wear.passage
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.util.Locale

/*
 * Why: the kicker is the first line of the page, where a round watch is at its narrowest, so it is checked in every language
 * on the smallest and the largest watch.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
internal class WearOverdueKickerTest(
    private val language: String,
    private val screenSize: Int,
    private val fontScale: Float,
) : WearScreenTest() {
    // Why: before the compose rule, which starts its activity with the qualifiers it finds.
    @get:Rule(order = Rule.DEFAULT_ORDER - 1)
    val watch = object : TestWatcher() {
        private val defaultLocale = Locale.getDefault()

        override fun starting(description: Description) {
            RuntimeEnvironment.setQualifiers(
                "$language-w${screenSize}dp-h${screenSize}dp-small-notlong-round-watch-xhdpi",
            )
            // Why: the books' names follow the JVM's language, which the qualifiers don't change.
            Locale.setDefault(Locale.forLanguageTag(language.replace("-r", "-")))
        }

        override fun finished(description: Description) {
            Locale.setDefault(defaultLocale)
        }
    }

    @Test
    fun `GIVEN an overdue reading WHEN it is drawn THEN the edge cuts no letter and the button keeps its text`() {
        // Given
        setScreen(fontScale) {
            WearTodayScreen(
                uiState = overdueReading,
                onEvent = {},
            )
        }

        // When
        compose.waitForIdle()

        // Then
        assertFitsRoundScreen(getString(R.string.wear_kicker_behind))
        assertKeepsItsText(getString(R.string.wear_mark_as_read_short))
    }

    private val overdueReading = WatchTodayUiState.Reading(
        mode = PlanMode.Behind,
        day = PlanDayLocationModel(
            dayNumber = 3,
            weekNumber = 13,
            readingPlanType = ReadingPlanType.CHRONOLOGICAL,
        ),
        dayIndex = 87,
        totalDays = 365,
        passages = listOf(passage(chapterNumber = 3)),
        streakDays = 12,
        queuedMarks = null,
    )

    private fun getString(id: Int): String = RuntimeEnvironment.getApplication().getString(id)

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}, {1} dp, text at {2}")
        fun parameters(): List<Array<Any>> = listOf("en-rUS", "pt-rBR", "es").flatMap { language ->
            listOf(192, 227).flatMap { screenSize ->
                listOf(1f, 1.24f).map { fontScale -> arrayOf(language, screenSize, fontScale) }
            }
        }
    }
}
