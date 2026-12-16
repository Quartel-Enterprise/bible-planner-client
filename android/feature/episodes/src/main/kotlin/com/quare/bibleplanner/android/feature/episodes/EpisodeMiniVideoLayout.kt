package com.quare.bibleplanner.android.feature.episodes

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.miniplayer.rootMiniPlayerBottomGap

/*
 * Why: the episode's mini player is a video floating at the end of the screen, as YouTube's is: half the screen's
 * width on a phone, held between a size whose buttons still fit and one that doesn't cover a tablet. The card and the
 * watch page's minimize both place it from here.
 */
internal object EpisodeMiniVideoLayout {
    val horizontalPadding = 12.dp
    val verticalPadding = 4.dp
    val corner = 12.dp
    private val minWidth = 184.dp
    private val maxWidth = 320.dp
    private const val WIDTH_FRACTION = 0.5f

    fun getWidth(containerWidth: Dp): Dp = (containerWidth * WIDTH_FRACTION)
        .coerceIn(
            minimumValue = minWidth,
            maximumValue = maxWidth,
        )
        .coerceAtMost(containerWidth - horizontalPadding * 2)

    // Why: the video's place in a window of that size, the card resting baseInsetPx above its bottom.
    fun Density.getVideoRect(
        contentLeftPx: Float,
        contentWidthPx: Float,
        windowHeightPx: Float,
        baseInsetPx: Float,
        isRightToLeft: Boolean,
    ): Rect {
        val widthPx = getWidth(contentWidthPx.toDp()).toPx()
        val heightPx = widthPx / STAGE_ASPECT_RATIO
        val bottom = windowHeightPx - baseInsetPx - rootMiniPlayerBottomGap.toPx() - verticalPadding.toPx()
        // Why: in a right-to-left language the end of the screen is its left.
        val left = if (isRightToLeft) {
            contentLeftPx + horizontalPadding.toPx()
        } else {
            contentLeftPx + contentWidthPx - horizontalPadding.toPx() - widthPx
        }
        return Rect(
            left = left,
            top = bottom - heightPx,
            right = left + widthPx,
            bottom = bottom,
        )
    }
}
