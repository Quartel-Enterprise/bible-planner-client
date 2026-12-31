package com.quare.bibleplanner.android.feature.bookdetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.transition.TransitionScopes
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

private val barHeight = 10.dp

// Why: with a cover the progress goes right under the book's name, without the card and the title it has on its own.
@Composable
internal fun BookDetailsProgressSection(
    state: BookDetailsUiState.Success,
    transitionScopes: TransitionScopes?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = readChaptersText(state),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            BookDetailsPercentageRow(
                readPercentage = state.readPercentage,
                bookIdName = state.id.name,
                transitionScopes = transitionScopes,
                numberStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                symbolStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        BookDetailsProgressBar(
            progress = state.progress,
            bookIdName = state.id.name,
            transitionScopes = transitionScopes,
            height = barHeight,
        )
    }
}

@Composable
internal fun readChaptersText(state: BookDetailsUiState.Success): String = pluralStringResource(
    R.plurals.book_details_read_chapters,
    state.totalChaptersCount,
    state.readChaptersCount,
    state.totalChaptersCount,
)
