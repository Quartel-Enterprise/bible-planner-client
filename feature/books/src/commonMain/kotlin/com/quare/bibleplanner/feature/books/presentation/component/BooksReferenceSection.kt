package com.quare.bibleplanner.feature.books.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import bibleplanner.feature.books.generated.resources.Res
import bibleplanner.feature.books.generated.resources.content_description_chapter_read
import bibleplanner.feature.books.generated.resources.search_chapter_not_found
import bibleplanner.feature.books.generated.resources.search_go_to
import bibleplanner.feature.books.generated.resources.search_passage_chapter
import bibleplanner.feature.books.generated.resources.search_passage_no_version
import bibleplanner.feature.books.generated.resources.search_verse_not_found
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageModel
import com.quare.bibleplanner.feature.books.presentation.model.BookPassageVerseText
import com.quare.bibleplanner.feature.books.presentation.model.BookReferenceNoticeModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import com.quare.bibleplanner.ui.icons.AppIcon
import com.quare.bibleplanner.ui.icons.Icon
import com.quare.bibleplanner.ui.theme.font.displaySerifFontFamily
import org.jetbrains.compose.resources.stringResource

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
        notice?.let { safeNotice -> ReferenceNoticeCard(safeNotice) }
        if (passages.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .semantics { heading() },
                    text = stringResource(Res.string.search_go_to),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    passages.forEach { passage ->
                        PassageRow(
                            passage = passage,
                            onClick = { onEvent(BooksUiEvent.OnPassageClick(passage)) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReferenceNoticeCard(notice: BookReferenceNoticeModel) {
    val text = when (notice) {
        is BookReferenceNoticeModel.ChapterNotFound -> stringResource(
            Res.string.search_chapter_not_found,
            notice.bookName,
            notice.chapterCount,
            notice.chapterNumber,
        )

        is BookReferenceNoticeModel.VerseNotFound -> stringResource(
            Res.string.search_verse_not_found,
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
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Text(
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 14.dp,
            ),
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun PassageRow(
    passage: BookPassageModel,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(RoundedCornerShape(20.dp))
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
                icon = AppIcon.ArrowForward,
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
                color = MaterialTheme.colorScheme.onSurface,
            )
            PassageSubtitleText(passage)
        }
        if (passage.isChapterRead) {
            Icon(
                icon = AppIcon.CheckCircle,
                contentDescription = stringResource(Res.string.content_description_chapter_read),
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun PassageSubtitleText(passage: BookPassageModel) {
    when (val verseText = passage.verseText) {
        null -> SubtitleText(
            stringResource(
                Res.string.search_passage_chapter,
                passage.chapterNumber,
                passage.chapterCount,
            ),
        )

        is BookPassageVerseText.Loaded -> Text(
            text = "“${verseText.text}”",
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = displaySerifFontFamily(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )

        BookPassageVerseText.Unavailable -> SubtitleText(stringResource(Res.string.search_passage_no_version))

        BookPassageVerseText.Loading, BookPassageVerseText.Hidden -> Unit
    }
}

@Composable
private fun SubtitleText(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
