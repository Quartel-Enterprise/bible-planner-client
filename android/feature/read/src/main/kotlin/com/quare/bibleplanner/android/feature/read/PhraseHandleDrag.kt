package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.pointer.toRootOrNull
import com.quare.bibleplanner.feature.read.presentation.model.PhraseHandle
import com.quare.bibleplanner.feature.read.presentation.model.PhraseSelectionUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent

private val handleTouchRadius = 24.dp

/*
 * Why: a handle moves to another verse's list item as it is dragged, so the item can't own the drag; the list does. It
 * looks before its items and its own scrolling, since the handle hangs over the words of the next line.
 */
@Composable
internal fun Modifier.phraseHandleDrag(
    selection: PhraseSelectionUiModel?,
    placements: VerseTextPlacements,
    onEvent: (ReadPhraseUiEvent) -> Unit,
): Modifier {
    val currentSelection by rememberUpdatedState(selection)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onPlaced { coordinates.value = it }.pointerInput(placements) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial,
            )
            val phrase = currentSelection ?: return@awaitEachGesture
            val downInRoot = coordinates.value.toRootOrNull(down.position) ?: return@awaitEachGesture
            val grab = getGrabbedHandle(
                selection = phrase,
                placements = placements,
                positionInRoot = downInRoot,
            ) ?: return@awaitEachGesture
            /*
             * Why: the dot is the handle's alone, while the room around it covers words, a note's icon or a verse's
             * number, whose own taps and holds go on until the finger moves.
             */
            if (grab.isOnDot) down.consume()
            val slop = viewConfiguration.getDragSlop(down.type)
            var isMoving = false
            trackPointer(down) { change ->
                isMoving = isMoving || (change.position - down.position).getDistance() > slop
                if (isMoving) {
                    coordinates.value
                        .toRootOrNull(change.position)
                        ?.let { positionInRoot ->
                            placements.getPosition(
                                chapter = phrase.chapter,
                                positionInRoot = positionInRoot + grab.fingerToLine,
                            )
                        }?.let { position ->
                            currentOnEvent(
                                ReadPhraseUiEvent.OnPhraseHandleMove(
                                    chapter = phrase.chapter,
                                    handle = grab.handle,
                                    position = position,
                                ),
                            )
                        }
                }
                if (isMoving || grab.isOnDot) change.consume()
            }
        }
    }
}

// Why: a change already taken here, before the list, is a word's hold going on in the root: the handle lets go of it.
private suspend fun AwaitPointerEventScope.trackPointer(
    down: PointerInputChange,
    onChange: (PointerInputChange) -> Unit,
) {
    while (true) {
        val change = awaitPointerEvent(PointerEventPass.Initial)
            .changes
            .firstOrNull { it.id == down.id } ?: return
        if (change.isConsumed) return
        onChange(change)
        if (!change.pressed) return
    }
}

private fun Density.getGrabbedHandle(
    selection: PhraseSelectionUiModel,
    placements: VerseTextPlacements,
    positionInRoot: Offset,
): PhraseHandleGrab? = PhraseHandle.entries
    .mapNotNull { handle ->
        val isEnd = handle == PhraseHandle.END
        val caret = placements.getCaretInRoot(
            chapter = selection.chapter,
            position = if (isEnd) selection.end else selection.start,
            isEnd = isEnd,
        ) ?: return@mapNotNull null
        val distance = (getHandleCenter(caret) - positionInRoot).getDistance()
        PhraseHandleGrab(
            handle = handle,
            distance = distance,
            isOnDot = distance <= phraseHandleRadius.toPx(),
            // Why: the finger holds the dot under the line, while the word it points at is on the line.
            fingerToLine = caret.center - positionInRoot,
        )
    }.minByOrNull(PhraseHandleGrab::distance)
    ?.takeIf { grab -> grab.distance <= handleTouchRadius.toPx() }
