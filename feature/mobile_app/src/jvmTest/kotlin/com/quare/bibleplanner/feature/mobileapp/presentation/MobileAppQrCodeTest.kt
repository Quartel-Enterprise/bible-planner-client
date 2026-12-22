package com.quare.bibleplanner.feature.mobileapp.presentation

import kotlinx.coroutines.test.runTest
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

internal class MobileAppQrCodeTest {
    private val pngSignature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

    @Test
    fun `GIVEN the bundled files WHEN loadImageBytes is called THEN it returns a PNG image`() = runTest {
        // Given
        val expectedHeader = pngSignature

        // When
        val bytes = MobileAppQrCode.loadImageBytes()

        // Then
        assertContentEquals(expectedHeader, bytes.copyOfRange(0, expectedHeader.size))
    }

    @Test
    fun `GIVEN the bundled files WHEN decoding the loaded image THEN it is a square picture as a QR code is`() =
        runTest {
            // Given
            val bytes = MobileAppQrCode.loadImageBytes()

            // When
            val image = ImageIO.read(ByteArrayInputStream(bytes))

            // Then
            assertNotNull(image)
            assertEquals(image.width, image.height)
        }
}
