package com.quare.bibleplanner.android.designsystem.pointer

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced

@Composable
fun Modifier.heldPointerHost(state: HeldPointerState): Modifier {
    val coordinates = remember { mutableStateOf<LayoutCoordinates?>(null) }
    return onPlaced { coordinates.value = it }.pointerInput(state) {
        awaitPointerEventScope {
            while (true) {
                val change = awaitPointerEvent(PointerEventPass.Initial)
                    .changes
                    .firstOrNull { change -> state.isFollowing(change.id) } ?: continue
                coordinates.value?.let { attached -> state.move(attached.localToRoot(change.position)) }
                change.consume()
                if (!change.pressed) state.release()
            }
        }
    }
}
