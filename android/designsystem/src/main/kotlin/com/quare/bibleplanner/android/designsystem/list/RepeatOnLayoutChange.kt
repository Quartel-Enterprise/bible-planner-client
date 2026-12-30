package com.quare.bibleplanner.android.designsystem.list

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/*
 * Why: a layout change moves the list to its place in the new layout, which stops a scroll on its way (a foldable
 * reports its fold while the list still goes to the current week). The scroll starts again in the new layout. Stopped
 * by anything else, like a finger, it stays stopped, and the caller goes on either way. The layout is read after the
 * pause that lets it settle: one that changed before the scroll started didn't stop it.
 */
suspend fun repeatOnLayoutChange(
    getLayoutName: () -> String,
    awaitLayout: suspend () -> Unit,
    scroll: suspend () -> Unit,
) {
    var isLayoutChanged = true
    while (isLayoutChanged) {
        awaitLayout()
        val layoutName = getLayoutName()
        isLayoutChanged = try {
            scroll()
            false
        } catch (_: CancellationException) {
            currentCoroutineContext().ensureActive()
            getLayoutName() != layoutName
        }
    }
}
