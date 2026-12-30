package com.quare.bibleplanner.android.designsystem.list

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/*
 * Why: a layout change moves the list to its place in the new layout, which stops a scroll on its way (a foldable
 * reports its fold while the list still goes to the current week). The scroll starts again in the new layout. Stopped
 * by anything else, like a finger, it stays stopped, and the caller goes on either way. The changes are counted after
 * the pause that lets the layout settle: one that changed before the scroll started didn't stop it.
 */
suspend fun repeatOnLayoutChange(
    getLayoutChangeCount: () -> Int,
    awaitLayout: suspend () -> Unit,
    scroll: suspend () -> Unit,
) {
    var isLayoutChanged = true
    while (isLayoutChanged) {
        awaitLayout()
        val layoutChangeCount = getLayoutChangeCount()
        isLayoutChanged = try {
            scroll()
            false
        } catch (_: CancellationException) {
            currentCoroutineContext().ensureActive()
            getLayoutChangeCount() != layoutChangeCount
        }
    }
}
