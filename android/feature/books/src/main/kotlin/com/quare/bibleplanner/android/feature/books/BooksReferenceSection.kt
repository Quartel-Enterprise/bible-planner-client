package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.list.createSegmentedListItemShape
import com.quare.bibleplanner.android.designsystem.list.segmentedListGap
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent

@Composable
internal fun BooksReferenceSection(
    passages: List<BookPassageModel>,
    notice: BookReferenceNoticeModel?,
    onEvent: (BooksUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        notice?.let { safeNotice -> BooksReferenceNoticeCard(safeNotice) }
        if (passages.isNotEmpty()) {
            Text(
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .semantics { heading() },
                text = stringResource(R.string.books_search_go_to),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(segmentedListGap)) {
                passages.forEachIndexed { index, passage ->
                    BooksPassageRow(
                        passage = passage,
                        index = index,
                        count = passages.size,
                        onClick = { onEvent(BooksUiEvent.OnPassageClick(passage)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BooksReferenceNoticeCard(notice: BookReferenceNoticeModel) {
    val text = when (notice) {
        is BookReferenceNoticeModel.ChapterNotFound -> stringResource(
            R.string.books_search_chapter_not_found,
            notice.bookName,
            notice.chapterCount,
            notice.chapterNumber,
        )

        is BookReferenceNoticeModel.VerseNotFound -> stringResource(
            R.string.books_search_verse_not_found,
            notice.bookName,
            notice.chapterNumber,
            notice.verseCount,
            notice.verseNumber,
        )
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Text(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
            text = text,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun BooksPassageRow(
    passage: BookPassageModel,
    index: Int,
    count: Int,
    onClick: () -> Unit,
) {
    val shape = createSegmentedListItemShape(
        index = index,
        count = count,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onClick)
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = passage.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
            )
            BooksPassageSubtitleText(passage)
        }
        if (passage.isChapterRead) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = stringResource(R.string.books_chapter_read),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun BooksPassageSubtitleText(passage: BookPassageModel) {
    val subtitleStyle = MaterialTheme.typography.bodyMedium
    val subtitleColor = MaterialTheme.colorScheme.onSurfaceVariant
    when (val verseText = passage.verseText) {
        null -> Text(
            text = stringResource(
                R.string.books_search_passage_chapter,
                passage.chapterNumber,
                passage.chapterCount,
            ),
            style = subtitleStyle,
            color = subtitleColor,
        )

        is BookPassageVerseText.Loaded -> Text(
            text = "“${verseText.text}”",
            style = subtitleStyle,
            fontFamily = displaySerifFontFamily,
            color = subtitleColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        BookPassageVerseText.Unavailable -> Text(
            text = stringResource(R.string.books_search_passage_no_version),
            style = subtitleStyle,
            color = subtitleColor,
        )

        BookPassageVerseText.Loading, BookPassageVerseText.Hidden -> Unit
    }
}
