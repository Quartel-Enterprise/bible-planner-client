package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.quare.bibleplanner.android.designsystem.cover.CoverCheckBadge
import com.quare.bibleplanner.android.designsystem.cover.CoverImage
import com.quare.bibleplanner.android.designsystem.cover.toCoverSegment

// Why: the size of the check is asked for inside, so a cover that folds doesn't recompose the drawing under it.
@Composable
internal fun BookPageCoverImage(
    cover: BookPageCover,
    isFinalePlaying: Boolean,
    isPaused: Boolean,
    getCheckSize: () -> Dp,
    getCheckPadding: () -> Dp,
    onFinaleEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        CoverImage(
            compositions = cover.compositions,
            readShare = cover.model.readShare,
            segment = cover.model.toCoverSegment(isFinalePlaying),
            isMoving = cover.isMoving,
            modifier = Modifier.fillMaxSize(),
            isPaused = isPaused,
            onFinaleEnd = onFinaleEnd,
        )
        if (cover.model.isCheckVisible) {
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
