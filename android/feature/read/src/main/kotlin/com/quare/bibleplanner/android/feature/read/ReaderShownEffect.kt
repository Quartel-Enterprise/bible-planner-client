package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.quare.bibleplanner.feature.read.presentation.listening.model.ReadListeningUiEvent

/*
 * Why: a reader entry is composed while its scene shows (under a sheet, beside a study) and leaves once a screen covers
 * it, which is when the root's mini player steps aside for the reader's own.
 */
@Composable
internal fun ReaderShownEffect(onListeningEvent: (ReadListeningUiEvent) -> Unit) {
    val currentOnListeningEvent by rememberUpdatedState(onListeningEvent)
    DisposableEffect(Unit) {
        currentOnListeningEvent(ReadListeningUiEvent.OnShownChange(isShown = true))
        onDispose { currentOnListeningEvent(ReadListeningUiEvent.OnShownChange(isShown = false)) }
    }
}
