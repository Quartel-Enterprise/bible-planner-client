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
import com.quare.bibleplanner.android.designsystem.cover.CoverSegment

// Why: the size of the check is asked for inside, so a cover that folds doesn't recompose the drawing under it.
@Composable
internal fun BookPageCoverImage(
    cover: BookPageCover,
    isPaused: Boolean,
    getCheckSize: () -> Dp,
    getCheckPadding: () -> Dp,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        val compositions = cover.compositions ?: return@Box
        CoverImage(
            compositions = compositions,
            readShare = cover.model.readShare,
            segment = if (cover.model.isFinaleVisible) CoverSegment.FINISHED else CoverSegment.LOOP,
            isMoving = cover.isMoving,
            modifier = Modifier.fillMaxSize(),
            isPaused = isPaused,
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
