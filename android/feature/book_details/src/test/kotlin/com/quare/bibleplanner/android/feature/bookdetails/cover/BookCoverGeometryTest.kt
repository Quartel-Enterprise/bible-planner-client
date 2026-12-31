package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import kotlin.test.Test
import kotlin.test.assertEquals

internal class BookCoverGeometryTest {
    private val factory = BookCoverGeometryFactory(Density(density = 1f))
    private val edgeToEdge = factory.createEdgeToEdge(
        pageSize = Size(
            width = 400f,
            height = 800f,
        ),
        topInset = 36f,
    )
    private val card = factory.createCard(
        contentStart = 24f,
        contentWidth = 700f,
        gap = 28f,
        topInset = 36f,
    )

    @Test
    fun `GIVEN a phone WHEN the page is at its top THEN the cover is as tall as three quarters of its width`() {
        // Given
        val scrolled = 0f

        // When
        val bounds = edgeToEdge.getBounds(
            scrolled = scrolled,
            foldProgress = 0f,
        )

        // Then
        assertEquals(
            expected = Rect(
                left = 0f,
                top = 0f,
                right = 400f,
                bottom = 300f,
            ),
            actual = bounds,
        )
    }

    @Test
    fun `GIVEN a short window WHEN the page is at its top THEN the cover leaves room under it`() {
        // Given
        val pageSize = Size(
            width = 500f,
            height = 400f,
        )

        // When
        val geometry = factory.createEdgeToEdge(
            pageSize = pageSize,
            topInset = 0f,
        )

        // Then
        assertEquals(260f, geometry.expanded.height)
    }

    @Test
    fun `GIVEN a phone WHEN the page scrolls THEN the cover is cut without leaving the edges`() {
        // Given
        val scrolled = 120f

        // When
        val bounds = edgeToEdge.getBounds(
            scrolled = scrolled,
            foldProgress = 0f,
        )

        // Then
        assertEquals(
            expected = Rect(
                left = 0f,
                top = 0f,
                right = 400f,
                bottom = 180f,
            ),
            actual = bounds,
        )
    }

    @Test
    fun `GIVEN a wide page WHEN it is at its top THEN the cover is a card of 16 by 9 under the bar`() {
        // Given
        val scrolled = 0f

        // When
        val bounds = card.getBounds(
            scrolled = scrolled,
            foldProgress = 0f,
        )

        // Then
        assertEquals(
            expected = Rect(
                left = 24f,
                top = 100f,
                right = 360f,
                bottom = 289f,
            ),
            actual = bounds,
        )
    }

    @Test
    fun `GIVEN a page scrolled far WHEN the cover is folded THEN it is the thumbnail beside the back button`() {
        // Given
        val scrolled = Float.MAX_VALUE

        // When
        val bounds = listOf(edgeToEdge, card).map { geometry ->
            geometry.getBounds(
                scrolled = scrolled,
                foldProgress = 1f,
            )
        }

        // Then
        val thumbnail = Rect(
            left = 62f,
            top = 50f,
            right = 126f,
            bottom = 86f,
        )
        assertEquals(listOf(thumbnail, thumbnail), bounds)
    }

    @Test
    fun `GIVEN a finger resting between both edges WHEN asking for the fold THEN the cover stays as it was`() {
        // Given
        val scrolled = edgeToEdge.scrollRange * 0.7f

        // When
        val folds = listOf(false, true).map { wasFolded ->
            edgeToEdge.isFolded(
                scrolled = scrolled,
                wasFolded = wasFolded,
            )
        }

        // Then
        assertEquals(listOf(false, true), folds)
    }
}
