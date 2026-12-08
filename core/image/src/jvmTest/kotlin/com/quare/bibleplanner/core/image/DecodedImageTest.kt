package com.quare.bibleplanner.core.image

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.registerSkikoComposeImplementation
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

@OptIn(InternalComposeUiApi::class)
class DecodedImageTest {
    @BeforeTest
    fun setUp() {
        // Why: since Compose 1.13 a Compose window registers Skia's ImageBitmap; a unit test has none.
        registerSkikoComposeImplementation()
    }

    @Test
    fun `GIVEN a ready image WHEN reading its bitmap THEN returns the decoded bitmap`() {
        // Given
        val bitmap = ImageBitmap(
            width = 1,
            height = 1,
        )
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
}
