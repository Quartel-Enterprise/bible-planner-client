package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.constrainHeight

// Why: a Column gives a weighted child exactly what is left, and a canvas must also grow past it with what is written.
@Composable
internal fun FillLastColumn(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = content,
    ) { measurables, constraints ->
        var usedHeight = 0
        val placeables = measurables.mapIndexed { index, measurable ->
            val minHeight = if (index == measurables.lastIndex) {
                (constraints.minHeight - usedHeight).coerceAtLeast(0)
            } else {
                0
            }
            measurable.measure(constraints.copy(minHeight = minHeight)).also { usedHeight += it.height }
        }
        layout(
            width = constraints.maxWidth,
            height = constraints.constrainHeight(usedHeight),
        ) {
            var y = 0
            placeables.forEach { placeable ->
                placeable.placeRelative(
                    x = 0,
                    y = y,
                )
                y += placeable.height
            }
        }
    }
}
