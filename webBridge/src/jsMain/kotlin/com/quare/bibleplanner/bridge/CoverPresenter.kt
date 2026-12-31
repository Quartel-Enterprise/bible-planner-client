@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.presentation.bridge.FlowWatcher
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import org.koin.mp.KoinPlatform

/*
 * Why: the two Lottie files as text, for JSON.parse and lottie-web's animationData. Both are null while there is no
 * cover to draw, and a series' cover has no grey one.
 */
class JsCover internal constructor(
    val coloredJson: String?,
    val greyJson: String?,
)

/*
 * Why: the JS analogue of NativeCover. The files are large, so a list makes one of these only for a cover near the
 * screen. The kind is CoverKind's name: BOOK, BOOK_HEADER or SERIES.
 */
class CoverPresenter(
    bookId: String,
    kind: String,
) {
    private val scope = MainScope()
    private val coverWatcher = FlowWatcher(
        flow = observeCover(
            bookId = bookId,
            kind = kind,
        ),
        scope = scope,
    )

    fun observeCover(onChange: (JsCover) -> Unit): JsWatch = JsWatch(coverWatcher.observe(onChange)::cancel)

    fun dispose() {
        scope.cancel()
    }
}

private fun observeCover(
    bookId: String,
    kind: String,
): Flow<JsCover> {
    val id = bookId.toBookIdOrNull()
    val coverKind = CoverKind.entries.firstOrNull { it.name == kind }
    // Why: a name this build doesn't know has no cover, and the page keeps its icon instead of failing.
    val covers = if (id == null || coverKind == null) {
        flowOf(null)
    } else {
        KoinPlatform.getKoin().get<ObserveCover>()(
            bookId = id,
            kind = coverKind,
        )
    }
    return covers.map { cover ->
        JsCover(
            coloredJson = cover?.coloredJson,
            greyJson = cover?.greyJson,
        )
    }
}
