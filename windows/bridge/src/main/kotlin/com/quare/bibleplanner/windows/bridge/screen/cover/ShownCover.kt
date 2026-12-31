package com.quare.bibleplanner.windows.bridge.screen.cover

import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

// Why: a list reuses its cells, so each one keeps its screen open and says which cover it shows now.
internal class ShownCover(
    observeCover: ObserveCover,
) {
    private val shown = MutableStateFlow<CoverEvent.Show?>(null)
    private val noCover = CoverState(
        book = null,
        kind = null,
        colored = null,
        grey = null,
    )

    @OptIn(ExperimentalCoroutinesApi::class)
    val state: Flow<CoverState> = shown.flatMapLatest { show ->
        if (show == null) {
            flowOf(noCover)
        } else {
            observeCover(
                bookId = show.book,
                kind = show.kind,
            ).map { cover ->
                CoverState(
                    book = show.book,
                    kind = show.kind,
                    colored = cover?.coloredJson,
                    grey = cover?.greyJson,
                )
            }
        }
    }

    fun handle(event: CoverEvent) {
        when (event) {
            is CoverEvent.Show -> shown.value = event
        }
    }
}
