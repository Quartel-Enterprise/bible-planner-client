package com.quare.bibleplanner.windows.bridge.screen.signin

import io.github.jan.supabase.createSupabaseClient
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

internal class SignInPagesTest {
    @Test
    fun `GIVEN a page opened before anyone watches WHEN watching THEN gets the page`() = runTest {
        // Given
        val signInPages = SignInPages()
        signInPages.openUrl(
            supabase = createSupabaseClient(
                supabaseUrl = "https://example.com",
                supabaseKey = "key",
            ) {},
            url = "https://example.com/authorize",
        )

        // When
        val page = signInPages.pages.first()

        // Then
        assertEquals(LoginAction.OpenPage(url = "https://example.com/authorize"), page)
    }
}
