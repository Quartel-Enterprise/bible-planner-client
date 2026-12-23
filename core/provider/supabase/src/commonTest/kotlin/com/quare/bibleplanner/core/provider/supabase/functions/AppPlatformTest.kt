package com.quare.bibleplanner.core.provider.supabase.functions

import kotlin.test.Test
import kotlin.test.assertEquals

internal class AppPlatformTest {
    @Test
    fun `GIVEN every app platform WHEN reading its header value THEN names the platform the functions expect`() {
        // Given
        val platforms = AppPlatform.entries

        // When
        val headerValues = platforms.associateWith(AppPlatform::headerValue)

        // Then
        assertEquals(
            expected = mapOf(
                AppPlatform.ANDROID to "android",
                AppPlatform.IOS to "ios",
                AppPlatform.MACOS to "macos",
                AppPlatform.WEB to "web",
                AppPlatform.DESKTOP to "desktop",
                AppPlatform.WEAR_OS to "wearos",
                AppPlatform.WATCH_OS to "watchos",
            ),
            actual = headerValues,
        )
    }
}
