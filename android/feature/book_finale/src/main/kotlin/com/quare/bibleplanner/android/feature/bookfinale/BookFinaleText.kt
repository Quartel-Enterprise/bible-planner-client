package com.quare.bibleplanner.android.feature.bookfinale

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.cover.coverPassagesSentenceOrNull
import com.quare.bibleplanner.android.designsystem.cover.createCoverPassageNames
import com.quare.bibleplanner.android.designsystem.sheet.SheetActionButtonText
import com.quare.bibleplanner.android.designsystem.sheet.sheetActionButtonMinHeight
import com.quare.bibleplanner.core.books.util.getBookName
import com.quare.bibleplanner.core.model.book.BookId

@Composable
internal fun BookFinaleText(
    bookId: BookId,
    coverPassages: List<String>,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bookName = bookId.getBookName()
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.book_finale_title, bookName),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.height(6.dp))
        // Why: the finale's passage joins once it was seen, and the room of a line kept for it keeps the button in place.
        Crossfade(targetState = coverPassages) { passages ->
            Text(
                text = coverPassagesSentenceOrNull(
                    createCoverPassageNames(
                        bookName = bookName,
                        references = passages,
                    ),
                ).orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onContinueClick,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = sheetActionButtonMinHeight),
        ) {
            SheetActionButtonText(text = stringResource(R.string.book_finale_continue))
        }
    }
}
