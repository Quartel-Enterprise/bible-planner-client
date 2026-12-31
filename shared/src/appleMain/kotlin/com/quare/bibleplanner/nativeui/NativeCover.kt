package com.quare.bibleplanner.nativeui

import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.map
import org.koin.mp.KoinPlatform

/*
 * Why: the files of one cover. They are large, so a list makes one of these only for a cover near the screen, instead of
 * its ViewModel carrying all 66.
 */
class NativeCover
    @Throws(Exception::class)
    constructor(
        bookId: BookId,
        kind: CoverKind,
    ) {
        private val scope = MainScope()

        val filesWatcher: FlowWatcher<NativeCoverFiles> = FlowWatcher(
            flow = KoinPlatform
                .getKoin()
                .get<ObserveCover>()(
                bookId = bookId,
                kind = kind,
            ).map { cover ->
                NativeCoverFiles(
                    coloredJson = cover?.coloredJson,
                    greyJson = cover?.greyJson,
                )
            },
            scope = scope,
        )

        fun clear() {
            scope.cancel()
        }
    }
