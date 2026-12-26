package com.quare.bibleplanner.core.model.route

import kotlin.test.Test
import kotlin.test.assertEquals

internal class ToShareVerseRouteTest {
    @Test
    fun `GIVEN the image composer of a phrase WHEN getting its share route THEN has the same passage`() {
        // Given
        val route = ShareVerseImageNavRoute(
            bookId = "GEN",
            chapterNumber = 2,
            verseNumbers = listOf(4, 5),
            phraseQuote = "A phrase",
        )

        // When
        val shareRoute = route.toShareVerseRoute()

        // Then
        assertEquals(
            expected = ShareVerseNavRoute(
                bookId = "GEN",
                chapterNumber = 2,
                verseNumbers = listOf(4, 5),
                phraseQuote = "A phrase",
            ),
            actual = shareRoute,
        )
    }
}
