package com.quare.bibleplanner.android.feature.legal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.action.ActionCollector
import com.quare.bibleplanner.core.legal.domain.model.LegalDate
import com.quare.bibleplanner.core.legal.domain.model.LegalDocument
import com.quare.bibleplanner.core.legal.domain.model.LegalLink
import com.quare.bibleplanner.feature.legal.presentation.model.LegalDocumentUiAction
import kotlinx.coroutines.flow.Flow
import java.time.Year
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val HEADER_ITEMS = 1

@Composable
internal fun LegalDocumentList(
    document: LegalDocument,
    focusedBlockIndex: Int?,
    sectionScrolls: Flow<LegalDocumentUiAction.ScrollToSection>,
    contentPadding: PaddingValues,
    onLinkClick: (LegalLink) -> Unit,
) {
    /*
     * Why: the section a link asked for is there from the list's first frame, and only then: the state is kept, so a
     * newer text taking the saved one's place, or a rotation, never scrolls again.
     */
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = focusedBlockIndex?.plus(HEADER_ITEMS) ?: 0,
    )
    ActionCollector(sectionScrolls) { scroll ->
        listState.animateScrollToItem(scroll.blockIndex?.plus(HEADER_ITEMS) ?: 0)
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(
            key = "updated",
            contentType = "updated",
        ) {
            Text(
                modifier = Modifier.legalTextColumn(),
                text = stringResource(R.string.legal_last_updated, document.updated.toLongDateText()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        // Why: the blocks never move and a link scrolls to one by its place, so only its kind is told, for reuse.
        items(
            items = document.blocks,
            contentType = { block -> block::class },
        ) { block ->
            // Why: the texts give an address to write to, which a person copies.
            SelectionContainer(modifier = Modifier.legalTextColumn()) {
                LegalBlockItem(
                    block = block,
                    onLinkClick = onLinkClick,
                )
            }
        }
    }
}

@Composable
private fun LegalDate.toLongDateText(): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(this, locale) {
        Year
            .of(year)
            .atMonth(month)
            .atDay(day)
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))
    }
}
