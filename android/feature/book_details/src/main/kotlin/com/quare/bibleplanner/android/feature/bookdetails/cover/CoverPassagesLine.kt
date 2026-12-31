package com.quare.bibleplanner.android.feature.bookdetails.cover

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quare.bibleplanner.android.designsystem.cover.coverPassagesSentenceOrNull
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiEvent
import com.quare.bibleplanner.feature.bookdetails.presentation.model.BookDetailsUiState

private val wordSpacing = 4.sp
private val linkVerticalPadding = 4.dp

/*
 * Why: pieces in a row instead of links inside one text, so each passage is an element of its own to a screen reader,
 * with the book's name even where the line leaves it out. The words between two of them say nothing by themselves.
 */
@Composable
internal fun CoverPassagesLine(
    state: BookDetailsUiState.Success,
    onEvent: (BookDetailsUiEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val bookName = state.id.getBookName()
    val references = state.coverPassages.map { it.reference }
    val markedSentence = coverPassagesSentenceOrNull(references.map { COVER_PASSAGE_MARK }) ?: return
    val parts = remember(markedSentence, bookName, references) {
        createCoverPassageParts(
            markedSentence = markedSentence,
            bookName = bookName,
            references = references,
        )
    }
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(with(LocalDensity.current) { wordSpacing.toDp() }),
    ) {
        parts.forEachIndexed { index, part ->
            val reference = part.reference
            if (reference == null) {
                CoverPassageText(
                    text = part.text,
                    modifier = if (index == 0) Modifier else Modifier.clearAndSetSemantics {},
                )
            } else {
                Row {
                    Text(
                        text = part.text,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable(role = Role.Button) {
                                onEvent(BookDetailsUiEvent.OnCoverPassageClick(reference))
                            }.semantics { contentDescription = "$bookName $reference" }
                            .padding(vertical = linkVerticalPadding),
                    )
                    if (part.suffix.isNotEmpty()) {
                        CoverPassageText(
                            text = part.suffix,
                            modifier = Modifier.clearAndSetSemantics {},
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CoverPassageText(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(vertical = linkVerticalPadding),
    )
}
