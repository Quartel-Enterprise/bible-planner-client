package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.books.presentation.model.BookPresentationModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

private const val LARGE_ICON_ALPHA = 0.6f
private val gridCardShape = RoundedCornerShape(20.dp)

@Composable
internal fun BookGridItem(
    book: BookPresentationModel,
    style: BookGridCardStyle,
    isCoverMoving: Boolean,
    searchQuery: String,
    transitionScopes: TransitionScopes?,
    onEvent: (BooksUiEvent) -> Unit,
) {
    BookCard(
        book = book,
        shape = gridCardShape,
        transitionScopes = transitionScopes,
        onClick = { onEvent(BooksUiEvent.OnBookClick(book)) },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            val cover = book.cover
            if (cover == null) {
                BookTypeIcon(
                    book = book,
                    transitionScopes = transitionScopes,
                    iconSize = style.iconSize,
                    shape = RectangleShape,
                    iconAlpha = LARGE_ICON_ALPHA,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(style.tileHeight),
                    contentAlignment = style.iconAlignment,
                    iconModifier = Modifier.padding(start = style.iconStartPadding),
                )
            } else {
                BookCoverTile(
                    book = book,
                    cover = cover,
                    isMoving = isCoverMoving,
                    transitionScopes = transitionScopes,
                    shape = RectangleShape,
                    checkSize = style.coverCheckSize,
                    checkPadding = style.coverCheckPadding,
                    fallbackIconSize = style.iconSize,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            BookFavoriteButton(
                book = book,
                transitionScopes = transitionScopes,
                isOverCover = cover != null,
                onToggle = { onEvent(BooksUiEvent.OnToggleFavorite(book.id)) },
                modifier = Modifier.align(Alignment.TopEnd),
            )
        }
        Column(
            modifier = Modifier
                .padding(style.contentPadding)
                .fillMaxWidth(),
        ) {
            BookTitleText(
                book = book,
                searchQuery = searchQuery,
                transitionScopes = transitionScopes,
                style = if (style.isCompact) {
                    MaterialTheme.typography.labelMedium
                } else {
                    MaterialTheme.typography.bodyMedium
                }.copy(fontWeight = FontWeight.SemiBold),
            )
            // Why: on a narrow card or at a large font scale the percentage drops under the count instead of squeezing.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = if (style.isCompact) Arrangement.Start else Arrangement.SpaceBetween,
            ) {
                if (!style.isCompact) {
                    BookProgressText(
                        book = book,
                        transitionScopes = transitionScopes,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                BookPercentageText(
                    book = book,
                    transitionScopes = transitionScopes,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            BookProgressIndicator(
                book = book,
                transitionScopes = transitionScopes,
                height = 8.dp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
