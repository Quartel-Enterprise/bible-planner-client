package com.quare.bibleplanner.windows.bridge.screen.profile

import com.quare.bibleplanner.core.profile.domain.model.AvatarSource
import kotlin.test.Test
import kotlin.test.assertEquals

internal class MapPhotoUrlTest {
    @Test
    fun `GIVEN an uploaded photo WHEN getting its address THEN is its own`() {
        // Given
        val avatar = AvatarSource.Remote("https://example.com/ana.png")

        // When
        val url = avatar.toPhotoUrl()

        // Then
        assertEquals("https://example.com/ana.png", url)
    }

    // Why: these bytes give the characters and the padding that tell standard base64 from the one for addresses.
    @Test
    fun `GIVEN a photo not uploaded yet WHEN getting its address THEN holds its bytes in standard base64`() {
        // Given
        val avatar = AvatarSource.Pending(byteArrayOf(-5, -1))

        // When
        val url = avatar.toPhotoUrl()

        // Then
        assertEquals("data:image/jpeg;base64,+/8=", url)
    }

    @Test
    fun `GIVEN no photo WHEN getting its address THEN there is none`() {
        // Given
        val avatar = AvatarSource.None

        // When
        val url = avatar.toPhotoUrl()

        // Then
        assertEquals(null, url)
    }
}
