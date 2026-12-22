package com.quare.bibleplanner.android.feature.read

import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import com.quare.bibleplanner.android.notedrawing.canvas.isPen

// Why: a pen beside the text is about to write, not to move the page, also where there is no canvas under it.
internal fun Modifier.keepPenFromScrolling(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent()
                .changes
                .filter { change -> change.isPen() && change.pressed && change.positionChanged() }
                .forEach(PointerInputChange::consume)
        }
    }
}
