package com.quare.bibleplanner.android.designsystem.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.colorspace.ColorSpace
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class DecodedImageTest {
    @Test
    fun `GIVEN a ready image WHEN reading its bitmap THEN returns the decoded bitmap`() {
        // Given
        val bitmap = FakeImageBitmap()
        val image: DecodedImage = DecodedImage.Ready(bitmap)

        // When
        val result = image.bitmapOrNull

        // Then
        assertSame(bitmap, result)
    }

    @Test
    fun `GIVEN an image still decoding WHEN reading its bitmap THEN returns null`() {
        // Given
        val image: DecodedImage = DecodedImage.Decoding

        // When
        val result = image.bitmapOrNull

        // Then
        assertNull(result)
    }

    @Test
    fun `GIVEN an image that failed to decode WHEN reading its bitmap THEN returns null`() {
        // Given
        val image: DecodedImage = DecodedImage.Failed

        // When
        val result = image.bitmapOrNull

        // Then
        assertNull(result)
    }

    // Why: a plain JVM test has no Android Bitmap to back a real ImageBitmap.
    private class FakeImageBitmap : ImageBitmap {
        override val width: Int = 1
        override val height: Int = 1
        override val config: ImageBitmapConfig = ImageBitmapConfig.Argb8888
        override val hasAlpha: Boolean = true
        override val colorSpace: ColorSpace = ColorSpaces.Srgb

        override fun readPixels(
            buffer: IntArray,
            startX: Int,
            startY: Int,
            width: Int,
            height: Int,
            bufferOffset: Int,
            stride: Int,
        ) {
            // Why: no test reads its pixels.
        }

        override fun prepareToDraw() {
            // Why: no test draws it.
        }
    }
}
