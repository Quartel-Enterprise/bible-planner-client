package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import com.quare.bibleplanner.android.designsystem.cover.CoverCheckBadge
import com.quare.bibleplanner.android.designsystem.cover.CoverImage
import com.quare.bibleplanner.android.designsystem.cover.CoverSegment
import com.quare.bibleplanner.android.designsystem.cover.rememberCoverCompositions
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.android.designsystem.transition.sharedCoverBoundsOf
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.presentation.model.BookCoverPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import software.quare.loadable.Loadable

private const val COVER_ASPECT_RATIO = 2f / 3f

// Why: the icon of a book without art takes the cover's own place, so the list never changes its height as covers come.
@Composable
internal fun BookCoverTile(
    book: BookPresentationModel,
    cover: BookCoverPresentationModel,
    isMoving: Boolean,
    transitionScopes: TransitionScopes?,
    shape: Shape,
    checkSize: Dp,
    checkPadding: Dp,
    fallbackIconSize: Dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(COVER_ASPECT_RATIO)
            .sharedCoverBoundsOf(
                transitionScopes = transitionScopes,
                bookIdName = book.id.name,
            ).clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        val compositions = rememberCoverCompositions(
            bookId = book.id,
            kind = CoverKind.BOOK,
        )
        if (compositions is Loadable.Loaded) {
            val loadedCompositions = compositions.value
            if (loadedCompositions == null) {
                BookTypeIcon(
                    book = book,
                    transitionScopes = transitionScopes,
                    iconSize = fallbackIconSize,
                    shape = shape,
                    iconAlpha = 1f,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                CoverImage(
                    compositions = loadedCompositions,
                    readShare = cover.readShare,
                    segment = if (cover.isFinaleVisible) CoverSegment.FINISHED else CoverSegment.LOOP,
                    isMoving = isMoving,
                    modifier = Modifier.fillMaxSize(),
                    isAtFileFrameRate = true,
                )
                if (cover.isCheckVisible) {
                    CoverCheckBadge(
                        size = checkSize,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(checkPadding),
                    )
                }
            }
        }
    }
}
