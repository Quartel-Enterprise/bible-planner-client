package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import software.quare.loadable.Loadable

/*
 * Why: null once loaded is a cover the device doesn't have, where the screen keeps its icon. While it loads the screen
 * leaves the place empty, or the icon would blink before every cover. It holds the cover only while composed, so a lazy
 * list lets go of the ones that are far.
 */
@Composable
fun rememberCoverCompositions(
    bookId: BookId,
    kind: CoverKind,
): Loadable<CoverCompositions?> {
    val store = LocalCoverCompositionStore.current ?: return Loadable.Loaded(null)
    return key(bookId to kind) {
        val compositions by produceState<Loadable<CoverCompositions?>>(
            initialValue = store
                .getParsedOrNull(
                    bookId = bookId,
                    kind = kind,
                )?.let { Loadable.Loaded(it) } ?: Loadable.Loading,
        ) {
            store
                .observe(
                    bookId = bookId,
                    kind = kind,
                ).collect { value = Loadable.Loaded(it) }
        }
        compositions
    }
}
