package com.quare.bibleplanner.core.image

import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

internal class AppleImageSizeReaderTest {
    @Test
    fun `GIVEN a png WHEN reading its size THEN reads its width and height`() {
        // Given
        val bytes = Base64.decode(PNG_3_BY_2)

        // When
        val size = bytes.readUprightImageSize()

        // Then
        assertEquals(3 to 2, size)
    }

    @Test
    fun `GIVEN a picture turned a quarter by its orientation WHEN reading its size THEN swaps width and height`() {
        // Given
        val bytes = Base64.decode(TIFF_3_BY_2_TURNED_90)

        // When
        val size = bytes.readUprightImageSize()

        // Then
        assertEquals(2 to 3, size)
    }

    @Test
    fun `GIVEN bytes that are not an image WHEN reading their size THEN returns null`() {
        // Given
        val bytes = "not an image".encodeToByteArray()

        // When
        val size = bytes.readUprightImageSize()

        // Then
        assertNull(size)
    }

    @Test
    fun `GIVEN no bytes WHEN reading their size THEN returns null`() {
        // Given
        val bytes = ByteArray(0)

        // When
        val size = bytes.readUprightImageSize()

        // Then
        assertNull(size)
    }

    private companion object {
        const val PNG_3_BY_2 =
            "iVBORw0KGgoAAAANSUhEUgAAAAMAAAACCAIAAAASFvFNAAAAEElEQVR4nGP4z8AAQQxwFgBB0gX7h/C5SAAAAABJRU5ErkJggg=="

        // Why: an uncompressed TIFF carries the same orientation tag a camera JPEG does (6, a quarter turn).
        const val TIFF_3_BY_2_TURNED_90 =
            "SUkqAAgAAAAKAAABAwABAAAAAwAAAAEBAwABAAAAAgAAAAIBAwABAAAACAAAAAMBAwABAAAAAQAAAAYBAwABAAAAAgAAABEBBAAB" +
                "AAAAhgAAABIBAwABAAAABgAAABUBAwABAAAAAwAAABYBAwABAAAAAgAAABcBBAAB" +
                "AAAAEgAAAAAAAAD/AAD/AAD/AAD/AAD/AAD/AAA="
    }
}
