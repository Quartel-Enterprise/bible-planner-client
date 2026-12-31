package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel

val wideCoverCheckSize = 34.dp
val wideCoverCheckPadding = 14.dp

/*
 * Why: a book's wide cover with its check, on the book's page and in the finale's sheet. The size of the check is asked
 * for inside, so a cover that folds doesn't recompose the drawing under it.
 */
@Composable
fun WideCoverImage(
    cover: BookCoverPresentationModel,
    compositions: CoverCompositions,
    isMoving: Boolean,
    isFinalePlaying: Boolean,
    onFinaleEnd: () -> Unit,
    modifier: Modifier = Modifier,
    isPaused: Boolean = false,
    initialReadShare: Float = cover.readShare,
    getCheckSize: () -> Dp = { wideCoverCheckSize },
    getCheckPadding: () -> Dp = { wideCoverCheckPadding },
) {
    Box(modifier = modifier) {
        CoverImage(
            compositions = compositions,
            readShare = cover.readShare,
            segment = cover.toCoverSegment(isFinalePlaying),
            isMoving = isMoving,
            modifier = Modifier.fillMaxSize(),
            isPaused = isPaused,
            initialReadShare = initialReadShare,
            onFinaleEnd = onFinaleEnd,
        )
        if (cover.isCheckVisible) {
            CoverCheckBox(
                getSize = getCheckSize,
                getPadding = getCheckPadding,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun CoverCheckBox(
    getSize: () -> Dp,
    getPadding: () -> Dp,
    modifier: Modifier = Modifier,
) {
    CoverCheckBadge(
        size = getSize(),
        modifier = modifier.padding(getPadding()),
    )
}
