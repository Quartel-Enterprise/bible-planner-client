package com.quare.bibleplanner.windows.bridge.screen.signin

import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(SupabaseExperimental::class)
internal class SignInPagesTest {
    private val signInPages = SignInPages()
    private val client = createSupabaseClient(
        supabaseUrl = "https://example.com",
        supabaseKey = "key",
    ) {}

    @Test
    fun `GIVEN a login on screen WHEN a page opens THEN the login gets it`() = runTest {
        // Given
        val pages = watch()

        // When
        open("https://example.com/authorize")

        // Then
        assertEquals(listOf(LoginAction.OpenPage(url = "https://example.com/authorize")), pages)
    }

    @Test
    fun `GIVEN a page opened with no login on screen WHEN the next login shows THEN gets only its own page`() =
        runTest {
            // Given
            open("https://example.com/old")
            val pages = watch()

            // When
            open("https://example.com/new")

            // Then
            assertEquals(listOf(LoginAction.OpenPage(url = "https://example.com/new")), pages)
        }

    private fun TestScope.watch(): List<LoginAction.OpenPage> = mutableListOf<LoginAction.OpenPage>().also { pages ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { signInPages.pages.toList(pages) }
    }

    private suspend fun open(url: String) {
        signInPages.openUrl(
            supabase = client,
            url = url,
        )
    }
}
