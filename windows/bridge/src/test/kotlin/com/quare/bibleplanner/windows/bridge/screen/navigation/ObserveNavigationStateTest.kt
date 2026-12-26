package com.quare.bibleplanner.windows.bridge.screen.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteNotesRoute
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class ObserveNavigationStateTest {
    private val dayRoute = DayNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "BOOKS",
    )
    private val deleteNotesRoute = DeleteNotesRoute(
        readingPlanType = "BOOKS",
        week = 1,
        day = 2,
    )
    private val loginRoute = LoginNavRoute(notifyResultViaSnackbar = false)
    private val paywallRoute = PaywallNavRoute(PaywallEntrySource.NOTES_LIMIT)
    private val states = mutableListOf<NavigationState>()
    private lateinit var backStack: AppBackStack
    private lateinit var routeRegistry: RouteRegistry

    @Test
    fun `GIVEN drawn entries WHEN observing THEN emits them bottom to top with ids that open them`() = runTest {
        // Given
        prepareScenario(routes = listOf(MainNavRoute, dayRoute, deleteNotesRoute))

        // When
        runCurrent()

        // Then
        val routes = states.single().routes
        assertEquals(listOf(RouteKind.Main, RouteKind.Day, RouteKind.DeleteNotes), routes.map(RouteState::kind))
        assertEquals(
            listOf(MainNavRoute, dayRoute, deleteNotesRoute),
            routes.map { route -> routeRegistry.requireRoute(route.id) },
        )
    }

    @Test
    fun `GIVEN an observed stack WHEN a drawn route opens THEN it is added over the same entries`() = runTest {
        // Given
        prepareScenario(routes = listOf(MainNavRoute))
        runCurrent()

        // When
        navigate(dayRoute)
        runCurrent()

        // Then
        assertEquals(2, states.size)
        assertEquals(states.first().routes, states.last().routes.dropLast(1))
        assertEquals(
            RouteKind.Day,
            states
                .last()
                .routes
                .last()
                .kind,
        )
    }

    @Test
    fun `GIVEN an observed stack WHEN going back THEN the closed entry leaves and the rest keep their ids`() = runTest {
        // Given
        prepareScenario(routes = listOf(MainNavRoute, dayRoute))
        runCurrent()

        // When
        backStack.navigateBack()
        runCurrent()

        // Then
        assertEquals(states.first().routes.dropLast(1), states.last().routes)
    }

    @Test
    fun `GIVEN a drawn screen WHEN an undrawn route opens over it THEN it leaves and the screens are untouched`() =
        runTest {
            // Given
            prepareScenario(routes = listOf(MainNavRoute, dayRoute))
            runCurrent()

            // When
            navigate(loginRoute)
            runCurrent()

            // Then
            assertEquals(listOf(MainNavRoute, dayRoute), backStack.entries.value)
            assertEquals(1, states.distinct().size)
        }

    @Test
    fun `GIVEN undrawn routes piled on top WHEN observing THEN all of them leave`() = runTest {
        // Given
        prepareScenario(routes = listOf(MainNavRoute, loginRoute, paywallRoute))

        // When
        runCurrent()

        // Then
        assertEquals(listOf<NavKey>(MainNavRoute), backStack.entries.value)
        assertEquals(listOf(RouteKind.Main), states.single().routes.map(RouteState::kind))
    }

    @Test
    fun `GIVEN an undrawn route WHEN a drawn one covers it before it is seen THEN the drawn one stays`() = runTest {
        // Given
        prepareScenario(routes = listOf(MainNavRoute))
        runCurrent()
        navigate(loginRoute)

        // When
        navigate(dayRoute)
        runCurrent()

        // Then
        assertEquals(dayRoute, backStack.entries.value.last())
        assertEquals(listOf(RouteKind.Main, RouteKind.Day), states.last().routes.map(RouteState::kind))
        assertEquals(
            dayRoute,
            routeRegistry.requireRoute(
                states
                    .last()
                    .routes
                    .last()
                    .id,
            ),
        )
    }

    @Test
    fun `GIVEN an undrawn route under a drawn one WHEN the drawn one closes THEN the undrawn one leaves too`() =
        runTest {
            // Given
            prepareScenario(routes = listOf(MainNavRoute, loginRoute, dayRoute))
            runCurrent()

            // When
            backStack.navigateBack()
            runCurrent()

            // Then
            assertEquals(listOf<NavKey>(MainNavRoute), backStack.entries.value)
            assertEquals(states.first().routes.take(1), states.last().routes)
        }

    private fun navigate(route: NavKey) {
        backStack.execute(NavigationCommand.Navigate(route))
    }

    private fun TestScope.prepareScenario(routes: List<NavKey>) {
        backStack = AppBackStack().apply { restore(routes) }
        routeRegistry = RouteRegistry()
        val observeNavigationState = ObserveNavigationState(
            backStack = backStack,
            routeRegistry = routeRegistry,
        )
        backgroundScope.launch { observeNavigationState().collect(states::add) }
    }
}
