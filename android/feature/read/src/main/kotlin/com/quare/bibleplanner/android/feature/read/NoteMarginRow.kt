package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.max
import kotlin.math.min

private val verseTopLine = HorizontalAlignmentLine(::min)

/*
 * Why: the note stands beside its verse and not beside the heading over it, and has at least the verse's height to be
 * written in. A note taller than its verse pushes the next one down, so both columns always go on together.
 */
@Composable
internal fun NoteMarginRow(
    placement: NoteMarginPlacement?,
    margin: @Composable (state: NoteMarginState) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (placement == null) {
        Box(modifier = modifier) { content() }
        return
    }
    Layout(
        modifier = modifier,
        contents = listOf(content, { margin(placement.state) }),
    ) { (textMeasurables, marginMeasurables), constraints ->
        val width = constraints.maxWidth
        // Why: as a pane beside closes, the list is measured once more at its old width, which the new placement exceeds.
        val textWidth = (width - placement.textStart.roundToPx() - placement.textEnd.roundToPx())
            .takeIf { it > 0 }
            ?: width
        val textPlaceable = textMeasurables.single().measure(Constraints.fixedWidth(textWidth))
        val marginTop = textPlaceable[verseTopLine].takeUnless { it == AlignmentLine.Unspecified } ?: 0
        val marginWidth = placement.marginWidth.roundToPx()
        val marginPlaceable = marginMeasurables.firstOrNull()?.measure(
            Constraints(
                minWidth = marginWidth,
                maxWidth = marginWidth,
                minHeight = textPlaceable.height - marginTop,
            ),
        )
        layout(
            width = width,
            height = max(textPlaceable.height, marginTop + (marginPlaceable?.height ?: 0)),
        ) {
            textPlaceable.placeRelative(
                x = placement.textStart.roundToPx(),
                y = 0,
            )
            marginPlaceable?.placeRelative(
                x = placement.marginStart.roundToPx(),
                y = marginTop,
            )
        }
    }
}

internal fun Modifier.provideVerseTop(): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(
        width = placeable.width,
        height = placeable.height,
        alignmentLines = mapOf(verseTopLine to 0),
    ) {
        placeable.place(
            x = 0,
            y = 0,
        )
    }
}
