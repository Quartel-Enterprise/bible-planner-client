package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.HorizontalAlignmentLine
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import kotlin.math.max
import kotlin.math.min

private val verseTopLine = HorizontalAlignmentLine(::min)

/*
 * Why: the note stands beside its verse and not beside the heading over it, and has at least the verse's height to be
 * written in. A note taller than its verse pushes the next one down, so both columns always go on together. One layout
 * with or without the margin, so the verse keeps its state when the margin comes and goes, as a selection does.
 */
@Composable
internal fun NoteMarginRow(
    rowKey: String,
    placement: NoteMarginPlacement?,
    margin: @Composable (state: NoteMarginState) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val heightsUse = LocalNoteMarginHeightsUse.current
    Layout(
        modifier = if (placement == null) modifier else modifier.keepPenFromScrolling(),
        contents = listOf(content, { if (placement != null) margin(placement.state) }),
    ) { (textMeasurables, marginMeasurables), constraints ->
        /*
         * Why: as a pane beside opens or closes, the list may be measured once with the placement of its other width. The
         * text squeezed into what that leaves would be many lines tall, and that height would then be kept.
         */
        val hasRoom = placement != null &&
            constraints.maxWidth >= placement.marginStart.roundToPx() + placement.marginWidth.roundToPx()
        if (placement == null || !hasRoom) {
            val placeable = textMeasurables.single().measure(
                constraints.copy(
                    minWidth = 0,
                    minHeight = 0,
                ),
            )
            return@Layout layout(
                width = constraints.constrainWidth(placeable.width),
                height = constraints.constrainHeight(
                    max(
                        a = placeable.height,
                        b = heightsUse?.takeIf { it.isRoomKept }?.heights?.get(rowKey) ?: 0,
                    ),
                ),
            ) {
                placeable.placeRelative(
                    x = 0,
                    y = 0,
                )
            }
        }
        val width = constraints.maxWidth
        val textWidth = width - placement.textStart.roundToPx() - placement.textEnd.roundToPx()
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
        val height = max(textPlaceable.height, marginTop + (marginPlaceable?.height ?: 0))
        heightsUse?.heights?.keep(
            rowKey = rowKey,
            height = height,
        )
        layout(
            width = width,
            height = height,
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
