package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/*
 * Why: on a wide reader the band is moved from two places, its handle and a mouse over the text, and its bar is drawn
 * apart from it, so where it sits and the stretch of the pane it may light are held in one place outside the overlay.
 * The lit range is read while drawing, so a bar that slides away moves the scrim without recomposing the reader.
 */
@Stable
internal class ReadingRulerBandState {
    // Why: null until the person moves the band, while it sits at its starting place under the top bar.
    var offsetPx: Float? by mutableStateOf(null)
    var litTopPx: () -> Float = { 0f }
    var litBottomPx: () -> Float = { 0f }
}

// Why: keyed by the ruler being shown, so turning it on again starts the band under the top bar, as on a phone.
@Composable
internal fun rememberReadingRulerBandState(
    isRulerShown: Boolean,
    litTopPx: () -> Float,
    litBottomPx: () -> Float,
): ReadingRulerBandState = remember(isRulerShown) { ReadingRulerBandState() }.also { state ->
    state.litTopPx = litTopPx
    state.litBottomPx = litBottomPx
}
