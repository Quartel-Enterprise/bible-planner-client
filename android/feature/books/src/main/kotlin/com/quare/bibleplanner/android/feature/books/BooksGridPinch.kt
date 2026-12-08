package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import com.quare.bibleplanner.feature.books.presentation.model.BookGridZoom

// Why: how far the fingers spread, or close, before the cards change one size.
private const val PINCH_OUT_STEP = 1.25f
private const val PINCH_IN_STEP = 0.8f

/*
 * Why: the grid under the fingers scrolls and its cards are clickable, so two fingers are claimed in the initial pass,
 * before either sees them, and one finger passes through untouched. Spreading them grows the cards. The list has no
 * card size, so there it claims nothing.
 */
internal fun Modifier.onGridPinch(
    isEnabled: Boolean,
    onZoom: (BookGridZoom) -> Unit,
): Modifier = pointerInput(isEnabled) {
    if (!isEnabled) return@pointerInput
    awaitEachGesture {
        awaitFirstDown(
            requireUnconsumed = false,
            pass = PointerEventPass.Initial,
        )
        var scale = 1f
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } > 1) {
                scale *= event.calculateZoom()
                event.changes.forEach { it.consume() }
                if (scale >= PINCH_OUT_STEP) {
                    onZoom(BookGridZoom.LargerCards)
                    scale = 1f
                } else if (scale <= PINCH_IN_STEP) {
                    onZoom(BookGridZoom.SmallerCards)
                    scale = 1f
                }
            } else {
                // Why: a finger lifted and put down again starts a new pinch.
                scale = 1f
            }
        } while (event.changes.any { it.pressed })
    }
}
