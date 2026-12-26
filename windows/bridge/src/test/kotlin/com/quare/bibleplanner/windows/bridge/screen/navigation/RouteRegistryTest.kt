package com.quare.bibleplanner.windows.bridge.screen.navigation

import com.quare.bibleplanner.core.model.route.DayNavRoute
import com.quare.bibleplanner.core.model.route.DeleteAllProgressNavRoute
import com.quare.bibleplanner.core.model.route.EditPlanStartDateNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs

internal class RouteRegistryTest {
    private val registry = RouteRegistry()
    private val dayRoute = DayNavRoute(
        dayNumber = 2,
        weekNumber = 1,
        readingPlanType = "BOOKS",
    )

    @Test
    fun `GIVEN several entries WHEN updating THEN each one gets its own id that opens it`() {
        // Given
        val routes = listOf(MainNavRoute, dayRoute, dayRoute.copy(dayNumber = 3))

        // When
        val ids = registry.update(routes)

        // Then
        assertEquals(3, ids.distinct().size)
        assertEquals(routes, ids.map(registry::requireRoute))
    }

    @Test
    fun `GIVEN entries on the stack WHEN one is added and one removed THEN the ones that stay keep their ids`() {
        // Given
        val (mainId, dayId) = registry.update(listOf(MainNavRoute, dayRoute))
        registry.update(listOf(MainNavRoute, dayRoute, DeleteAllProgressNavRoute))

        // When
        val ids = registry.update(listOf(MainNavRoute, dayRoute))

        // Then
        assertEquals(listOf(mainId, dayId), ids)
    }

    @Test
    fun `GIVEN an entry that left WHEN it comes back THEN it gets an id that was never used`() {
        // Given
        val firstIds = registry.update(listOf(MainNavRoute, dayRoute))
        val secondIds = registry.update(listOf(MainNavRoute, EditPlanStartDateNavRoute))

        // When
        val (mainId, dayId) = registry.update(listOf(MainNavRoute, dayRoute))

        // Then
        assertEquals(firstIds.first(), mainId)
        assertFalse(dayId in firstIds + secondIds)
    }

    @Test
    fun `GIVEN an entry that left and came back WHEN requiring its old id THEN it is refused`() {
        // Given
        val oldId = registry.update(listOf(MainNavRoute, dayRoute)).last()
        registry.update(listOf(MainNavRoute))
        registry.update(listOf(MainNavRoute, dayRoute))

        // When
        val result = runCatching { registry.requireRoute(oldId) }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN an id that was never given WHEN requiring it THEN it is refused`() {
        // Given
        val unknownId = registry.update(listOf(MainNavRoute)).single() + 1

        // When
        val result = runCatching { registry.requireRoute(unknownId) }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN an entry on the stack WHEN requiring no id THEN it is refused`() {
        // Given
        registry.update(listOf(MainNavRoute))

        // When
        val result = runCatching { registry.requireRoute(null) }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }

    @Test
    fun `GIVEN an entry WHEN requiring it as its own kind THEN gets its route`() {
        // Given
        val id = registry.update(listOf(MainNavRoute, dayRoute)).last()

        // When
        val route = registry.requireRouteOf<DayNavRoute>(id)

        // Then
        assertEquals(dayRoute, route)
    }

    @Test
    fun `GIVEN an entry WHEN requiring it as another kind THEN it is refused`() {
        // Given
        val id = registry.update(listOf(MainNavRoute, dayRoute)).first()

        // When
        val result = runCatching { registry.requireRouteOf<DayNavRoute>(id) }

        // Then
        assertIs<IllegalArgumentException>(result.exceptionOrNull())
    }
}
