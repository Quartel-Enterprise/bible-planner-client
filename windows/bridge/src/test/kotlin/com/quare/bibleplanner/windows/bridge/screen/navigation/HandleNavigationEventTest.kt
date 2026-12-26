package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals

internal class HandleNavigationEventTest {
    private val dayRoute = DayNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "BOOKS",
    )
    private val backStack = AppBackStack()
    private val routeRegistry = RouteRegistry()
    private val handleNavigationEvent = HandleNavigationEvent(
        backStack = backStack,
        routeRegistry = routeRegistry,
    )

    @Test
    fun `GIVEN an entry on top WHEN closing it THEN it leaves the stack`() {
        // Given
        backStack.restore(listOf(MainNavRoute, dayRoute))
        val id = routeRegistry.update(backStack.entries.value).last()

        // When
        handleNavigationEvent(NavigationEvent.Close(id))

        // Then
        assertEquals(listOf(MainNavRoute), backStack.entries.value)
    }

    @Test
    fun `GIVEN another entry reached the top WHEN closing the one below THEN the top stays`() {
        // Given
        backStack.restore(listOf(MainNavRoute, dayRoute, DeleteAllProgressNavRoute))
        val dayId = routeRegistry.update(backStack.entries.value)[1]

        // When
        handleNavigationEvent(NavigationEvent.Close(dayId))

        // Then
        assertEquals(listOf(MainNavRoute, DeleteAllProgressNavRoute), backStack.entries.value)
    }

    @Test
    fun `GIVEN an entry that already left WHEN closing it THEN the stack stays as it is`() {
        // Given
        val dayId = routeRegistry.update(listOf(MainNavRoute, dayRoute)).last()
        backStack.restore(listOf(MainNavRoute, DeleteAllProgressNavRoute))
        routeRegistry.update(backStack.entries.value)

        // When
        handleNavigationEvent(NavigationEvent.Close(dayId))

        // Then
        assertEquals(listOf(MainNavRoute, DeleteAllProgressNavRoute), backStack.entries.value)
    }
}
