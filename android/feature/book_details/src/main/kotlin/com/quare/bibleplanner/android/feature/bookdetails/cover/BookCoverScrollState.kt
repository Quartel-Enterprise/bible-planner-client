package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Rect
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/*
 * Why: read while laying out and drawing, never while composing, so a scroll moves the cover without recomposing the
 * page. Its fold follows the scroll in one quick move instead of finger by finger.
 */
@Stable
internal class BookCoverScrollState(
    private val listState: LazyListState,
    private val contentHeights: BookCoverContentHeights,
    val geometry: BookCoverGeometry,
) {
    private val foldProgress = Animatable(
        if (isFolded(wasFolded = false)) 1f else 0f,
    )

    val fold: Float
        get() = foldProgress.value

    var isFolded: Boolean by mutableStateOf(foldProgress.value > 0f)
        private set

    val isOpen: Boolean
        get() = !isFolded && fold == 0f

    /*
     * Why: the name goes to the bar once the big one is gone from under it, and only where the folded cover has left it
     * room.
     */
    val barTitleAlpha: Float by derivedStateOf {
        val nameShown = contentHeights.nameBottom - scrolled - geometry.barBottom
        val nameGoneShare = 1f - nameShown / (contentHeights.nameHeight / 2f).coerceAtLeast(1f)
        minOf(
            nameGoneShare,
            (fold - TITLE_FOLD_START) / (1f - TITLE_FOLD_START),
        ).coerceIn(
            minimumValue = 0f,
            maximumValue = 1f,
        )
    }

    // Why: past the first item, which holds the cover's place, the big name and the progress, the cover is long folded.
    private val scrolled: Float
        get() = if (listState.firstVisibleItemIndex == 0) {
            listState.firstVisibleItemScrollOffset.toFloat()
        } else {
            Float.MAX_VALUE
        }

    fun getCoverBounds(): Rect = geometry.getBounds(
        scrolled = scrolled,
        foldProgress = fold,
    )

    fun getCoverCornerRadius(): Float = geometry.getCornerRadius(fold)

    /*
     * Why: the cover of a short book folds too, name and all, so its last item is as tall as that much scroll needs.
     * The items before it are only measured once drawn, and until then nothing is added.
     */
    fun getLastItemMinHeight(
        previousItemKeys: List<String>,
        pageHeight: Int,
        spacing: Int,
    ): Int {
        val previousHeight = previousItemKeys.sumOf { key ->
            (contentHeights.getItemHeightOrNull(key) ?: return 0) + spacing
        }
        val neededScroll = maxOf(
            geometry.scrollRange,
            contentHeights.nameBottom - geometry.barBottom,
        )
        return (pageHeight + neededScroll.toInt() - previousHeight).coerceAtLeast(0)
    }

    // Why: the fold is read and animated in here, so a fold doesn't recompose the page that holds the list.
    suspend fun followScroll() {
        coroutineScope {
            launch {
                snapshotFlow { isFolded(wasFolded = isFolded) }.collect { isFoldedNow -> isFolded = isFoldedNow }
            }
            snapshotFlow { isFolded }.collectLatest { animateFold() }
        }
    }

    private suspend fun animateFold() {
        foldProgress.animateTo(
            targetValue = if (isFolded) 1f else 0f,
            animationSpec = tween(
                durationMillis = FOLD_MILLIS,
                easing = FastOutSlowInEasing,
            ),
        )
    }

    private fun isFolded(wasFolded: Boolean): Boolean = geometry.isFolded(
        scrolled = scrolled,
        wasFolded = wasFolded,
    )

    private companion object {
        const val FOLD_MILLIS = 240
        const val TITLE_FOLD_START = 0.6f
    }
}

@Composable
internal fun rememberBookCoverScrollState(
    listState: LazyListState,
    contentHeights: BookCoverContentHeights,
    geometry: BookCoverGeometry,
): BookCoverScrollState {
    val scrollState = remember(listState, contentHeights, geometry) {
        BookCoverScrollState(
            listState = listState,
            contentHeights = contentHeights,
            geometry = geometry,
        )
    }
    LaunchedEffect(scrollState) { scrollState.followScroll() }
    return scrollState
}
