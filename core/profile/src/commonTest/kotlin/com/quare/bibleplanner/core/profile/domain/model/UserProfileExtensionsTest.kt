package com.quare.bibleplanner.core.profile.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class UserProfileExtensionsTest {
    @Test
    fun `GIVEN a profile with a name WHEN reading the name to show THEN returns it`() {
        // Given
        val profile = profile(displayName = "Pierre")

        // When
        val name = profile.displayNameOrNull

        // Then
        assertEquals(
            expected = "Pierre",
            actual = name,
        )
    }

    @Test
    fun `GIVEN a profile whose name is only spaces WHEN reading the name to show THEN there is none`() {
        // Given
        val profile = profile(displayName = "   ")

        // When
        val name = profile.displayNameOrNull

        // Then
        assertNull(name)
    }

    @Test
    fun `GIVEN a profile without a name WHEN reading the name to show THEN there is none`() {
        // Given
        val profile = profile(displayName = null)

        // When
        val name = profile.displayNameOrNull

        // Then
        assertNull(name)
    }

    private fun profile(displayName: String?): UserProfile = UserProfile(
        userId = "user-1",
        displayName = displayName,
        email = "pierre@example.com",
        avatar = AvatarSource.None,
        hasVisiblePhoto = false,
        hasProviderPhoto = false,
        isUsingProviderPhoto = false,
        provider = null,
    )
}
