package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/*
 * Why: the reader draws its own mini player over its bottom bar, so the root's one steps aside while a reader is on
 * screen. A reader entry is composed while its scene shows (under a sheet, beside a study) and leaves once a page
 * covers it; a count, because two readers are composed while one slides over the other.
 */
internal object ShownReaders {
    var count by mutableIntStateOf(0)
        private set

    val isAnyShown: Boolean
        get() = count > 0

    fun show() {
        count++
    }

    fun hide() {
        count = (count - 1).coerceAtLeast(0)
    }
}

@Composable
internal fun ShownReaderEffect() {
    DisposableEffect(Unit) {
        ShownReaders.show()
        onDispose(ShownReaders::hide)
    }
}
