package com.quare.bibleplanner.wear.reader

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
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
import com.quare.bibleplanner.wear.component.IconMessageItem
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.ProgressScreen
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.theme.scriptureFontFamily

@Composable
internal fun WearReaderScreen(
    uiState: WatchReaderUiState,
    onEvent: (WatchReaderUiEvent) -> Unit,
) {
    when (uiState) {
        WatchReaderUiState.Loading -> LoadingScreen()

        is WatchReaderUiState.Loaded -> when (val content = uiState.content) {
            WatchReaderContent.Downloading -> ProgressScreen(
                title = stringResource(R.string.wear_downloading_chapter, uiState.getTitle()),
                message = null,
            )

            WatchReaderContent.NoConnection -> MissingTextScreen(
                icon = Icons.Default.CloudOff,
                title = stringResource(R.string.wear_no_connection_title),
                message = stringResource(R.string.wear_reader_no_connection_message),
                onEvent = onEvent,
            )

            WatchReaderContent.Failed -> MissingTextScreen(
                icon = Icons.Default.ErrorOutline,
                title = uiState.getTitle(),
                message = stringResource(R.string.wear_reader_failed_message),
                onEvent = onEvent,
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
private fun MissingTextScreen(
    icon: ImageVector,
    title: String,
    message: String,
    onEvent: (WatchReaderUiEvent) -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_try_again),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = true,
        onButtonClick = { onEvent(WatchReaderUiEvent.OnRetryClick) },
    ) {
        item {
            IconMessageItem(
                icon = icon,
                title = title,
                message = message,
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
        headerItems(state)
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

private fun TransformingLazyColumnScope.headerItems(state: WatchReaderUiState.Loaded) {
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
                state.versionId,
                state.position,
                state.totalPassages,
            ),
        )
    }
}

@Composable
private fun VerseText(verse: WatchVerseModel) {
    val numberStyle = MaterialTheme.typography.labelSmall
        .toSpanStyle()
        .merge(SpanStyle(color = MaterialTheme.colorScheme.primary))
    Text(
        text = buildAnnotatedString {
            withStyle(numberStyle) { append("${verse.number} ") }
            append(verse.text)
        },
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Start,
        style = MaterialTheme.typography.bodyLarge.copy(fontFamily = scriptureFontFamily),
    )
}

private fun WatchReaderUiState.Loaded.getTitle(): String = listOf(passage).getReadingLabel()
