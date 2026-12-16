package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.books.presentation.model.BookReferenceNoticeModel

// Why: a reference to a chapter or verse the book doesn't have, on the Books and Episodes tabs alike.
@Composable
fun ReferenceNoticeCard(
    notice: BookReferenceNoticeModel,
    modifier: Modifier = Modifier,
) {
    val text = when (notice) {
        is BookReferenceNoticeModel.ChapterNotFound -> stringResource(
            R.string.search_chapter_not_found,
            notice.bookName,
            notice.chapterCount,
            notice.chapterNumber,
        )

        is BookReferenceNoticeModel.VerseNotFound -> stringResource(
            R.string.search_verse_not_found,
            notice.bookName,
            notice.chapterNumber,
            notice.verseCount,
            notice.verseNumber,
        )
    }
    Surface(
        modifier = modifier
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
