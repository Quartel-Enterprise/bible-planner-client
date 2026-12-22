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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.pointer.toRootOrNull
import com.quare.bibleplanner.android.notedrawing.canvas.isPen
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent
import kotlinx.coroutines.flow.collectLatest

private const val MARK_FADE_MILLIS = 250
private val strokeStartMargin = 16.dp

/*
 * Why: a stroke may run over several verses, each a list item, so the list owns it. It looks before its items and its
 * own scrolling, and only takes the stylus once it moves: a tap and a hold still reach the word under it.
 */
@Composable
internal fun Modifier.stylusHighlight(
    state: StylusStrokeState,
    placements: VerseTextPlacements,
    noteMarginStart: Dp?,
    onEvent: (ReadPhraseUiEvent) -> Unit,
): Modifier {
    val currentOnEvent by rememberUpdatedState(onEvent)
    val layoutDirection = LocalLayoutDirection.current
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    // Why: the colour arrives a moment after the stylus lifts, once it is saved, and the mark fades out over it.
    LaunchedEffect(state) {
        snapshotFlow { state.liftedStrokeNumber }.collectLatest { strokeNumber ->
            if (strokeNumber != null) {
                animate(
                    initialValue = 1f,
                    targetValue = 0f,
                    animationSpec = tween(MARK_FADE_MILLIS),
                ) { value, _ -> state.alpha = value }
                state.clear()
            }
        }
    }
    return onPlaced { coordinates.value = it }.pointerInput(
        keys = arrayOf(
            state,
            placements,
            noteMarginStart,
            layoutDirection,
        ),
    ) {
        awaitPointerEventScope {
            while (true) {
                val down = awaitPenDown()
                val distanceFromStart = when (layoutDirection) {
                    LayoutDirection.Ltr -> down.position.x
                    LayoutDirection.Rtl -> size.width - down.position.x
                }
                if (noteMarginStart != null && distanceFromStart >= noteMarginStart.toPx()) {
                    keepHandStill(down)
                    continue
                }
                // Why: the end that erases has nothing to erase over the text.
                if (down.type != PointerType.Stylus) continue
                val start = coordinates.value
                    .toRootOrNull(down.position)
                    ?.let { positionInRoot ->
                        placements.getStrokeStart(
                            positionInRoot = positionInRoot,
                            maxDistance = Size(
                                width = strokeStartMargin.toPx(),
                                height = verseVerticalPadding.toPx(),
                            ),
                        )
                    }
                val stroke = try {
                    trackStroke(
                        down = down,
                        start = start,
                        toRoot = { position -> coordinates.value.toRootOrNull(position) },
                        state = state,
                        placements = placements,
                    )?.also { state.lift() }
                } finally {
                    // Why: also when the list goes away under the stylus, or the mark would stay on the text.
                    if (!state.isLifted) state.clear()
                }
                stroke?.let { safeStroke ->
                    currentOnEvent(
                        ReadPhraseUiEvent.OnStylusStroke(
                            chapter = safeStroke.chapter,
                            start = safeStroke.start,
                            end = safeStroke.end,
                        ),
                    )
                }
            }
        }
    }
}

private suspend fun AwaitPointerEventScope.awaitPenDown(): PointerInputChange {
    while (true) {
        awaitPointerEvent(PointerEventPass.Initial)
            .changes
            .firstOrNull { change -> change.isPen() && change.changedToDown() }
            ?.let { down -> return down }
    }
}

// Why: the margin's canvas takes the stylus itself, and the hand that holds it must not scroll the chapter meanwhile.
private suspend fun AwaitPointerEventScope.keepHandStill(down: PointerInputChange) {
    do {
        val changes = awaitPointerEvent(PointerEventPass.Initial).changes
        changes.consumeTouches()
    } while (changes.any { change -> change.id == down.id && change.pressed })
}

// Why: a hand that rests on the screen while the stylus writes neither scrolls nor picks a verse.
private fun List<PointerInputChange>.consumeTouches() {
    filter { change -> change.type == PointerType.Touch }.forEach(PointerInputChange::consume)
}

/*
 * Why: null when there is nothing to highlight: a tap, a hold, a handle that took the stylus, a stroke the system
 * cancelled (which comes as already consumed) or one that started away from the words, which still must not scroll.
 */
private suspend fun AwaitPointerEventScope.trackStroke(
    down: PointerInputChange,
    start: PhraseSelection?,
    toRoot: (Offset) -> Offset?,
    state: StylusStrokeState,
    placements: VerseTextPlacements,
): PhraseSelection? {
    val slop = viewConfiguration.getDragSlop(down.type)
    var isMoving = false
    var stroke = start
    while (true) {
        val changes = awaitPointerEvent(PointerEventPass.Initial).changes
        changes.consumeTouches()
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
