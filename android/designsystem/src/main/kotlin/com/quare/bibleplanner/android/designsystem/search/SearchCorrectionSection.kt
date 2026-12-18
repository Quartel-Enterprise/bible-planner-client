package com.quare.bibleplanner.android.designsystem.search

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.R
import com.quare.bibleplanner.core.search.presentation.model.SearchCorrectionModel
import com.quare.bibleplanner.core.search.presentation.model.SearchSuggestionModel

// Why: the closest name to a typo and the names as close as it, on every searchable list (books, series, versions).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <K : Any> SearchCorrectionSection(
    correction: SearchCorrectionModel<K>,
    onSuggestionClick: (SearchSuggestionModel<K>) -> Unit,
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
                    text = stringResource(R.string.search_did_you_mean),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                correction.suggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onSuggestionClick(suggestion) },
                        label = { Text(text = suggestion.name) },
                    )
                }
            }
        }
    }
}

@Composable
private fun showingText(correction: SearchCorrectionModel<*>): AnnotatedString {
    val text = stringResource(
        R.string.search_showing,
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
