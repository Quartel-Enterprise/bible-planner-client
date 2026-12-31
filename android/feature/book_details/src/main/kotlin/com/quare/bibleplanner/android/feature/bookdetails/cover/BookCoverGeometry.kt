package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

/*
 * Why: where the wide cover of the book's page stands, in pixels of the page, as "The top of the book's page" of
 * docs/cover-format.md in bible-planner-media sets it: cut from above while there is room for it, then folded into a
 * thumbnail beside the back button.
 */
internal data class BookCoverGeometry(
    val barBottom: Float,
    val expanded: Rect,
    val expandedCornerRadius: Float,
    val thumbnail: Rect,
    val thumbnailCornerRadius: Float,
) {
    // Why: how far the page scrolls until nothing of the cover is left under the bar.
    val scrollRange: Float = (expanded.bottom - barBottom).coerceAtLeast(1f)

    // Why: it folds later than it unfolds, so a finger resting at the edge doesn't flip it back and forth.
    fun isFolded(
        scrolled: Float,
        wasFolded: Boolean,
    ): Boolean = scrolled / scrollRange > if (wasFolded) UNFOLD_SHARE else FOLD_SHARE

    fun getBounds(
        scrolled: Float,
        foldProgress: Float,
    ): Rect = lerp(
        start = getOpenBounds(scrolled),
        stop = thumbnail,
        fraction = foldProgress,
    )

    fun getCornerRadius(foldProgress: Float): Float = lerp(
        start = expandedCornerRadius,
        stop = thumbnailCornerRadius,
        fraction = foldProgress,
    )

    // Why: scrolled far, the page leaves a card no room at all, and the thumbnail is then the least it opens to.
    private fun getOpenBounds(scrolled: Float): Rect = expanded.copy(
        bottom = (expanded.bottom - scrolled).coerceAtLeast(maxOf(barBottom, expanded.top + thumbnail.height)),
    )

    private companion object {
        const val FOLD_SHARE = 0.74f
        const val UNFOLD_SHARE = 0.66f
    }
}
