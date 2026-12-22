package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class AppBackStackTest {
    private val mainRoute: NavKey = MainNavRoute
    private val themeRoute: NavKey = ThemeNavRoute
    private val logoutRoute: NavKey = LogoutNavRoute
    private val selectionRoute: NavKey = VerseSelectionNavRoute
    private val readRoute = ReadNavRoute(
        bookId = "GEN",
        chapterNumber = 1,
        isChapterRead = false,
        isFromBookDetails = false,
        targetVerseNumbers = emptyList(),
    )
    private val companionRoute = readRoute.toChapterStudyCompanion()
    private val openedStudyRoute = companionRoute.copy(isCompanion = false)

    private lateinit var appBackStack: AppBackStack

    @Test
    fun `GIVEN a new back stack WHEN reading entries THEN holds only the initial route`() {
        // Given
        prepareScenario()

        // When
        val entries = appBackStack.entries.value

        // Then
        assertEquals(listOf(mainRoute), entries)
        assertFalse(appBackStack.canNavigateForward.value)
        assertFalse(appBackStack.hasStudyCompanionOnTop)
    }

    @Test
    fun `GIVEN navigate commands WHEN following them THEN publishes the pushed routes`() = runTest {
        // Given
        prepareScenario()

        // When
        appBackStack.follow(
            flowOf(
                NavigationCommand.Navigate(themeRoute),
                NavigationCommand.NavigateReplacingTop(logoutRoute),
            ),
        )

        // Then
        assertEquals(listOf(mainRoute, logoutRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a pushed route WHEN navigating back THEN pops it and enables forward`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))

        // When
        appBackStack.execute(NavigationCommand.NavigateBack)

        // Then
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
        assertTrue(appBackStack.canNavigateForward.value)
    }

    @Test
    fun `GIVEN the route on top WHEN navigating back from it THEN pops it`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))

        // When
        appBackStack.execute(NavigationCommand.NavigateBackFrom(themeRoute))

        // Then
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN another route on top WHEN navigating back from a route below THEN keeps the stack`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))
        appBackStack.execute(NavigationCommand.Navigate(logoutRoute))

        // When
        appBackStack.execute(NavigationCommand.NavigateBackFrom(themeRoute))

        // Then
        assertEquals(listOf(mainRoute, themeRoute, logoutRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a back command queued before it WHEN navigating back from the popped route THEN pops only once`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))
        appBackStack.execute(NavigationCommand.Navigate(logoutRoute))
        appBackStack.execute(NavigationCommand.NavigateBack)

        // When
        appBackStack.execute(NavigationCommand.NavigateBackFrom(logoutRoute))

        // Then
        assertEquals(listOf(mainRoute, themeRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a route already popped WHEN navigating back from it THEN keeps the stack`() {
        // Given
        prepareScenario()

        // When
        appBackStack.execute(NavigationCommand.NavigateBackFrom(themeRoute))

        // Then
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a covered route WHEN closing it THEN keeps what covers it and drops the forward history`() {
        // Given
        val appBackStack = AppBackStack()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))
        appBackStack.execute(NavigationCommand.Navigate(logoutRoute))
        appBackStack.navigateBack()
        appBackStack.navigateForward()

        // When
        appBackStack.execute(NavigationCommand.Close(themeRoute))

        // Then
        assertEquals(listOf(mainRoute, logoutRoute), appBackStack.entries.value)
        assertFalse(appBackStack.canNavigateForward.value)
    }

    @Test
    fun `GIVEN a route on top WHEN closing it THEN pops it as back does`() {
        // Given
        val appBackStack = AppBackStack()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))

        // When
        appBackStack.execute(NavigationCommand.Close(themeRoute))

        // Then
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
        assertTrue(appBackStack.canNavigateForward.value)
    }

    @Test
    fun `GIVEN a route already popped WHEN closing it THEN keeps the stack and the forward history`() {
        // Given
        val appBackStack = AppBackStack()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))
        appBackStack.navigateBack()

        // When
        appBackStack.execute(NavigationCommand.Close(themeRoute))

        // Then
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
        assertTrue(appBackStack.canNavigateForward.value)
    }

    @Test
    fun `GIVEN a popped route WHEN navigating forward THEN pushes it again and disables forward`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))
        appBackStack.navigateBack()

        // When
        appBackStack.navigateForward()

        // Then
        assertEquals(listOf(mainRoute, themeRoute), appBackStack.entries.value)
        assertFalse(appBackStack.canNavigateForward.value)
    }

    @Test
    fun `GIVEN two routes WHEN replacing one THEN swaps it in place`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))

        // When
        appBackStack.execute(
            NavigationCommand.NavigateReplacing(
                current = themeRoute,
                route = logoutRoute,
            ),
        )

        // Then
        assertEquals(listOf(mainRoute, logoutRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN saved routes WHEN restoring THEN replaces the stack and clears the forward history`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(logoutRoute))
        appBackStack.navigateBack()

        // When
        appBackStack.restore(listOf(mainRoute, themeRoute))

        // Then
        assertEquals(listOf(mainRoute, themeRoute), appBackStack.entries.value)
        assertFalse(appBackStack.canNavigateForward.value)
    }

    @Test
    fun `GIVEN an empty list WHEN restoring THEN keeps the current stack`() {
        // Given
        prepareScenario()
        appBackStack.execute(NavigationCommand.Navigate(themeRoute))

        // When
        appBackStack.restore(emptyList())

        // Then
        assertEquals(listOf(mainRoute, themeRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN no reader on top WHEN the study pane shows THEN stores it and keeps the stack`() {
        // Given
        prepareScenario()

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // Then
        assertTrue(appBackStack.isStudyPaneShown)
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a reader on top WHEN the study pane shows THEN adds the study of its chapter`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute, companionRoute), appBackStack.entries.value)
        assertTrue(appBackStack.hasStudyCompanionOnTop)
    }

    @Test
    fun `GIVEN the pane already showing the study WHEN updating the layout again THEN adds no second study`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute))
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute, companionRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a study opened by hand on top WHEN the study pane shows THEN leaves it alone`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, openedStudyRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute, openedStudyRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a verse selection over the reader WHEN the study pane shows THEN keeps the stack as it is`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, selectionRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute, selectionRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN no pane and a reader on top WHEN updating the layout THEN adds no study`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute), appBackStack.entries.value)
        assertFalse(appBackStack.isStudyPaneShown)
    }

    @Test
    fun `GIVEN a companion on top WHEN updating the layout with no pane THEN drops it`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, companionRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a companion under a verse selection WHEN updating the layout with no pane THEN keeps the selection`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, companionRoute, selectionRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute, selectionRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a study opened by hand WHEN updating the layout with no pane THEN keeps it`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, openedStudyRoute))

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = false,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute, openedStudyRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN a companion in the pane WHEN the pane is closing THEN drops it`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute))
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = true,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute), appBackStack.entries.value)
        assertFalse(appBackStack.isStudyPaneShown)
    }

    @Test
    fun `GIVEN a study opened by hand in the pane WHEN the pane is closing THEN drops it`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, openedStudyRoute))
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // When
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = true,
        )

        // Then
        assertEquals(listOf(mainRoute, readRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN the pane showing WHEN navigating back THEN leaves the study and its reader together`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute))
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // When
        appBackStack.navigateBack()

        // Then
        assertEquals(listOf(mainRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN the pane showing under a verse selection WHEN navigating back THEN ends only the selection`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, companionRoute, selectionRoute))
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )

        // When
        appBackStack.navigateBack()

        // Then
        assertEquals(listOf(mainRoute, readRoute, companionRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN no pane and a study opened by hand WHEN navigating back THEN pops only the study`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, readRoute, openedStudyRoute))

        // When
        appBackStack.navigateBack()

        // Then
        assertEquals(listOf(mainRoute, readRoute), appBackStack.entries.value)
    }

    @Test
    fun `GIVEN the pane closed again WHEN navigating back THEN pops the reader alone`() {
        // Given
        prepareScenario(routes = listOf(mainRoute, themeRoute, readRoute))
        appBackStack.updateLayout(
            isStudyPaneShown = true,
            isClosingStudyPane = false,
        )
        appBackStack.updateLayout(
            isStudyPaneShown = false,
            isClosingStudyPane = true,
        )

        // When
        appBackStack.navigateBack()

        // Then
        assertEquals(listOf(mainRoute, themeRoute), appBackStack.entries.value)
    }

    private fun prepareScenario(routes: List<NavKey> = emptyList()) {
        appBackStack = AppBackStack().apply { restore(routes) }
    }
}
