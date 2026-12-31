package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import kotlin.math.roundToInt

/*
 * Why: what the items of the page measure, kept when they scroll away, and saved with the page: a short book only
 * scrolls because of them, so a page that came back without them would lose its place. The big name is placed inside the
 * first item rather than in the page, or every frame of a scroll would change it and measure the last item again.
 */
@Stable
internal class BookCoverContentHeights private constructor(
    initialItemHeights: Map<String, Int>,
    initialNameTop: Int,
    initialNameHeight: Int,
) {
    constructor() : this(
        initialItemHeights = emptyMap(),
        initialNameTop = 0,
        initialNameHeight = 0,
    )

    private val itemHeights = mutableStateMapOf<String, Int>().apply { putAll(initialItemHeights) }
    private var nameTop by mutableIntStateOf(initialNameTop)
    private var firstItemCoordinates: LayoutCoordinates? = null

    var nameHeight: Int by mutableIntStateOf(initialNameHeight)
        private set

    val nameBottom: Int
        get() = nameTop + nameHeight

    fun getItemHeightOrNull(key: String): Int? = itemHeights[key]

    fun createItemModifier(key: String): Modifier = Modifier.onSizeChanged { size -> itemHeights[key] = size.height }

    fun createFirstItemModifier(key: String): Modifier = createItemModifier(key)
        .onPlaced { coordinates -> firstItemCoordinates = coordinates }

    fun createNameModifier(): Modifier = Modifier.onGloballyPositioned { coordinates ->
        firstItemCoordinates?.takeIf { it.isAttached }?.let { firstItem ->
            nameTop = firstItem
                .localPositionOf(
                    sourceCoordinates = coordinates,
                    relativeToSource = Offset.Zero,
                ).y
                .roundToInt()
        }
        nameHeight = coordinates.size.height
    }

    companion object {
        val Saver: Saver<BookCoverContentHeights, Any> = listSaver(
            save = { heights ->
                listOf(
                    heights.nameTop,
                    heights.nameHeight,
                    HashMap(heights.itemHeights),
                )
            },
            restore = { (nameTop, nameHeight, itemHeights) ->
                @Suppress("UNCHECKED_CAST")
                BookCoverContentHeights(
                    initialItemHeights = itemHeights as Map<String, Int>,
                    initialNameTop = nameTop as Int,
                    initialNameHeight = nameHeight as Int,
                )
            },
        )
    }
}
