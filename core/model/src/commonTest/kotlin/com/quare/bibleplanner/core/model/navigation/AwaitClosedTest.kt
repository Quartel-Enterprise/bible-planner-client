package com.quare.bibleplanner.core.model.navigation

import com.quare.bibleplanner.core.model.NavigationCommand
import com.quare.bibleplanner.core.model.route.BookFinaleNavRoute
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class AwaitClosedTest {
    private val route = BookFinaleNavRoute(bookId = "JON")
    private val appBackStack = AppBackStack()

    @Test
    fun `GIVEN a sheet about to open WHEN it closes THEN the wait ends only then`() = runTest {
        // Given
        val closing = async { appBackStack.awaitClosed(route) }
        runCurrent()
        appBackStack.execute(NavigationCommand.Navigate(route))
        runCurrent()
        val isWaitingWhileOpen = closing.isActive

        // When
        appBackStack.navigateBack()

        // Then
        assertTrue(isWaitingWhileOpen)
        assertTrue(closing.await())
    }

    @Test
    fun `GIVEN a sheet that never opens WHEN waiting for its close THEN gives up`() = runTest {
        // Given
        val stackWithoutIt = AppBackStack()

        // When
        val hasClosed = stackWithoutIt.awaitClosed(route)

        // Then
        assertFalse(hasClosed)
    }
}
