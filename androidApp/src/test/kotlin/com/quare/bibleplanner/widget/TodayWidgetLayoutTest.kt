package com.quare.bibleplanner.widget

import android.app.Application
import androidx.glance.appwidget.testing.unit.GlanceAppWidgetUnitTest
import androidx.glance.appwidget.testing.unit.runGlanceAppWidgetUnitTest
import androidx.glance.testing.unit.hasContentDescriptionEqualTo
import androidx.glance.testing.unit.hasTextEqualTo
import com.quare.bibleplanner.core.model.plan.PlanDayLocationModel
import com.quare.bibleplanner.core.model.plan.ReadingPlanType
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
)
internal class TodayWidgetLayoutTest {
    @Test
    fun `GIVEN a day to read WHEN drawing one row of the grid THEN shows the reading and a button without words`() =
        runGlanceAppWidgetUnitTest {
            // Given
            prepareScenario(size = TodayWidgetSize.STRIP)

            // When
            drawWidget(isDue = true)

            // Then
            onNode(hasTextEqualTo(HEADLINE)).assertExists()
            onNode(hasContentDescriptionEqualTo(MARK_AS_READ)).assertExists()
            onNode(hasTextEqualTo(DETAIL)).assertDoesNotExist()
        }

    @Test
    fun `GIVEN a day to read WHEN drawing the small square THEN shows its number and a button without words`() =
        runGlanceAppWidgetUnitTest {
            // Given
            prepareScenario(size = TodayWidgetSize.SQUARE)

            // When
            drawWidget(isDue = true)

            // Then
            onNode(hasTextEqualTo(HEADLINE)).assertExists()
            onNode(hasTextEqualTo(DETAIL)).assertExists()
            onNode(hasContentDescriptionEqualTo(MARK_AS_READ)).assertExists()
        }

    @Test
    fun `GIVEN a day to read WHEN drawing the wide card THEN the button says what it does`() =
        runGlanceAppWidgetUnitTest {
            // Given
            prepareScenario(size = TodayWidgetSize.WIDE)

            // When
            drawWidget(isDue = true)

            // Then
            onNode(hasTextEqualTo(MARK_AS_READ)).assertExists()
            onNode(hasTextEqualTo(PROGRESS)).assertDoesNotExist()
        }

    @Test
    fun `GIVEN a day to read WHEN drawing the large card THEN shows the progress of the plan too`() =
        runGlanceAppWidgetUnitTest {
            // Given
            prepareScenario(size = TodayWidgetSize.LARGE)

            // When
            drawWidget(isDue = true)

            // Then
            onNode(hasTextEqualTo(MARK_AS_READ)).assertExists()
            onNode(hasTextEqualTo(PROGRESS)).assertExists()
        }

    @Test
    fun `GIVEN nothing left to read today WHEN drawing it THEN has no button`() = runGlanceAppWidgetUnitTest {
        // Given
        prepareScenario(size = TodayWidgetSize.LARGE)

        // When
        drawWidget(isDue = false)

        // Then
        onNode(hasTextEqualTo(HEADLINE)).assertExists()
        onNode(hasTextEqualTo(MARK_AS_READ)).assertDoesNotExist()
    }

    private fun GlanceAppWidgetUnitTest.drawWidget(isDue: Boolean) {
        provideComposable {
            TodayWidgetLayout(
                content = TodayWidgetContent(
                    state = if (isDue) TodayReadingState.DUE else TodayReadingState.UP_TO_DATE,
                    title = "Today's reading",
                    headline = HEADLINE,
                    detail = DETAIL,
                    progress = 0.25f,
                    progressText = PROGRESS,
                    markAsReadText = MARK_AS_READ,
                    dayToRead = PlanDayLocationModel(
                        weekNumber = 1,
                        dayNumber = 1,
                        readingPlanType = ReadingPlanType.CHRONOLOGICAL,
                    ).takeIf { isDue },
                ),
            )
        }
    }

    private fun GlanceAppWidgetUnitTest.prepareScenario(size: TodayWidgetSize) {
        setContext(RuntimeEnvironment.getApplication())
        setAppWidgetSize(size.minSize)
    }

    private companion object {
        const val HEADLINE = "Genesis 1-3"
        const val DETAIL = "Day 1 of 364"
        const val PROGRESS = "25% of the plan"
        const val MARK_AS_READ = "Mark as read"
    }
}
