package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteHighlightColorNavRoute
import com.quare.bibleplanner.core.model.route.LogoutNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ReleaseNotesNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion
import com.quare.bibleplanner.core.model.route.toDayStudyNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class BackStackControllerTest {
    private val mainRoute: NavKey = MainNavRoute
    private val themeRoute: NavKey = ThemeNavRoute
    private val logoutRoute: NavKey = LogoutNavRoute
    private val releaseNotesRoute: NavKey = ReleaseNotesNavRoute
    private val dayRoute = DayNavRoute(
        dayNumber = 1,
        weekNumber = 1,
        readingPlanType = READING_PLAN_TYPE,
    )
    private val dayStudyRoute: NavKey = dayRoute.toDayStudyNavRoute()
    private val genesisReadRoute = ReadNavRoute(
        bookId = "GEN",
        chapterNumber = 1,
        isChapterRead = false,
        isFromBookDetails = false,
        targetVerseNumbers = emptyList(),
    )
    private val exodusReadRoute = genesisReadRoute.copy(bookId = "EXO")
    private val genesisCompanionRoute: NavKey = genesisReadRoute.toChapterStudyCompanion()
    private val genesisOpenedStudyRoute: NavKey = genesisReadRoute.toChapterStudyCompanion().copy(isCompanion = false)
    private val genesisTwoCompanionRoute: NavKey = genesisReadRoute.copy(chapterNumber = 2).toChapterStudyCompanion()

    private lateinit var backStackController: BackStackController
    private lateinit var backStack: MutableList<NavKey>
    private lateinit var forwardStack: MutableList<List<NavKey>>

    @Test
    fun `GIVEN a route absent from the back stack WHEN navigating THEN pushes it on top`() {
        // Given
        prepareScenario()

        // When
        backStackController.navigate(themeRoute)

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN a route already in the back stack WHEN navigating THEN keeps the back stack untouched`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute, logoutRoute))

        // When
        backStackController.navigate(themeRoute)

        // Then
        assertEquals(listOf(mainRoute, themeRoute, logoutRoute), backStack)
    }

    @Test
    fun `GIVEN a route absent from the back stack WHEN navigating or popping to it THEN pushes it on top`() {
        // Given
        prepareScenario()

        // When
        backStackController.navigateOrPopTo(themeRoute)

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN a route covered by others WHEN navigating or popping to it THEN pops what covers it`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute, logoutRoute))

        // When
        backStackController.navigateOrPopTo(themeRoute)

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN the reader on top WHEN navigating to its study companion THEN shows it beside the reader`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisCompanionRoute), backStack)
    }

    @Test
    fun `GIVEN a study companion on top WHEN navigating to the companion of another chapter THEN takes its place`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute),
            forwardStack = listOf(listOf(themeRoute)),
        )

        // When
        backStackController.navigate(genesisTwoCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisTwoCompanionRoute), backStack)
        assertEquals(listOf(listOf(themeRoute)), forwardStack)
    }

    @Test
    fun `GIVEN the same study companion on top WHEN navigating to it THEN keeps the back stack untouched`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisCompanionRoute), backStack)
    }

    @Test
    fun `GIVEN a panel over the study companion WHEN navigating to another companion THEN keeps it under the panel`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute),
        )

        // When
        backStackController.navigate(genesisTwoCompanionRoute)

        // Then
        assertEquals(
            listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute),
            backStack,
        )
    }

    @Test
    fun `GIVEN a selection right over the reader WHEN navigating to its companion THEN puts it under the selection`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, genesisReadRoute, VerseSelectionNavRoute),
            forwardStack = listOf(listOf(themeRoute)),
        )

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute), backStack)
        assertEquals(listOf(listOf(themeRoute)), forwardStack)
    }

    @Test
    fun `GIVEN a sheet over the reader WHEN navigating to its companion THEN puts it right above the reader`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, VerseSelectionNavRoute, themeRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(
            listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute, themeRoute),
            backStack,
        )
    }

    @Test
    fun `GIVEN a selection over the reader and its study WHEN navigating to that study THEN keeps the stack`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute), backStack)
    }

    @Test
    fun `GIVEN a study opened by hand in the pane WHEN navigating to the companion of its chapter THEN keeps it`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute), backStack)
    }

    @Test
    fun `GIVEN a selection over a study opened by hand WHEN navigating to the companion THEN keeps the stack`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute, VerseSelectionNavRoute),
        )

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute, VerseSelectionNavRoute), backStack)
    }

    @Test
    fun `GIVEN a selection with no reader under it WHEN navigating to a companion THEN keeps the stack untouched`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, VerseSelectionNavRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, VerseSelectionNavRoute), backStack)
    }

    @Test
    fun `GIVEN no reader on top WHEN navigating to a study companion THEN keeps the back stack untouched`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute))

        // When
        backStackController.navigate(genesisCompanionRoute)

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN pending forward entries WHEN navigating THEN drops them`() {
        // Given
        prepareScenario(forwardStack = listOf(listOf(themeRoute)))

        // When
        backStackController.navigate(logoutRoute)

        // Then
        assertEquals(emptyList(), forwardStack)
    }

    @Test
    fun `GIVEN a route already in the back stack WHEN navigating THEN keeps the forward entries`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, logoutRoute),
            forwardStack = listOf(listOf(themeRoute)),
        )

        // When
        backStackController.navigate(logoutRoute)

        // Then
        assertEquals(listOf(listOf(themeRoute)), forwardStack)
    }

    @Test
    fun `GIVEN a route different from the top WHEN navigating replacing top THEN swaps the top entry`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, themeRoute),
            forwardStack = listOf(listOf(logoutRoute)),
        )

        // When
        backStackController.navigateReplacingTop(
            route = releaseNotesRoute,
            isStudyPaneShown = false,
        )

        // Then
        assertEquals(listOf(mainRoute, releaseNotesRoute), backStack)
        assertEquals(emptyList(), forwardStack)
    }

    @Test
    fun `GIVEN the route is already the top WHEN navigating replacing top THEN keeps both stacks untouched`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, themeRoute),
            forwardStack = listOf(listOf(logoutRoute)),
        )

        // When
        backStackController.navigateReplacingTop(
            route = themeRoute,
            isStudyPaneShown = false,
        )

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
        assertEquals(listOf(listOf(logoutRoute)), forwardStack)
    }

    @Test
    fun `GIVEN the reader with its study in the pane WHEN replacing the top THEN replaces both panes`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute))

        // When
        backStackController.navigateReplacingTop(
            route = exodusReadRoute,
            isStudyPaneShown = true,
        )

        // Then
        assertEquals(listOf(mainRoute, exodusReadRoute), backStack)
    }

    @Test
    fun `GIVEN a study over the reader with no pane WHEN replacing the top THEN replaces only the study`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute))

        // When
        backStackController.navigateReplacingTop(
            route = themeRoute,
            isStudyPaneShown = false,
        )

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN the selection panel over the reader WHEN replacing the top THEN replaces the reader with it`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, VerseSelectionNavRoute))

        // When
        backStackController.navigateReplacingTop(
            route = exodusReadRoute,
            isStudyPaneShown = false,
        )

        // Then
        assertEquals(listOf(mainRoute, exodusReadRoute), backStack)
    }

    @Test
    fun `GIVEN the selection over the reader and its study in the pane WHEN replacing the top THEN replaces all`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, VerseSelectionNavRoute),
        )

        // When
        backStackController.navigateReplacingTop(
            route = exodusReadRoute,
            isStudyPaneShown = true,
        )

        // Then
        assertEquals(listOf(mainRoute, exodusReadRoute), backStack)
    }

    @Test
    fun `GIVEN the reader with its study in the pane WHEN navigating back THEN pops both panes at once`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = true)

        // Then
        assertEquals(listOf(mainRoute), backStack)
        assertEquals(listOf(listOf(genesisCompanionRoute, genesisReadRoute)), forwardStack)
    }

    @Test
    fun `GIVEN a stacked route WHEN navigating back THEN pops it into the forward stack`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(mainRoute), backStack)
        assertEquals(listOf(listOf(themeRoute)), forwardStack)
    }

    @Test
    fun `GIVEN a one-shot route on top WHEN navigating back THEN pops it without a way forward to it`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, OneShotTestRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(mainRoute), backStack)
        assertFalse(backStackController.canNavigateForward)
    }

    @Test
    fun `GIVEN earlier forward entries WHEN popping a one-shot route THEN keeps them`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, OneShotTestRoute),
            forwardStack = listOf(listOf(themeRoute)),
        )

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(listOf(themeRoute)), forwardStack)
    }

    @Test
    fun `GIVEN only the root entry WHEN navigating back THEN keeps the root and records nothing`() {
        // Given
        prepareScenario()

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(mainRoute), backStack)
        assertEquals(emptyList(), forwardStack)
    }

    @Test
    fun `GIVEN a study opened by hand in the pane WHEN navigating back THEN pops both panes at once`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = true)

        // Then
        assertEquals(listOf(mainRoute), backStack)
        assertEquals(listOf(listOf(genesisOpenedStudyRoute, genesisReadRoute)), forwardStack)
    }

    @Test
    fun `GIVEN a study opened by hand with no pane WHEN navigating back THEN pops only the study`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute), backStack)
        assertEquals(listOf(listOf(genesisOpenedStudyRoute)), forwardStack)
    }

    @Test
    fun `GIVEN a day study over its day while the study pane shows WHEN navigating back THEN returns to the day`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, dayRoute, dayStudyRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = true)

        // Then
        assertEquals(listOf(mainRoute, dayRoute), backStack)
    }

    @Test
    fun `GIVEN the verse selection on top WHEN navigating back THEN keeps it out of the forward history`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, VerseSelectionNavRoute))

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute), backStack)
        assertEquals(emptyList(), forwardStack)
        assertFalse(backStackController.canNavigateForward)
    }

    @Test
    fun `GIVEN the color removal on top WHEN navigating back THEN keeps it out of the forward history`() {
        // Given
        prepareScenario(
            backStack = listOf(
                mainRoute,
                genesisReadRoute,
                VerseSelectionNavRoute,
                DeleteHighlightColorNavRoute(colorKey = "c:200:60"),
            ),
        )

        // When
        backStackController.navigateBack(isStudyPaneShown = false)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, VerseSelectionNavRoute), backStack)
        assertEquals(emptyList(), forwardStack)
    }

    @Test
    fun `GIVEN a popped pair of panes WHEN navigating forward THEN restores them in their original order`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute))
        backStackController.navigateBack(isStudyPaneShown = true)

        // When
        backStackController.navigateForward()

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisCompanionRoute), backStack)
        assertEquals(emptyList(), forwardStack)
    }

    @Test
    fun `GIVEN several popped entries WHEN navigating forward THEN restores only the last popped one`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute, logoutRoute))
        backStackController.navigateBack(isStudyPaneShown = false)
        backStackController.navigateBack(isStudyPaneShown = false)

        // When
        backStackController.navigateForward()

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
        assertEquals(listOf(listOf(logoutRoute)), forwardStack)
    }

    @Test
    fun `GIVEN no popped entry WHEN navigating forward THEN keeps the back stack untouched`() {
        // Given
        prepareScenario()

        // When
        backStackController.navigateForward()

        // Then
        assertEquals(listOf(mainRoute), backStack)
    }

    @Test
    fun `GIVEN no popped entry WHEN checking the forward availability THEN reports it as unavailable`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute))

        // When
        val canNavigateForward = backStackController.canNavigateForward

        // Then
        assertFalse(canNavigateForward)
    }

    @Test
    fun `GIVEN a popped entry WHEN checking the forward availability THEN reports it as available`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute))
        backStackController.navigateBack(isStudyPaneShown = false)

        // When
        val canNavigateForward = backStackController.canNavigateForward

        // Then
        assertTrue(canNavigateForward)
    }

    @Test
    fun `GIVEN a route under another WHEN navigating replacing it THEN swaps it in place and keeps what is on top`() {
        // Given
        prepareScenario(
            backStack = listOf(mainRoute, genesisReadRoute, themeRoute),
            forwardStack = listOf(listOf(logoutRoute)),
        )

        // When
        backStackController.navigateReplacing(
            current = genesisReadRoute,
            route = exodusReadRoute,
        )

        // Then
        assertEquals(listOf(mainRoute, exodusReadRoute, themeRoute), backStack)
        assertTrue(forwardStack.isEmpty())
    }

    @Test
    fun `GIVEN a reader with its study beside WHEN replacing the reader THEN the study follows the new chapter`() {
        // Given
        val genesisTwoReadRoute = genesisReadRoute.copy(chapterNumber = 2)
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, themeRoute))

        // When
        backStackController.navigateReplacing(
            current = genesisReadRoute,
            route = genesisTwoReadRoute,
        )

        // Then
        assertEquals(listOf(mainRoute, genesisTwoReadRoute, genesisTwoCompanionRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN a verse selection over the reader WHEN replacing the reader THEN drops the selection`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, genesisReadRoute, VerseSelectionNavRoute, themeRoute))

        // When
        backStackController.navigateReplacing(
            current = genesisReadRoute,
            route = exodusReadRoute,
        )

        // Then
        assertEquals(listOf(mainRoute, exodusReadRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN a route absent from the back stack WHEN navigating replacing it THEN keeps the back stack untouched`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, themeRoute))

        // When
        backStackController.navigateReplacing(
            current = genesisReadRoute,
            route = exodusReadRoute,
        )

        // Then
        assertEquals(listOf(mainRoute, themeRoute), backStack)
    }

    @Test
    fun `GIVEN the replacement already stacked WHEN navigating replacing THEN keeps the back stack untouched`() {
        // Given
        prepareScenario(backStack = listOf(mainRoute, exodusReadRoute, genesisReadRoute))

        // When
        backStackController.navigateReplacing(
            current = genesisReadRoute,
            route = exodusReadRoute,
        )

        // Then
        assertEquals(listOf(mainRoute, exodusReadRoute, genesisReadRoute), backStack)
    }

    private fun prepareScenario(
        backStack: List<NavKey> = listOf(mainRoute),
        forwardStack: List<List<NavKey>> = emptyList(),
    ) {
        this.backStack = backStack.toMutableList()
        this.forwardStack = forwardStack.toMutableList()
        backStackController = BackStackController(
            backStack = this.backStack,
            forwardStack = this.forwardStack,
        )
    }

    companion object {
        private const val READING_PLAN_TYPE = "chronological"
    }
}

private data object OneShotTestRoute : NavKey, OneShotRoute
