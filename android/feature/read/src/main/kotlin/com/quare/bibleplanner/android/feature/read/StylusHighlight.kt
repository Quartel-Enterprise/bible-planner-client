package com.quare.bibleplanner.android.feature.read

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import com.quare.bibleplanner.android.designsystem.pointer.toRootOrNull
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import kotlinx.coroutines.flow.collectLatest

private const val MARK_FADE_MILLIS = 250
private const val STYLUS_SLOP_RATIO = 0.5f

/*
 * Why: a stroke may run over several verses, each a list item, so the list owns it. It looks before its items and its
 * own scrolling, and only takes the stylus once it moves: a tap and a hold still reach the word under it.
 */
@Composable
internal fun Modifier.stylusHighlight(
    state: StylusStrokeState,
    placements: VerseTextPlacements,
    onEvent: (ReadPhraseUiEvent) -> Unit,
): Modifier {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Why: the colour arrives a moment after the stylus lifts, once it is saved, and the mark fades out over it.
    LaunchedEffect(state) {
        snapshotFlow { state.isLifted }.collectLatest { isLifted ->
            if (isLifted) {
                animate(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = tween(MARK_FADE_MILLIS),
                ) { value, _ -> state.alpha = value }
                state.clear()
            }
        }
    }
    return onPlaced { coordinates.value = it }.pointerInput(state, placements) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitStylusDown()
                val start = coordinates.value
                    .toRootOrNull(down.position)
                    ?.let { positionInRoot ->
                        placements.getStrokeStart(
                            positionInRoot = positionInRoot,
                            maxDistance = verseVerticalPadding.toPx(),
                        )
                    }
                val stroke = trackStroke(
                    down = down,
                    start = start,
                    toRoot = { position -> coordinates.value.toRootOrNull(position) },
                    state = state,
                    placements = placements,
                )
                if (stroke == null) {
                    state.clear()
                } else {
                    state.lift()
                    currentOnEvent(
                        ReadPhraseUiEvent.OnStylusStroke(
                            chapter = stroke.chapter,
                            start = stroke.start,
                            end = stroke.end,
                        ),
                    )
                }
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitStylusDown(): PointerInputChange {
    while (true) {
        awaitPointerEvent(PointerEventPass.Initial)
            .changes
            .firstOrNull { change -> change.type == PointerType.Stylus && change.changedToDown() }
            ?.let { down -> return down }
    }
}

/*
 * Why: null when there is nothing to highlight: a tap, a hold, a handle that took the stylus, a stroke the system
 * cancelled (which comes as already consumed) or one that started away from the words, which still must not scroll.
 */
private suspend fun AwaitPointerEventScope.trackStroke(
    down: PointerInputChange,
    start: StylusStroke?,
    toRoot: (Offset) -> Offset?,
    state: StylusStrokeState,
    placements: VerseTextPlacements,
): StylusStroke? {
    // Why: a stylus trembles less than a finger, and one that sets off slowly must not turn into a hold first.
    val slop = viewConfiguration.touchSlop * STYLUS_SLOP_RATIO
    var isMoving = false
    var stroke = start
    while (true) {
        val changes = awaitPointerEvent(PointerEventPass.Initial).changes
        // Why: a hand that rests on the screen while the stylus writes neither scrolls nor picks a verse.
        changes
            .filter { change -> change.type == PointerType.Touch }
            .forEach(PointerInputChange::consume)
        val change = changes.firstOrNull { change -> change.id == down.id } ?: continue
        if (change.isConsumed) return null
        isMoving = isMoving || (change.position - down.position).getDistance() > slop
        if (isMoving) {
            change.consume()
            stroke = stroke?.let { current ->
                toRoot(change.position)
                    ?.let { positionInRoot ->
                        placements.getPosition(
                            chapter = current.chapter,
                            positionInRoot = positionInRoot,
                        )
                    }?.let { end -> current.copy(end = end) }
                    ?: current
            }
            stroke?.let(state::mark)
        }
        if (!change.pressed) return stroke?.takeIf { isMoving }
    }
}
