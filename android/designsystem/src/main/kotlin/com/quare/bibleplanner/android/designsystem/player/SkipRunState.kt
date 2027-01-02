package com.quare.bibleplanner.android.designsystem.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.KeyEvent
import kotlinx.coroutines.delay
import kotlin.math.sign
import kotlin.time.Duration.Companion.milliseconds

private val skipRunTimeout = 700.milliseconds

// Why: what the keys are skipping now, which whichever bar shows the position draws over it.
val LocalKeySkipRun = compositionLocalOf<SkipRun?> { null }

/*
 * Why: a position slider has the arrows as steps of its own, a share of what plays, so a key that skips goes to the
 * player before it.
 */
val LocalSkipKeyHandler = compositionLocalOf<(KeyEvent) -> Boolean> { { false } }

// Why: skips one way add up while they go on, as a video site shows them, and a skip the other way starts over.
@Stable
class SkipRunState internal constructor() {
    var run by mutableStateOf<SkipRun?>(null)
        private set

    fun add(seconds: Int) {
        val previous = run
        val isSameWay = previous?.seconds?.sign == seconds.sign
        run = SkipRun(
            seconds = if (previous != null && isSameWay) previous.seconds + seconds else seconds,
            id = (previous?.id ?: 0) + 1,
        )
    }

    internal fun clear() {
        run = null
    }
}

@Composable
fun rememberSkipRunState(): SkipRunState {
    val state = remember { SkipRunState() }
    LaunchedEffect(state.run) {
        if (state.run != null) {
            delay(skipRunTimeout)
            state.clear()
        }
    }
    return state
}
