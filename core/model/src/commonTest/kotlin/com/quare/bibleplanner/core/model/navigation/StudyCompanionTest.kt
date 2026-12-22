package com.quare.bibleplanner.core.model.navigation

import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.ReadNavRoute
import com.quare.bibleplanner.core.model.route.ThemeNavRoute
import com.quare.bibleplanner.core.model.route.VerseSelectionNavRoute
import com.quare.bibleplanner.core.model.route.toChapterStudyCompanion
import com.quare.bibleplanner.core.model.route.toDayStudyNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals

internal class StudyCompanionTest {
    private val mainRoute: NavKey = MainNavRoute
    private val themeRoute: NavKey = ThemeNavRoute
    private val selectionRoute: NavKey = VerseSelectionNavRoute
    private val dayRoute = DayNavRoute(
        dayNumber = 1,
        weekNumber = 1,
        readingPlanType = "chronological",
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
    private val genesisCompanionRoute = genesisReadRoute.toChapterStudyCompanion()
    private val exodusCompanionRoute = exodusReadRoute.toChapterStudyCompanion()
    private val genesisOpenedStudyRoute = genesisCompanionRoute.copy(isCompanion = false)

    @Test
    fun `GIVEN a companion under a verse selection WHEN no pane shows THEN drops it and keeps the selection`() {
        // Given
        val routes = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, selectionRoute)

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = false)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, selectionRoute), result)
    }

    @Test
    fun `GIVEN a companion under a selection and a sheet WHEN no pane shows THEN keeps both in order`() {
        // Given
        val routes = listOf(mainRoute, genesisReadRoute, genesisCompanionRoute, selectionRoute, themeRoute)

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = false)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, selectionRoute, themeRoute), result)
    }

    @Test
    fun `GIVEN two readers with their companions WHEN no pane shows THEN drops both companions`() {
        // Given
        val routes = listOf(
            mainRoute,
            genesisReadRoute,
            genesisCompanionRoute,
            exodusReadRoute,
            exodusCompanionRoute,
        )

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = false)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, exodusReadRoute), result)
    }

    @Test
    fun `GIVEN a study opened by hand under a sheet WHEN no pane shows THEN keeps it`() {
        // Given
        val routes = listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute, themeRoute)

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = false)

        // Then
        assertEquals(routes, result)
    }

    @Test
    fun `GIVEN a study opened by hand under a selection WHEN the pane is closing THEN drops only the study`() {
        // Given
        val routes = listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute, selectionRoute)

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = true)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, selectionRoute), result)
    }

    @Test
    fun `GIVEN a study opened by hand over an older reader WHEN the pane of a newer reader is closing THEN keeps it`() {
        // Given
        val routes = listOf(
            mainRoute,
            genesisReadRoute,
            genesisOpenedStudyRoute,
            exodusReadRoute,
            exodusCompanionRoute,
        )

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = true)

        // Then
        assertEquals(listOf(mainRoute, genesisReadRoute, genesisOpenedStudyRoute, exodusReadRoute), result)
    }

    @Test
    fun `GIVEN chapter studies with no reader right under them WHEN the pane is closing THEN keeps them`() {
        // Given
        val routes = listOf(
            mainRoute,
            genesisOpenedStudyRoute,
            genesisReadRoute,
            selectionRoute,
            genesisCompanionRoute,
        )

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = true)

        // Then
        assertEquals(routes, result)
    }

    @Test
    fun `GIVEN a chapter study at the bottom of the stack WHEN the pane is closing THEN keeps it`() {
        // Given
        val routes = listOf(genesisCompanionRoute, themeRoute)

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = true)

        // Then
        assertEquals(routes, result)
    }

    @Test
    fun `GIVEN a day study over its day WHEN the pane is closing THEN keeps it`() {
        // Given
        val routes = listOf(mainRoute, dayRoute, dayStudyRoute)

        // When
        val result = routes.toStackWithoutHiddenStudies(isClosingStudyPane = true)

        // Then
        assertEquals(routes, result)
    }
}
