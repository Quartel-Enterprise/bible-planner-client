package com.quare.bibleplanner.feature.books.presentation.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import bibleplanner.feature.books.generated.resources.Res
import bibleplanner.feature.books.generated.resources.search_did_you_mean
import bibleplanner.feature.books.generated.resources.search_showing
import com.quare.bibleplanner.feature.books.presentation.model.BookSearchCorrectionModel
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiEvent
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BooksSearchCorrectionSection(
    correction: BookSearchCorrectionModel,
    onEvent: (BooksUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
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
                text = showingText(correction),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        if (correction.suggestions.isNotEmpty()) {
            FlowRow(
                modifier = Modifier.padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(Res.string.search_did_you_mean),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                correction.suggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onEvent(BooksUiEvent.OnSearchSuggestionClick(suggestion)) },
                        label = { Text(text = suggestion.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun showingText(correction: BookSearchCorrectionModel): AnnotatedString {
    val text = stringResource(
        Res.string.search_showing,
        correction.shownName,
        correction.typedQuery,
    )
    val nameStart = text.indexOf(correction.shownName)
    return buildAnnotatedString {
        if (nameStart == -1) {
            append(text)
        } else {
            append(
                text.substring(
                    startIndex = 0,
                    endIndex = nameStart,
                ),
            )
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                append(correction.shownName)
            }
            append(text.substring(nameStart + correction.shownName.length))
        }
    }
}
