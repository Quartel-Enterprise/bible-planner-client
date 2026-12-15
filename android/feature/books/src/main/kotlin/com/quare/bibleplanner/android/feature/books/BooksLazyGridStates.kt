package com.quare.bibleplanner.android.feature.books

import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import com.quare.bibleplanner.feature.books.presentation.model.BooksListKey
import com.quare.bibleplanner.feature.books.presentation.model.BooksUiState
import com.quare.bibleplanner.feature.books.presentation.utils.toListKey
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

@Stable
internal class BooksLazyGridStates(
    private val states: Map<BooksListKey, LazyGridState>,
) {
    // Why: one after the other, the list on screen would wait for every list before it to finish scrolling.
    suspend fun scrollAllToTop() {
        coroutineScope {
            states.values.forEach { state -> launch { state.animateScrollToItem(0) } }
        }
    }

    fun getCurrent(state: BooksUiState): LazyGridState = states.getValue(state.toListKey())
}

@Composable
internal fun rememberBooksLazyGridStates(): BooksLazyGridStates {
    // Why: key() gives each list its own saved-state key; in a plain loop they would share one and restore each other.
    val states = BooksListKey.entries.associateWith { listKey -> key(listKey) { rememberLazyGridState() } }
    return remember(states) { BooksLazyGridStates(states) }
}
