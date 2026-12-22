package com.quare.bibleplanner.android.feature.verseselection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.theme.displaySerifFontFamily
import com.quare.bibleplanner.core.books.util.getVerseReferenceLabel
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiEvent
import com.quare.bibleplanner.feature.verse.selectionmenu.presentation.model.VerseSelectionUiState

private const val QUOTE_MAX_LINES = 2

@Composable
internal fun VerseSelectionPanel(
    uiState: VerseSelectionUiState,
    onEvent: (VerseSelectionUiEvent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        SelectionHeader(
            uiState = uiState,
            onEvent = onEvent,
        )
        uiState.phraseQuote?.let { quote ->
            PhraseQuoteRow(
                quote = quote,
                verseCount = uiState.verseNumbers.size,
                onWholeVersesClick = { onEvent(VerseSelectionUiEvent.OnWholeVersesClick) },
            )
        }
        HighlightPaletteRow(
            customColors = uiState.customColors,
            activeColor = uiState.activeColor,
            isProUser = uiState.isProUser,
            onEvent = onEvent,
        )
        if (uiState.customColors.isNotEmpty()) {
            Text(
                modifier = Modifier.fillMaxWidth(),
                text = stringResource(R.string.verse_selection_custom_color_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        uiState.customColorPicker?.let { picker ->
            CustomColorPicker(
                color = picker,
                onEvent = onEvent,
            )
        }
        SelectionActionsRow(
            isSelectionSaved = uiState.isSelectionSaved,
            hasNote = uiState.note != null,
            onEvent = onEvent,
        )
    }
}

@Composable
private fun SelectionHeader(
    uiState: VerseSelectionUiState,
    onEvent: (VerseSelectionUiEvent) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = getVerseReferenceLabel(
                    bookId = uiState.chapter.bookId,
                    chapterNumber = uiState.chapter.chapterNumber,
                    verseNumbers = uiState.verseNumbers,
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            if (uiState.phraseQuote != null) {
                Text(
                    text = stringResource(R.string.verse_selection_phrase_selected),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        IconButton(onClick = { onEvent(VerseSelectionUiEvent.OnClearSelectionClick) }) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = stringResource(R.string.verse_selection_close),
            )
        }
    }
}

@Composable
private fun PhraseQuoteRow(
    quote: String,
    verseCount: Int,
    onWholeVersesClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            modifier = Modifier.weight(1f),
            text = "“$quote”",
            style = MaterialTheme.typography.bodyLarge,
            fontFamily = displaySerifFontFamily,
            fontStyle = FontStyle.Italic,
            maxLines = QUOTE_MAX_LINES,
            overflow = TextOverflow.Ellipsis,
        )
        OutlinedButton(onClick = onWholeVersesClick) {
            Text(
                text = pluralStringResource(
                    R.plurals.verse_selection_whole_verses,
                    verseCount,
                ),
            )
        }
    }
}
