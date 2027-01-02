package com.quare.bibleplanner.widget

import android.app.Application
import com.quare.bibleplanner.core.model.plan.PlanMode
import com.quare.bibleplanner.core.model.theme.ContrastType
import com.quare.bibleplanner.core.model.theme.Theme
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState
import com.quare.bibleplanner.core.utils.locale.Language
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [35],
    application = Application::class,
    qualifiers = "en-rUS",
)
internal class ObserveTodayWidgetUiStateTest {
    private val testScope = TestScope(UnconfinedTestDispatcher())
    private val reading = MutableStateFlow(dueReading(PlanMode.OnTrack))
    private val language = MutableStateFlow(Language.ENGLISH)
    private val theme = MutableStateFlow(Theme.SYSTEM)
    private val contrastType = MutableStateFlow(ContrastType.Standard)
    private val isDynamic = MutableStateFlow(false)
    private val initialLook = TodayWidgetLook(
        theme = Theme.SYSTEM,
        contrastType = ContrastType.Standard,
        isDynamic = false,
    )
    private val states = mutableListOf<TodayWidgetUiState>()

    // As in the app, the date is read only when the collection starts.
    private var isPastMidnight = false
    private lateinit var observeTodayWidgetUiState: ObserveTodayWidgetUiState

    @BeforeTest
    fun setUp() {
        observeTodayWidgetUiState = ObserveTodayWidgetUiState(
            observeTodayReadingDays = {
                val isOverdue = isPastMidnight
                reading.map { due ->
                    val readingOfDate = if (isOverdue) due.copy(mode = PlanMode.Behind) else due
                    val today = readingDay(
                        reading = readingOfDate,
                        planProgress = 0.25,
                    )
                    val tomorrow = readingDay(
                        reading = due.copy(mode = PlanMode.Behind),
                        planProgress = 0.25,
                    )
                    listOf(today, tomorrow)
                }
            },
            getThemeOptionFlow = { theme },
            getContrastTypeFlow = { contrastType },
            getIsDynamicColorsEnabledFlow = { isDynamic },
            getAppLanguageFlow = { language },
            contentMapper = TodayWidgetContentMapper(RuntimeEnvironment.getApplication()),
        )
        testScope.backgroundScope.launch { observeTodayWidgetUiState().collect(states::add) }
    }

    @Test
    fun `GIVEN a day to read WHEN observing THEN draws the one of today with the chosen look`() = testScope.runTest {
        // When
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(TodayReadingState.DUE),
            actual = states.map { state -> state.content.state },
        )
        assertEquals(
            expected = listOf(initialLook),
            actual = states.map { state -> state.look },
        )
    }

    @Test
    fun `GIVEN a day drawn WHEN the next one is to be read THEN draws it`() = testScope.runTest {
        // When
        reading.value = reading.value.copy(dayIndex = 11)
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("Day 10 of 364", "Day 11 of 364"),
            actual = states.map { state -> state.content.detail },
        )
    }

    @Test
    fun `GIVEN a day drawn WHEN the app language changes THEN draws it in the new one`() = testScope.runTest {
        // When
        language.value = Language.PORTUGUESE_BRAZIL
        runCurrent()

        // Then
        assertEquals(
            expected = listOf("Today’s reading", "Leitura de hoje"),
            actual = states.map { state -> state.content.title },
        )
    }

    @Test
    fun `GIVEN a day drawn WHEN the theme changes THEN draws it in the new one`() = testScope.runTest {
        // When
        theme.value = Theme.DARK
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(initialLook, initialLook.copy(theme = Theme.DARK)),
            actual = states.map { state -> state.look },
        )
    }

    @Test
    fun `GIVEN a day drawn WHEN the contrast changes THEN draws it in the new one`() = testScope.runTest {
        // When
        contrastType.value = ContrastType.High
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(initialLook, initialLook.copy(contrastType = ContrastType.High)),
            actual = states.map { state -> state.look },
        )
    }

    @Test
    fun `GIVEN a day drawn WHEN the dynamic colors are turned on THEN draws it with them`() = testScope.runTest {
        // When
        isDynamic.value = true
        runCurrent()

        // Then
        assertEquals(
            expected = listOf(initialLook, initialLook.copy(isDynamic = true)),
            actual = states.map { state -> state.look },
        )
    }

    @Test
    fun `GIVEN a day drawn WHEN only what is not drawn changes THEN stays quiet`() = testScope.runTest {
        // When
        reading.value = reading.value.copy(streakDays = 5)
        runCurrent()

        // Then
        assertEquals(
            expected = 1,
            actual = states.size,
        )
    }

    @Test
    fun `GIVEN a day drawn before midnight WHEN told that the date changed THEN draws it as overdue`() =
        testScope.runTest {
            // When
            isPastMidnight = true
            observeTodayWidgetUiState.onDateChanged()
            runCurrent()

            // Then
            assertEquals(
                expected = listOf(TodayReadingState.DUE, TodayReadingState.LATE),
                actual = states.map { state -> state.content.state },
            )
        }

    @Test
    fun `GIVEN a day drawn WHEN a new date changes nothing in it THEN stays quiet`() = testScope.runTest {
        // When
        observeTodayWidgetUiState.onDateChanged()
        runCurrent()

        // Then
        assertEquals(
            expected = 1,
            actual = states.size,
        )
    }
}
