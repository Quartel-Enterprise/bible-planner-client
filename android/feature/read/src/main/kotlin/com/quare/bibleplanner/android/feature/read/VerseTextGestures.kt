package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.stylusHoverIcon
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalHapticFeedback
import com.quare.bibleplanner.android.designsystem.pointer.LocalHeldPointer
import com.quare.bibleplanner.android.designsystem.pointer.toRootOrNull
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.feature.read.presentation.model.ReadPhraseUiEvent

/*
 * Why: the down is consumed so that the verse's own click, which selects it whole, stays out; the list still scrolls,
 * since it takes a drag that nobody consumed, and that ends the wait for a tap or a hold.
 */
@Composable
internal fun Modifier.verseTextGestures(
    chapter: ChapterRef,
    placements: VerseTextPlacements,
    onEvent: (ReadPhraseUiEvent) -> Unit,
    onPress: (positionInRoot: Offset) -> Unit,
): Modifier {
    val currentOnPress by rememberUpdatedState(onPress)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val hapticFeedback = LocalHapticFeedback.current
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    val heldPointer = LocalHeldPointer.current
    return textHoverIcon().onPlaced { coordinates.value = it }.pointerInput(chapter, placements) {
        awaitEachGesture {
            val down = awaitFirstDown()
            val downInRoot = coordinates.value.toRootOrNull(down.position) ?: return@awaitEachGesture
            val start = placements.getPosition(
                chapter = chapter,
                positionInRoot = downInRoot,
            ) ?: return@awaitEachGesture
            down.consume()
            try {
                withTimeout(viewConfiguration.longPressTimeoutMillis) {
                    waitForUpOrCancellation()?.let { up ->
                        up.consume()
                        currentOnPress(downInRoot)
                        currentOnEvent(
                            ReadPhraseUiEvent.OnVerseTextClick(
                                chapter = chapter,
                                position = start,
                            ),
                        )
                    }
                }
            } catch (_: PointerEventTimeoutCancellationException) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnEvent(
                    ReadPhraseUiEvent.OnVerseTextHold(
                        chapter = chapter,
                        position = start,
                    ),
                )
                var isMoving = false
                // Why: the hold opens the panel, which moves the reader to another scene and ends this gesture here.
                heldPointer?.follow(pointerId = down.id) { positionInRoot ->
                    // Why: a finger resting on a word trembles, which must not reach the word beside it.
                    isMoving = isMoving || (positionInRoot - downInRoot).getDistance() > viewConfiguration.touchSlop
                    if (isMoving) {
                        placements
                            .getPosition(
                                chapter = chapter,
                                positionInRoot = positionInRoot,
                            )?.let { end ->
                                currentOnEvent(
                                    ReadPhraseUiEvent.OnPhraseDrag(
                                        chapter = chapter,
                                        start = start,
                                        end = end,
                                    ),
                                )
                            }
                    }
                }
            }
        }
    }
}

// Why: pointerHoverIcon only reaches a mouse, so a hovering stylus needs its own.
private fun Modifier.textHoverIcon(): Modifier = pointerHoverIcon(PointerIcon.Text).stylusHoverIcon(PointerIcon.Text)
