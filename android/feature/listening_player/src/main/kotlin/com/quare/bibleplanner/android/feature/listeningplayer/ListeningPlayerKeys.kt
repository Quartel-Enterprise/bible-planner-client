package com.quare.bibleplanner.android.feature.listeningplayer

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.quare.bibleplanner.android.designsystem.player.SkipRun
import com.quare.bibleplanner.android.designsystem.player.rememberSkipRunState
import com.quare.bibleplanner.feature.read.presentation.listening.model.ListeningSkipKey
import com.quare.bibleplanner.feature.read.presentation.listening.player.ChapterListeningPlayerUiEvent

// Why: what the keys are skipping now, which the position slider draws over itself.
internal val LocalKeySkipRun = compositionLocalOf<SkipRun?> { null }

// Why: the position slider has the arrows as steps of its own, which would skip a share of the chapter, not seconds.
internal val LocalSkipKeyHandler = compositionLocalOf<(KeyEvent) -> Boolean> { { false } }

/*
 * Why: the keys that skip in the chapter, on a tablet or a phone with a keyboard, which need the focus to be heard. A
 * sheet has the keyboard to itself, so it takes the focus again whenever nothing inside has it (isFocusKept); the pane
 * beside the reader takes it once, as it opens, and then leaves it to whoever the person gives it.
 */
@Composable
internal fun ListeningPlayerKeysBox(
    canSkip: Boolean,
    isFocusKept: Boolean,
    onEvent: (ChapterListeningPlayerUiEvent) -> Unit,
    content: @Composable () -> Unit,
) {
    val skipRunState = rememberSkipRunState()
    val focusRequester = remember { FocusRequester() }
    var isFocusInside by remember { mutableStateOf(false) }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    // Why: a screen opened over the player keeps the keyboard to itself.
    val isOnTop = lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(isFocusKept, isOnTop, isFocusInside) {
        if (isFocusKept && isOnTop && !isFocusInside) focusRequester.requestFocus()
    }
    val onKey = { event: KeyEvent ->
        val seconds = event.toSkippedSecondsOrNull()
        // Why: the key's release is taken too, and with nowhere to skip to, so the focus doesn't move with an arrow.
        if (seconds != null && canSkip && event.type == KeyEventType.KeyDown) {
            skipRunState.add(seconds)
            onEvent(
                ChapterListeningPlayerUiEvent.OnSkipBy(
                    seconds = seconds,
                    isRepeat = event.nativeKeyEvent.repeatCount > 0,
                ),
            )
        }
        seconds != null
    }
    Box(
        modifier = Modifier
            .focusRequester(focusRequester)
            .onFocusChanged { focusState -> isFocusInside = focusState.hasFocus }
            .onKeyEvent(onKey)
            .focusTarget(),
    ) {
        CompositionLocalProvider(
            LocalKeySkipRun provides skipRunState.run,
            LocalSkipKeyHandler provides onKey,
            content = content,
        )
    }
}

private fun KeyEvent.toSkippedSecondsOrNull(): Int? {
    if (isCtrlPressed || isMetaPressed || isAltPressed || isShiftPressed) return null
    return ListeningSkipKey.entries.firstOrNull { skipKey -> skipKey.toKey() == key }?.seconds
}

private fun ListeningSkipKey.toKey(): Key = when (this) {
    ListeningSkipKey.BACKWARD_SHORT -> Key.DirectionLeft
    ListeningSkipKey.FORWARD_SHORT -> Key.DirectionRight
    ListeningSkipKey.BACKWARD -> Key.J
    ListeningSkipKey.FORWARD -> Key.L
}
