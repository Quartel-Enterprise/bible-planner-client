package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/*
 * Why: a finale can't be resumed, so the page goes to its top and it starts once the cover is open, and once started it
 * goes on wherever the person scrolls. The scroll has a coroutine of its own because a finger on the page cancels it:
 * the finale then waits for the cover to be open again.
 */
@Composable
internal fun rememberIsFinaleStarted(
    isFinalePlaying: Boolean,
    isCoverOpen: () -> Boolean,
    scrollToTop: suspend () -> Unit,
): Boolean {
    var isStarted by remember { mutableStateOf(false) }
    val currentIsCoverOpen by rememberUpdatedState(isCoverOpen)
    val currentScrollToTop by rememberUpdatedState(scrollToTop)
    LaunchedEffect(isFinalePlaying) {
        if (isFinalePlaying) {
            launch { currentScrollToTop() }
            snapshotFlow { currentIsCoverOpen() }.first { it }
        }
        isStarted = isFinalePlaying
    }
    return isFinalePlaying && isStarted
}
