package com.quare.bibleplanner.core.provider.supabase.functions

import kotlin.test.Test
import kotlin.test.assertEquals

internal class GetCurrentAppPlatformTest {
    @Test
    fun `GIVEN the JVM desktop app WHEN reading the current platform THEN is desktop`() {
        // Given
        val getPlatform = ::getCurrentAppPlatform

        // When
        val platform = getPlatform()

        // Then
        assertEquals(AppPlatform.DESKTOP, platform)
    }
}
