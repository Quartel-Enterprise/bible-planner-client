package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal class BookCoverGeometryFactory(
    private val density: Density,
) {
    private val barHeight = 64.dp
    private val cardMaxWidth = 400.dp
    private val cardCornerRadius = 24.dp
    private val thumbnailSize = DpSize(
        width = 64.dp,
        height = 36.dp,
    )
    private val thumbnailStart = 62.dp
    private val thumbnailCornerRadius = 9.dp

    fun createEdgeToEdge(
        pageSize: Size,
        topInset: Float,
    ): BookCoverGeometry {
        // Why: a window cut short, such as half of a split screen, keeps room for the name under the cover.
        val height = minOf(
            pageSize.width * EDGE_TO_EDGE_RATIO,
            pageSize.height * MAX_PAGE_SHARE,
        )
        return create(
            topInset = topInset,
            expandedCornerRadius = 0f,
        ) {
            Rect(
                offset = Offset.Zero,
                size = Size(
                    width = pageSize.width,
                    height = height,
                ),
            )
        }
    }

    fun createCard(
        contentStart: Float,
        contentWidth: Float,
        gap: Float,
        topInset: Float,
    ): BookCoverGeometry = with(density) {
        create(
            topInset = topInset,
            expandedCornerRadius = cardCornerRadius.toPx(),
        ) { barBottom ->
            val width = minOf(
                (contentWidth - gap) / 2,
                cardMaxWidth.toPx(),
            )
            Rect(
                offset = Offset(
                    x = contentStart,
                    y = barBottom,
                ),
                size = Size(
                    width = width,
                    height = width * CARD_RATIO,
                ),
            )
        }
    }

    private fun create(
        topInset: Float,
        expandedCornerRadius: Float,
        createExpanded: (barBottom: Float) -> Rect,
    ): BookCoverGeometry = with(density) {
        val barBottom = topInset + barHeight.toPx()
        BookCoverGeometry(
            barBottom = barBottom,
            expanded = createExpanded(barBottom),
            expandedCornerRadius = expandedCornerRadius,
            thumbnail = Rect(
                offset = Offset(
                    x = thumbnailStart.toPx(),
                    y = topInset + (barHeight - thumbnailSize.height).toPx() / 2,
                ),
                size = thumbnailSize.toSize(),
            ),
            thumbnailCornerRadius = thumbnailCornerRadius.toPx(),
        )
    }

    private companion object {
        const val EDGE_TO_EDGE_RATIO = 3f / 4f
        const val CARD_RATIO = 9f / 16f
        const val MAX_PAGE_SHARE = 0.65f
    }
}
