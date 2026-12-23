package com.quare.bibleplanner.wear.reader

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterUiEvent
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterUiState
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.SecondaryText

@Composable
internal fun WearChapterScreen(
    uiState: WatchChapterUiState,
    onEvent: (WatchChapterUiEvent) -> Unit,
) {
    when (uiState) {
        WatchChapterUiState.Loading -> LoadingScreen()

        is WatchChapterUiState.Loaded -> {
            val title = stringResource(
                R.string.wear_chapter_title,
                uiState.bookId.getBookName(),
                uiState.chapterNumber,
            )
            when (val content = uiState.content) {
                is WatchReaderContent.Missing -> MissingChapterTextScreen(
                    content = content,
                    title = title,
                    onRetryClick = { onEvent(WatchChapterUiEvent.OnRetryClick) },
                )

                is WatchReaderContent.Verses -> VersesScreen(
                    title = title,
                    versionId = uiState.versionId,
                    verses = content.verses,
                )
            }
        }
    }
}

@Composable
private fun VersesScreen(
    title: String,
    versionId: String,
    verses: List<WatchVerseModel>,
) {
    val columnState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item {
                Text(
                    text = title,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            item { SecondaryText(text = versionId) }
            items(
                items = verses,
                key = WatchVerseModel::number,
            ) { verse -> VerseText(verse) }
        }
    }
}
