package com.quare.bibleplanner.windows.bridge.screen.paywall

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

internal class CheckoutPagesTest {
    private val checkoutPages = CheckoutPages()

    @Test
    fun `GIVEN a paywall on screen WHEN a checkout opens THEN the paywall gets it`() = runTest {
        // Given
        val pages = watch()

        // When
        checkoutPages("https://example.com/checkout")

        // Then
        assertEquals(listOf(PaywallAction.OpenLink(url = "https://example.com/checkout")), pages)
    }

    @Test
    fun `GIVEN a checkout that failed with no paywall on screen WHEN the next one opens THEN gets only its own`() =
        runTest {
            // Given
            assertFailsWith<IllegalStateException> { checkoutPages("https://example.com/old") }
            val pages = watch()

            // When
            checkoutPages("https://example.com/new")

            // Then
            assertEquals(listOf(PaywallAction.OpenLink(url = "https://example.com/new")), pages)
        }

    private fun TestScope.watch(): List<PaywallAction.OpenLink> =
        mutableListOf<PaywallAction.OpenLink>().also { pages ->
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { checkoutPages.pages.toList(pages) }
        }
}
