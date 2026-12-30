package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import kotlin.math.roundToInt

/*
 * Why: a layout that puts several sections in one tall item (two columns side by side) still has to say which section
 * is at the top of the list. The leading keys are the first column's sections, from top to bottom: a place is read
 * from them, while any section may be scrolled to.
 */
@Stable
class ListSectionTops(
    private val leadingKeys: List<Any>,
) {
    private val tops = mutableMapOf<Any, Int>()

    // Why: applied to each section, a direct child of a column that starts at the item's top.
    fun track(key: Any): Modifier = Modifier.onPlaced { coordinates ->
        setTop(
            key = key,
            top = coordinates.positionInParent().y.roundToInt(),
        )
    }

    internal fun setTop(
        key: Any,
        top: Int,
    ) {
        tops[key] = top
    }

    internal fun getTop(key: Any): Int? = tops[key]

    internal fun findPlace(offset: Int): ListPlace? = leadingKeys
        .mapNotNull { key -> tops[key]?.let { top -> key to top } }
        .lastOrNull { (_, top) -> top <= offset }
        ?.let { (key, top) ->
            ListPlace(
                itemKey = key,
                offset = offset - top,
            )
        }
}
