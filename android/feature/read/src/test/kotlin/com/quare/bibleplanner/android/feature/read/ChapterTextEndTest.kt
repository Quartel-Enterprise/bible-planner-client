package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListItemInfo
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class ChapterTextEndTest {
    private val textEnd = ChapterTextEnd(lastVerseIndex = LAST_VERSE)

    @Test
    fun `GIVEN verses still below WHEN reading mid chapter THEN the text does not end on screen`() {
        // Given
        val items = createItems(3 to 600, 4 to 800)

        // When
        val isOnScreen = isOnScreen(items)

        // Then
        assertFalse(isOnScreen)
    }

    @Test
    fun `GIVEN the last verse cut by the screen WHEN reaching it THEN the text does not end on screen`() {
        // Given
        val items = createItems(5 to 700, LAST_VERSE to 900)

        // When
        val isOnScreen = isOnScreen(items)

        // Then
        assertFalse(isOnScreen)
    }

    @Test
    fun `GIVEN the last verse whole on screen WHEN reaching it THEN the text ends on screen`() {
        // Given
        val items = createItems(5 to 600, LAST_VERSE to 800)

        // When
        val isOnScreen = isOnScreen(items)

        // Then
        assertTrue(isOnScreen)
    }

    @Test
    fun `GIVEN the bar back over the last verse WHEN the list drops it THEN the text still ends on screen`() {
        // Given
        isOnScreen(createItems(5 to 600, LAST_VERSE to 800))

        // When
        val isOnScreen = isOnScreen(
            items = createItems(5 to 600),
            viewportEnd = VIEWPORT_END - BAR_HEIGHT,
            bottomBarRoom = BAR_HEIGHT.toFloat(),
        )

        // Then
        assertTrue(isOnScreen)
    }

    @Test
    fun `GIVEN the last verse seen before WHEN scrolling up away from it THEN the text no longer ends on screen`() {
        // Given
        isOnScreen(createItems(4 to 400, 5 to 600, LAST_VERSE to 800))

        // When
        val isOnScreen = isOnScreen(
            items = createItems(4 to 600),
            viewportEnd = VIEWPORT_END - BAR_HEIGHT,
            bottomBarRoom = BAR_HEIGHT.toFloat(),
        )

        // Then
        assertFalse(isOnScreen)
    }

    @Test
    fun `GIVEN the end pulled below the screen WHEN within the slack THEN the text still ends on screen`() {
        // Given
        val items = createItems(5 to 700, LAST_VERSE to 900)

        // When
        val isOnScreen = isOnScreen(
            items = items,
            slack = 100f,
        )

        // Then
        assertTrue(isOnScreen)
    }

    @Test
    fun `GIVEN the end pulled below the screen WHEN past the slack THEN the text no longer ends on screen`() {
        // Given
        val items = createItems(5 to 700, LAST_VERSE to 900)

        // When
        val isOnScreen = isOnScreen(
            items = items,
            slack = 99f,
        )

        // Then
        assertFalse(isOnScreen)
    }

    @Test
    fun `GIVEN the verses measured anew WHEN the last one is not seen yet THEN its old height does not count`() {
        // Given
        isOnScreen(createItems(4 to 400, 5 to 600, LAST_VERSE to 800))

        // When
        val isOnScreen = isOnScreen(
            items = createItems(
                4 to 100,
                5 to 500,
                height = 400,
            ),
            bottomBarRoom = BAR_HEIGHT.toFloat(),
        )

        // Then
        assertFalse(isOnScreen)
    }

    @Test
    fun `GIVEN only what follows the text in view WHEN at the bottom of the list THEN counts as its end`() {
        // Given
        val items = createItems(LAST_VERSE + 1 to 0, LAST_VERSE + 2 to 200)

        // When
        val isOnScreen = isOnScreen(items)

        // Then
        assertTrue(isOnScreen)
    }

    @Test
    fun `GIVEN a list not laid out yet WHEN asking THEN the text does not end on screen`() {
        // Given
        val items = createItems()

        // When
        val isOnScreen = isOnScreen(items)

        // Then
        assertFalse(isOnScreen)
    }

    private fun isOnScreen(
        items: List<LazyListItemInfo>,
        viewportEnd: Int = VIEWPORT_END,
        bottomBarRoom: Float = 0f,
        slack: Float = 0f,
    ): Boolean = textEnd.isOnScreen(
        visibleItems = items,
        viewportEnd = viewportEnd,
        bottomBarRoom = bottomBarRoom,
        slack = slack,
    )

    private fun createItems(
        vararg offsetsByIndex: Pair<Int, Int>,
        height: Int = ITEM_HEIGHT,
    ): List<LazyListItemInfo> = offsetsByIndex.map { (itemIndex, itemOffset) ->
        object : LazyListItemInfo {
            override val index = itemIndex
            override val key = itemIndex
            override val offset = itemOffset
            override val size = height
        }
    }

    private companion object {
        const val LAST_VERSE = 6
        const val ITEM_HEIGHT = 200
        const val VIEWPORT_END = 1_000
        const val BAR_HEIGHT = 250
    }
}
