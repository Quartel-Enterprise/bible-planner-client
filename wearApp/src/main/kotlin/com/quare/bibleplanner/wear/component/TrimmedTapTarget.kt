package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.CompactButtonDefaults

// Why: a compact button's own height, without the padding it keeps for a finger.
private val drawnHeight = 32.dp
private val tapTargetPadding: PaddingValues = CompactButtonDefaults.TapTargetPadding

/*
 * Why: a compact button takes 48 dp of the column for the 32 dp it draws, and two of them on Today left the button at the
 * bottom no room on a small watch. This draws it [height] tall and takes only that, so it never lies over its neighbors. A
 * finger still reaches it 48 dp tall, since Compose widens a small target by itself.
 */
internal fun Modifier.trimTapTarget(height: Dp = drawnHeight): Modifier = layout { measurable, constraints ->
    val top = tapTargetPadding.calculateTopPadding().roundToPx()
    val bottom = tapTargetPadding.calculateBottomPadding().roundToPx()
    val trimmedHeight = height.roundToPx()
    val paddedHeight = top + trimmedHeight + bottom
    val placeable = measurable.measure(
        constraints.copy(
            minHeight = paddedHeight,
            maxHeight = paddedHeight,
        ),
    )
    layout(
        width = placeable.width,
        height = trimmedHeight,
    ) {
        placeable.place(
            x = 0,
            y = -top,
        )
    }
}
