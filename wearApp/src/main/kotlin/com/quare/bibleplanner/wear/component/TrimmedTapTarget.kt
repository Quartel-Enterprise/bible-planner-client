package com.quare.bibleplanner.wear.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Why: a compact button's own 32 dp and one more on each side.
internal val compactActionHeight = 34.dp

/*
 * Why: a compact button takes 48 dp of the column for its 32 dp, and two of them on Today left the button at the bottom no
 * room on a small watch. This takes only the height given: the button is drawn whole, centered on it, and a finger still
 * reaches it 48 dp tall, since Compose widens a small target by itself.
 */
internal fun Modifier.trimTapTarget(height: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val trimmedHeight = height.roundToPx()
    layout(
        width = placeable.width,
        height = trimmedHeight,
    ) {
        placeable.place(
            x = 0,
            y = (trimmedHeight - placeable.height) / 2,
        )
    }
}
