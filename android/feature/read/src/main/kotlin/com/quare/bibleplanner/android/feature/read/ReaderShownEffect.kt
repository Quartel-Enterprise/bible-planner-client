package com.quare.bibleplanner.android.feature.read

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/*
 * Why: a reader entry is composed while its scene shows (under a sheet, beside a study) and leaves once a screen covers
 * it, which is when the root's mini player steps aside for the reader's own, and the only time it asks for its
 * chapter's study.
 */
@Composable
internal fun ReaderShownEffect(onShownChange: (Boolean) -> Unit) {
    val currentOnShownChange by rememberUpdatedState(onShownChange)
    DisposableEffect(Unit) {
        currentOnShownChange(true)
        onDispose { currentOnShownChange(false) }
    }
}
