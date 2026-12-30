package com.quare.bibleplanner.android.designsystem.list

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos

// Why: remembered beside the list's state, above any layout that leaves the list out, so the place outlives it.
@Composable
fun rememberListPlaceKeeper(
    listState: LazyListState,
    sectionTops: ListSectionTops? = null,
): ListPlaceKeeper = rememberSaveable(
    listState,
    saver = createListPlaceKeeperSaver(
        listState = listState,
        sectionTops = sectionTops,
    ),
) {
    ListPlaceKeeper(
        layoutName = null,
        place = null,
        keptPosition = null,
        keptItemKey = null,
        pickedKey = null,
    )
}

/*
 * Why: called where the list is, with the content it shows in this layout. The position is asked for once the layout
 * changed and before the list is measured, so no frame shows the list anywhere else. A picked item (what a panel beside
 * the list was opened from) takes the list to itself when its panel changes the layout, instead of the place it had.
 */
@Composable
fun KeepListPlaceEffect(
    layoutName: String,
    keeper: ListPlaceKeeper,
    listState: LazyListState,
    sectionTops: ListSectionTops? = null,
    pickedKey: Any? = null,
    content: LazyListScope.() -> Unit,
) {
    SideEffect {
        when (keeper.layoutName) {
            layoutName -> Unit

            null -> keeper.startAt(
                layoutName = layoutName,
                pickedKey = pickedKey,
            )

            // Why: read while the screen is being measured, the scroll would measure it again on every scrolled pixel.
            else -> Snapshot.withoutReadObservation {
                val itemKeys = collectListItemKeys(content)
                val place = keeper.findPick(
                    pickedKey = pickedKey,
                    itemKeys = itemKeys,
                ) ?: keeper.getPlace(
                    listState = listState,
                    sectionTops = sectionTops,
                )
                val position = keeper.findPosition(
                    place = place,
                    itemKeys = itemKeys,
                    hasSectionTops = sectionTops != null,
                )
                keeper.onLayoutChange(
                    layoutName = layoutName,
                    place = place,
                    position = position,
                    pickedKey = pickedKey,
                )
                listState.requestScrollToItem(
                    index = position.index,
                    scrollOffset = position.offset,
                )
            }
        }
    }
    LaunchedEffect(keeper, layoutName) {
        // Why: the sections are where this layout puts them only after its first frame.
        withFrameNanos {}
        val place = keeper.getPlaceToSettle() ?: return@LaunchedEffect
        if (listState.isScrollInProgress) {
            keeper.forgetPlace()
            return@LaunchedEffect
        }
        val isInsideItem = listState.getFirstItemKey() is List<*>
        val sectionTop = place.itemKey?.takeIf { isInsideItem }?.let { key -> sectionTops?.getTop(key) }
        if (sectionTop != null) {
            listState.scrollToItem(
                index = listState.firstVisibleItemIndex,
                scrollOffset = sectionTop + place.offset,
            )
        }
        keeper.onSettled(
            position = listState.toPosition(),
            itemKey = listState.getFirstItemKey(),
        )
    }
}

private fun createListPlaceKeeperSaver(
    listState: LazyListState,
    sectionTops: ListSectionTops?,
): Saver<ListPlaceKeeper, Any> = listSaver(
    save = { keeper ->
        val place = keeper.getPlace(
            listState = listState,
            sectionTops = sectionTops,
        )
        val position = listState.toPosition()
        listOf(
            keeper.layoutName,
            place.itemKey,
            place.offset,
            position.index,
            position.offset,
            listState.getFirstItemKey(),
            keeper.pickedKey,
        )
    },
    restore = { saved ->
        val (layoutName, itemKey, placeOffset, positionIndex, positionOffset) = saved
        ListPlaceKeeper(
            layoutName = layoutName as String?,
            place = ListPlace(
                itemKey = itemKey,
                offset = placeOffset as Int,
            ),
            keptPosition = ListPosition(
                index = positionIndex as Int,
                offset = positionOffset as Int,
            ),
            keptItemKey = saved[saved.lastIndex - 1],
            pickedKey = saved.last(),
        )
    },
)

private fun ListPlaceKeeper.getPlace(
    listState: LazyListState,
    sectionTops: ListSectionTops?,
): ListPlace = getPlace(
    position = listState.toPosition(),
    itemKey = listState.getFirstItemKey(),
    sectionTops = sectionTops,
)

private fun LazyListState.toPosition(): ListPosition = ListPosition(
    index = firstVisibleItemIndex,
    offset = firstVisibleItemScrollOffset,
)

private fun LazyListState.getFirstItemKey(): Any? = layoutInfo.visibleItemsInfo
    .firstOrNull { item -> item.index == firstVisibleItemIndex }
    ?.key
