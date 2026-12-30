package com.quare.bibleplanner.wear.reader

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.books.util.getReadingLabel
import com.quare.bibleplanner.core.watch.domain.model.WatchVerseModel
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderContent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiEvent
import com.quare.bibleplanner.core.watch.presentation.reader.WatchReaderUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.IconCompactButton
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.OpenCompactButton
import com.quare.bibleplanner.wear.component.SecondaryText

@Composable
internal fun WearReaderScreen(
    uiState: WatchReaderUiState,
    onEvent: (WatchReaderUiEvent) -> Unit,
) {
    when (uiState) {
        WatchReaderUiState.Loading -> LoadingScreen()

        is WatchReaderUiState.Loaded -> when (val content = uiState.content) {
            is WatchReaderContent.Missing -> MissingChapterTextScreen(
                content = content,
                title = uiState.getTitle(),
                onRetryClick = { onEvent(WatchReaderUiEvent.OnRetryClick) },
                actions = {
                    // Why: a version picked offline may have no text here, while the one read before still does.
                    item {
                        OpenCompactButton(
                            text = uiState.versionId,
                            onClick = { onEvent(WatchReaderUiEvent.OnVersionClick) },
                        )
                    }
                },
            )

            is WatchReaderContent.Verses -> ChapterScreen(
                state = uiState,
                verses = content.verses,
                onEvent = onEvent,
            )
        }
    }
}

@Composable
private fun ChapterScreen(
    state: WatchReaderUiState.Loaded,
    verses: List<WatchVerseModel>,
    onEvent: (WatchReaderUiEvent) -> Unit,
) {
    val isRead = state.passage.isRead
    EdgeButtonScreen(
        buttonText = stringResource(if (isRead) R.string.wear_mark_as_unread else R.string.wear_mark_as_read),
        buttonColors = if (isRead) ButtonDefaults.filledTonalButtonColors() else ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = { onEvent(WatchReaderUiEvent.OnReadToggle) },
    ) {
        headerItems(
            state = state,
            onVersionClick = { onEvent(WatchReaderUiEvent.OnVersionClick) },
        )
        items(
            items = verses,
            key = WatchVerseModel::number,
        ) { verse -> VerseText(verse) }
        item {
            IconCompactButton(
                icon = Icons.Default.Headphones,
                text = stringResource(R.string.wear_listen_to_chapter),
                onClick = { onEvent(WatchReaderUiEvent.OnListenClick) },
            )
        }
        state.nextPassage?.let { nextPassage ->
            item {
                CompactButton(
                    onClick = { onEvent(WatchReaderUiEvent.OnNextClick) },
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(text = stringResource(R.string.wear_next_chapter, listOf(nextPassage).getReadingLabel()))
                }
            }
        }
    }
}

private fun TransformingLazyColumnScope.headerItems(
    state: WatchReaderUiState.Loaded,
    onVersionClick: () -> Unit,
) {
    item {
        Text(
            text = state.getTitle(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
        )
    }
    item {
        SecondaryText(
            text = stringResource(
                R.string.wear_reader_position,
                state.position,
                state.totalPassages,
            ),
        )
    }
    item {
        OpenCompactButton(
            text = state.versionId,
            onClick = onVersionClick,
        )
    }
}

private fun WatchReaderUiState.Loaded.getTitle(): String = listOf(passage).getReadingLabel()
