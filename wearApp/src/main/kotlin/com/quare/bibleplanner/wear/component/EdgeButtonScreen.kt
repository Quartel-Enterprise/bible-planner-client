package com.quare.bibleplanner.wear.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.foundation.rotary.RotaryScrollableDefaults
import androidx.wear.compose.material3.ButtonColors
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenScaffoldDefaults
import androidx.wear.compose.material3.Text

/*
 * Why: clockDepth is the height kept clear for the clock at the normal text size, whose ends hang lower than its middle.
 * buttonTextExtraWidth is what the shape of the button still has free on each side of the library's limit for a text of one line.
 */
private val clockDepth = 28.dp
private val buttonTextExtraWidth = 10.dp

@Composable
internal fun EdgeButtonScreen(
    buttonText: String,
    buttonColors: ButtonColors,
    isCrownScrollEnabled: Boolean,
    onButtonClick: () -> Unit,
    content: TransformingLazyColumnScope.() -> Unit,
) {
    val columnState = rememberTransformingLazyColumnState()
    /*
     * Why: the clock grows with the text size and the library's padding doesn't, so it would cover the first line. The list
     * moves down by what the clock grew, taken from the gap above the button, so the button keeps its size.
     */
    val clockGrowth = clockDepth * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
    ScreenScaffold(
        scrollState = columnState,
        contentPadding = ScreenScaffoldDefaults.contentPadding.plusTop(clockGrowth),
        edgeButtonSpacing = (ScreenScaffoldDefaults.EdgeButtonSpacing - clockGrowth).coerceAtLeast(0.dp),
        edgeButton = {
            EdgeButton(
                onClick = onButtonClick,
                modifier = Modifier.scrollable(
                    state = columnState,
                    orientation = Orientation.Vertical,
                    reverseDirection = true,
                    overscrollEffect = rememberOverscrollEffect(),
                ),
                colors = buttonColors,
            ) {
                Text(
                    text = buttonText,
                    modifier = Modifier.widenToFitOneLine(),
                )
            }
        },
    ) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
            // Why: on a home page the crown switches the pages, so a long text there scrolls by touch only.
            rotaryScrollableBehavior = if (isCrownScrollEnabled) {
                RotaryScrollableDefaults.behavior(columnState)
            } else {
                null
            },
            content = content,
        )
    }
}

@Composable
private fun PaddingValues.plusTop(extra: Dp): PaddingValues {
    val layoutDirection = LocalLayoutDirection.current
    return PaddingValues(
        start = calculateStartPadding(layoutDirection),
        top = calculateTopPadding() + extra,
        end = calculateEndPadding(layoutDirection),
        bottom = calculateBottomPadding(),
    )
}

/*
 * Why: the library limits the text to less than the shape has free at the height of a single line, so with the largest text a
 * short label took two lines on a small watch, the second one cut by the bottom of the screen. A label that needs two lines
 * anyway keeps the limit, since the button narrows toward its bottom.
 */
private fun Modifier.widenToFitOneLine(): Modifier = layout { measurable, constraints ->
    val widenedWidth = constraints.maxWidth + buttonTextExtraWidth.roundToPx() * 2
    val fitsOneLine = measurable.maxIntrinsicWidth(constraints.maxHeight) <= widenedWidth
    val placeable = measurable.measure(
        if (fitsOneLine) constraints.copy(maxWidth = widenedWidth) else constraints,
    )
    val width = placeable.width.coerceAtMost(constraints.maxWidth)
    layout(
        width = width,
        height = placeable.height,
    ) {
        placeable.place(
            x = (width - placeable.width) / 2,
            y = 0,
        )
    }
}
