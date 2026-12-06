package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/*
 * Why: on a wide reader the band is moved from two places, its handle and a mouse over the text, so where it sits is
 * held outside the overlay. Null until the person moves it, while it sits at its starting place under the top bar.
 */
@Stable
internal class ReadingRulerBandState {
    var offsetPx: Float? by mutableStateOf(null)
}

@Composable
internal fun rememberReadingRulerBandState(): ReadingRulerBandState = remember { ReadingRulerBandState() }
