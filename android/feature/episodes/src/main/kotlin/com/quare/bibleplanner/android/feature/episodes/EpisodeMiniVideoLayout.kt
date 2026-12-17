package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.miniplayer.rootMiniPlayerBottomGap
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement

/*
 * Why: the episode's mini player is a video floating in a corner of the screen, as YouTube's is: half the screen's
 * width on a phone, held between a size whose buttons still fit and one that doesn't cover a tablet. The overlay and
 * the watch page's minimize both place it from here, within the room the root leaves it (getMiniVideoArea).
 */
internal object EpisodeMiniVideoLayout {
    val horizontalPadding = 12.dp
    val verticalPadding = 4.dp
    val corner = 12.dp
    val dockTabWidth = 28.dp
    val dockTabHeight = 64.dp
    private val minWidth = 184.dp
    private val maxWidth = 320.dp
    private const val WIDTH_FRACTION = 0.5f

    fun getWidth(containerWidth: Dp): Dp = (containerWidth * WIDTH_FRACTION)
        .coerceIn(
            minimumValue = minWidth,
            maximumValue = maxWidth,
        ).coerceAtMost(containerWidth - horizontalPadding * 2)

    /*
     * Why: the video's place in the room it may use, in its corner, the bottom ones resting on the gap the root keeps
     * under its cards. Docked, it waits just past its side, where the tab brings it back from.
     */
    fun Density.getVideoRect(
        area: Rect,
        placement: EpisodeMiniPlayerPlacement,
        isRightToLeft: Boolean,
    ): Rect {
        val widthPx = getWidth(area.width.toDp()).toPx()
        val heightPx = widthPx / STAGE_ASPECT_RATIO
        val top = if (placement.corner.isTop) {
            area.top + verticalPadding.toPx()
        } else {
            area.bottom - rootMiniPlayerBottomGap.toPx() - verticalPadding.toPx() - heightPx
        }
        // Why: start and end follow the language, so the end of the screen is its left in a right-to-left one.
        val isLeft = placement.corner.isStart != isRightToLeft
        val left = when {
            placement.isDocked && isLeft -> area.left - widthPx
            placement.isDocked -> area.right
            isLeft -> area.left + horizontalPadding.toPx()
            else -> area.right - horizontalPadding.toPx() - widthPx
        }
        return Rect(
            left = left,
            top = top,
            right = left + widthPx,
            bottom = top + heightPx,
        )
    }

    // Why: the docked video's tab, on its side's edge, as high as the video was.
    fun Density.getDockTabRect(
        area: Rect,
        video: Rect,
    ): Rect {
        val widthPx = dockTabWidth.toPx()
        val heightPx = dockTabHeight.toPx()
        val left = if (video.right <= area.left) area.left else area.right - widthPx
        val top = video.center.y - heightPx / 2
        return Rect(
            left = left,
            top = top,
            right = left + widthPx,
            bottom = top + heightPx,
        )
    }
}

/*
 * Why: the room the video may use in a root rootWidthPx by rootHeightPx: below the status bar, beside the main screen's
 * rail on its start side, and above the tab bar or the gesture bar (baseInsetPx), so it never covers the navigation.
 */
internal fun getMiniVideoArea(
    rootWidthPx: Float,
    rootHeightPx: Float,
    topInsetPx: Float,
    startClearancePx: Float,
    baseInsetPx: Float,
    isRightToLeft: Boolean,
): Rect = Rect(
    left = if (isRightToLeft) 0f else startClearancePx,
    top = topInsetPx,
    right = if (isRightToLeft) rootWidthPx - startClearancePx else rootWidthPx,
    bottom = rootHeightPx - baseInsetPx,
)
