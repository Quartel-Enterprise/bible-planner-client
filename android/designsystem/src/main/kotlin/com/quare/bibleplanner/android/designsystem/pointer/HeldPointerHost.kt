package com.quare.bibleplanner.android.designsystem.pointer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced

private val penTypes = setOf(PointerType.Stylus, PointerType.Eraser)

@Composable
fun Modifier.heldPointerHost(state: HeldPointerState): Modifier {
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onPlaced { coordinates.value = it }.pointerInput(state) {
        awaitPointerEventScope {
            while (true) {
                val changes = awaitPointerEvent(PointerEventPass.Initial).changes
                // Why: a hand resting on the words before a stylus lands, by either end, held a word by mistake.
                if (changes.any { it.changedToDown() && it.type in penTypes }) state.release()
                val change = changes
                    .firstOrNull { change -> state.isFollowing(change.id) } ?: continue
                coordinates.value.toRootOrNull(change.position)?.let(state::move)
                change.consume()
                if (!change.pressed) state.release()
            }
        }
    }
}
