package com.quare.bibleplanner.windows.bridge.screen.verses

import com.quare.bibleplanner.core.image.EncodedImage
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackground
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardBackgroundUiModel
import com.quare.bibleplanner.feature.verse.share.presentation.model.ShareCardCustomColor
import kotlin.test.Test
import kotlin.test.assertEquals

internal class CardPhotoTest {
    private val firstPath = "C:/first.jpg"
    private val secondPath = "C:/second.jpg"
    private val firstPhoto = photo(byte = 1)
    private val secondPhoto = photo(byte = 2)
    private val preset = ShareCardBackgroundUiModel.Preset(ShareCardBackground.VIOLET)
    private val cardPhoto = CardPhoto()

    @Test
    fun `GIVEN a picked photo that is not in the card WHEN getting its path THEN there is none`() {
        // Given
        cardPhoto.pick(firstPath)
        val backgrounds = listOf(
            preset,
            ShareCardBackgroundUiModel.Custom(
                ShareCardCustomColor(
                    hue = 200,
                    lightness = 50,
                ),
            ),
        )

        // When
        val paths = backgrounds.mapNotNull(cardPhoto::pathOrNull)

        // Then
        assertEquals(emptyList(), paths)
    }

    @Test
    fun `GIVEN a picked photo WHEN it reaches the card THEN has its path`() {
        // Given
        cardPhoto.pick(firstPath)

        // When
        val path = cardPhoto.pathOrNull(firstPhoto)

        // Then
        assertEquals(firstPath, path)
    }

    @Test
    fun `GIVEN a photo in the card WHEN another one replaces it THEN has the path of the new one`() {
        // Given
        cardPhoto.pick(firstPath)
        cardPhoto.pathOrNull(firstPhoto)
        cardPhoto.pick(secondPath)

        // When
        val path = cardPhoto.pathOrNull(secondPhoto)

        // Then
        assertEquals(secondPath, path)
    }

    @Test
    fun `GIVEN a photo in the card WHEN another pick never reaches it THEN every later state keeps its own path`() {
        // Given
        cardPhoto.pick(firstPath)
        cardPhoto.pathOrNull(firstPhoto)
        cardPhoto.pick(secondPath)

        // When
        val paths = List(2) { cardPhoto.pathOrNull(firstPhoto) }

        // Then
        assertEquals(listOf<String?>(firstPath, firstPath), paths)
    }

    @Test
    fun `GIVEN a photo that failed to load WHEN the next pick reaches the card THEN has the path of the last one`() {
        // Given
        cardPhoto.pick(firstPath)
        cardPhoto.pathOrNull(preset)
        cardPhoto.pick(secondPath)

        // When
        val path = cardPhoto.pathOrNull(secondPhoto)

        // Then
        assertEquals(secondPath, path)
    }

    @Test
    fun `GIVEN a photo in the card WHEN a preset takes its place THEN there is no path`() {
        // Given
        cardPhoto.pick(firstPath)
        cardPhoto.pathOrNull(firstPhoto)

        // When
        val path = cardPhoto.pathOrNull(preset)

        // Then
        assertEquals(null, path)
    }

    private fun photo(byte: Byte): ShareCardBackgroundUiModel.Photo = ShareCardBackgroundUiModel.Photo(
        EncodedImage(
            bytes = byteArrayOf(byte),
            width = 1,
            height = 1,
        ),
    )
}
