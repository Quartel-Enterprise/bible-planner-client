package com.quare.bibleplanner.core.presentation.snackbar

import com.quare.bibleplanner.core.presentation.flow.emitWhenSubscribed
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/*
 * Why: lets a screen that may leave composition before the snackbar shows (e.g. the login sheet
 * closing on success) still surface it through the root scaffold's single host state.
 */
class AppSnackbarController {
    val messages: SharedFlow<AppSnackbarMessage>
        // Why: messages that arrive while one is showing wait their turn instead of being dropped.
        field = MutableSharedFlow<AppSnackbarMessage>(extraBufferCapacity = MESSAGE_QUEUE_SIZE)

    fun show(message: AppSnackbarMessage) {
        messages.tryEmit(message)
    }

    /*
     * Why: a message raised at launch (an app link opened from cold) comes before the root scaffold, the only one that
     * watches these messages, and show would drop it; this waits for the scaffold.
     */
    suspend fun showWhenWatched(message: AppSnackbarMessage) {
        messages.emitWhenSubscribed(message)
    }

    private companion object {
        const val MESSAGE_QUEUE_SIZE = 8
    }
}
