package com.quare.bibleplanner.core.image

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ImageCapTest {
    @Test
    fun `GIVEN an image larger than the cap WHEN capping its size THEN scales it down keeping the ratio`() {
        // Given
        val width = 4096
        val height = 3072

        // When
        val capped = getCappedImageSize(
            width = width,
            height = height,
        )

        // Then
        assertEquals(2048 to 1536, capped)
    }

    @Test
    fun `GIVEN an image within the cap WHEN capping its size THEN keeps its size`() {
        // Given
        val width = 30
        val height = 20

        // When
        val capped = getCappedImageSize(
            width = width,
            height = height,
        )

        // Then
        assertEquals(30 to 20, capped)
    }

    @Test
    fun `GIVEN a very thin image WHEN capping its size THEN keeps at least one pixel on each side`() {
        // Given
        val width = 100_000
        val height = 1

        // When
        val capped = getCappedImageSize(
            width = width,
            height = height,
        )

        // Then
        assertEquals(2048 to 1, capped)
    }
}
