package com.quare.bibleplanner.windows.bridge.screen.study

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DayStudyNavRoute
import com.quare.bibleplanner.core.model.route.LoginWarningNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.feature.daystudy.presentation.model.DayStudyUiAction
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class FollowDayStudyActionTest {
    private val dayRoute = DayNavRoute(
        dayNumber = 2,
        weekNumber = 5,
        readingPlanType = "BOOKS",
    )
    private lateinit var navigator: Navigator
    private lateinit var commands: List<NavigationCommand>

    @Test
    fun `GIVEN a study to open WHEN following the action THEN goes to the study of that day`() = runTest {
        // Given
        prepareScenario()

        // When
        navigator.follow(
            action = DayStudyUiAction.NavigateToStudy,
            route = dayRoute,
        )
        runCurrent()

        // Then
        assertEquals(
            listOf<NavigationCommand>(
                NavigationCommand.Navigate(
                    DayStudyNavRoute(
                        dayNumber = 2,
                        weekNumber = 5,
                        readingPlanType = "BOOKS",
                    ),
                ),
            ),
            commands,
        )
    }

    @Test
    fun `GIVEN a logged out user WHEN following the action THEN goes to the login warning of the day study`() =
        runTest {
            // Given
            prepareScenario()

            // When
            navigator.follow(
                action = DayStudyUiAction.NavigateToLoginWarning,
                route = dayRoute,
            )
            runCurrent()

            // Then
            assertEquals(
                listOf<NavigationCommand>(NavigationCommand.Navigate(LoginWarningNavRoute(reason = "day_study"))),
                commands,
            )
        }

    @Test
    fun `GIVEN a study only Pro can generate WHEN following the action THEN goes to the paywall of the day study`() =
        runTest {
            // Given
            prepareScenario()

            // When
            navigator.follow(
                action = DayStudyUiAction.NavigateToPaywall,
                route = dayRoute,
            )
            runCurrent()

            // Then
            assertEquals(
                listOf<NavigationCommand>(
                    NavigationCommand.Navigate(PaywallNavRoute(PaywallEntrySource.DAY_STUDY)),
                ),
                commands,
            )
        }

    @Test
    fun `GIVEN the notices WHEN following the actions THEN navigates nowhere`() = runTest {
        // Given
        prepareScenario()
        val actions = listOf(
            DayStudyUiAction.ShowOffline,
            DayStudyUiAction.ShowWaitForGenerations(count = 2),
        )

        // When
        actions.forEach { action ->
            navigator.follow(
                action = action,
                route = dayRoute,
            )
        }
        runCurrent()

        // Then
        assertEquals(emptyList(), commands)
    }

    private fun TestScope.prepareScenario() {
        navigator = Navigator()
        commands = mutableListOf<NavigationCommand>().also { collected ->
            backgroundScope.launch { navigator.commands.collect { command -> collected += command } }
        }
    }
}
