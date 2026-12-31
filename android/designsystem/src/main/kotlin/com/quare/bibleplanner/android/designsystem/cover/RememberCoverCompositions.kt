package com.quare.bibleplanner.android.designsystem.cover

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.model.book.BookId
import software.quare.loadable.Loadable

private val noCover = DeviceCover(
    compositions = null,
    isUnreadable = false,
)

/*
 * Why: null once loaded is a cover there is none of to draw, where the screen keeps its icon. While it loads the screen
 * leaves the place empty, or the icon would blink before every cover.
 */
@Composable
fun rememberCoverCompositions(
    bookId: BookId,
    kind: CoverKind,
): Loadable<CoverCompositions?> {
    val cover = rememberDeviceCover(
        bookId = bookId,
        kind = kind,
    )
    return when (cover) {
        Loadable.Loading -> Loadable.Loading
        is Loadable.Loaded -> Loadable.Loaded(cover.value.compositions)
    }
}

/*
 * Why: for a screen that plays the finale, which has to tell a cover that can't be drawn from one still to come. It holds
 * the cover only while composed, so a lazy list lets go of the ones that are far.
 */
@Composable
fun rememberDeviceCover(
    bookId: BookId,
    kind: CoverKind,
): Loadable<DeviceCover> {
    val store = LocalCoverCompositionStore.current ?: return Loadable.Loaded(noCover)
    return key(bookId to kind) {
        val cover by produceState<Loadable<DeviceCover>>(
            initialValue = store
                .getParsedOrNull(
                    bookId = bookId,
                    kind = kind,
                )?.let { compositions ->
                    Loadable.Loaded(
                        DeviceCover(
                            compositions = compositions,
                            isUnreadable = false,
                        ),
                    )
                } ?: Loadable.Loading,
        ) {
            store
                .observe(
                    bookId = bookId,
                    kind = kind,
                ).collect { value = Loadable.Loaded(it) }
        }
        cover
    }
}
