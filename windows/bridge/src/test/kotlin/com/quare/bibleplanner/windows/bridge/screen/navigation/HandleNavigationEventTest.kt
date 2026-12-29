package com.quare.bibleplanner.windows.bridge.screen.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.navigation.AppBackStack
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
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
    private val shownDestinations = mutableListOf<NavKey>()
    private val trackedEvents = mutableListOf<Pair<String, Map<String, Any>>>()
    private val handleNavigationEvent = HandleNavigationEvent(
        backStack = backStack,
        routeRegistry = routeRegistry,
        trackDestination = shownDestinations::add,
        trackEvent = { name, params -> trackedEvents += name to params },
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

    @Test
    fun `GIVEN the four tabs WHEN each is shown THEN tracks their destinations and no click`() {
        // Given
        val tabs = listOf(MainTab.Plans, MainTab.Books, MainTab.Episodes, MainTab.Profile)

        // When
        tabs.forEach { tab -> handleNavigationEvent(NavigationEvent.ShowTab(tab)) }

        // Then
        assertEquals(
            listOf<NavKey>(
                MainNavRouteDestination.Plans,
                MainNavRouteDestination.Books,
                MainNavRouteDestination.Episodes,
                MainNavRouteDestination.Profile,
            ),
            shownDestinations,
        )
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN the four tabs WHEN each is clicked THEN sends their clicks and tracks no destination`() {
        // Given
        val tabs = listOf(MainTab.Plans, MainTab.Books, MainTab.Episodes, MainTab.Profile)

        // When
        tabs.forEach { tab -> handleNavigationEvent(NavigationEvent.ClickTab(tab)) }

        // Then
        assertEquals(
            listOf("plans", "books", "episodes", "profile").map { tab ->
                "bottom_tab_clicked" to mapOf<String, Any>("tab" to tab)
            },
            trackedEvents,
        )
        assertEquals(emptyList(), shownDestinations)
    }

    @Test
    fun `GIVEN what the AI wrote in each place WHEN reporting it THEN tracks the step with only its place`() {
        // Given
        val events = listOf(
            NavigationEvent.ReportAiContent(AiContentSource.Chat, AiReportStep.Clicked),
            NavigationEvent.ReportAiContent(AiContentSource.DayStudy, AiReportStep.EmailOpened),
            NavigationEvent.ReportAiContent(AiContentSource.ChapterStudy, AiReportStep.EmailCopied),
            NavigationEvent.ReportAiContent(AiContentSource.Chat, AiReportStep.Dismissed),
        )

        // When
        events.forEach(handleNavigationEvent::invoke)

        // Then
        assertEquals(
            listOf(
                "ai_content_report_clicked" to mapOf<String, Any>("source" to "ai_chat"),
                "ai_content_report_email_opened" to mapOf<String, Any>("source" to "day_study"),
                "ai_content_report_email_copied" to mapOf<String, Any>("source" to "chapter_study"),
                "ai_content_report_dismissed" to mapOf<String, Any>("source" to "ai_chat"),
            ),
            trackedEvents,
        )
        assertEquals(emptyList(), shownDestinations)
    }
}
