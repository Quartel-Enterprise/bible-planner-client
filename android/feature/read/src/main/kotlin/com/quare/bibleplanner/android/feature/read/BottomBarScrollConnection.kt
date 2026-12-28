package com.quare.bibleplanner.android.feature.read

import androidx.compose.animation.core.animate
import androidx.compose.material3.BottomAppBarScrollBehavior
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch

/*
 * Why: the bar slides away as the text scrolls down, but the end of the chapter is where the reader marks it as read,
 * so there the bar comes back by itself, however the list got there (a drag, a fling, the narration or TalkBack
 * scrolling it), and stays while the end is on screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
internal class BottomBarScrollConnection(
    private val scrollBehavior: BottomAppBarScrollBehavior,
    private val isTextEndOnScreen: () -> Boolean,
) : NestedScrollConnection by scrollBehavior.nestedScrollConnection {
    private val behaviorConnection = scrollBehavior.nestedScrollConnection
    private var settleJob: Job? = null
    private var isRevealing = false

    override fun onPostScroll(
        consumed: Offset,
        available: Offset,
        source: NestedScrollSource,
    ): Offset = if (consumed.y < 0f && isTextEndOnScreen()) {
        Offset.Zero
    } else {
        behaviorConnection.onPostScroll(
            consumed = consumed,
            available = available,
            source = source,
        )
    }

    // Why: a fling that ends here would otherwise settle the bar away while it comes back.
    override suspend fun onPostFling(
        consumed: Velocity,
        available: Velocity,
    ): Velocity {
        if (isRevealing || isTextEndOnScreen()) return Velocity.Zero
        var settleConsumed = Velocity.Zero
        // Why: in a job of its own, so the bar coming back stops the settling without cancelling the list's fling.
        coroutineScope {
            settleJob = launch {
                settleConsumed = behaviorConnection.onPostFling(
                    consumed = consumed,
                    available = available,
                )
            }
        }
        return settleConsumed
    }

    // Why: the bar finishes coming back even if the reader already scrolls up from the end.
    suspend fun revealBarAtTextEnd() {
        snapshotFlow(isTextEndOnScreen)
            .filter { isOnScreen -> isOnScreen }
            .collect { revealBar() }
    }

    private suspend fun revealBar() {
        settleJob?.cancel()
        val barState = scrollBehavior.state
        if (barState.heightOffset >= 0f) return
        isRevealing = true
        try {
            animate(
                initialValue = barState.heightOffset,
                targetValue = 0f,
            ) { value, _ -> barState.heightOffset = value }
        } finally {
            isRevealing = false
        }
    }
}
