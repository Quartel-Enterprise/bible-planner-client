package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.quare.bibleplanner.android.designsystem.R

/*
 * Why: a cover says nothing to a screen reader, so the area that plays its finale again has the cover's name and its own
 * action. It is only there once the finale was seen, or it would tell that there is one, and with something to move.
 */
@Composable
fun Modifier.replayFinaleOnClick(
    isEnabled: Boolean,
    bookName: String,
    onReplay: () -> Unit,
): Modifier {
    if (!isEnabled) return this
    val description = stringResource(R.string.cover_description, bookName)
    return clickable(
        interactionSource = null,
        indication = null,
        onClickLabel = stringResource(R.string.cover_replay_finale),
        onClick = onReplay,
    ).semantics { contentDescription = description }
}
