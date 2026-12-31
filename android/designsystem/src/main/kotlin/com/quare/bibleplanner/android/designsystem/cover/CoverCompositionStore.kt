package com.quare.bibleplanner.android.designsystem.cover

import android.util.LruCache
import com.airbnb.lottie.LottieComposition
import com.airbnb.lottie.LottieCompositionFactory
import com.quare.bibleplanner.core.covers.domain.model.CoverAnimation
import com.quare.bibleplanner.core.covers.domain.model.CoverKind
import com.quare.bibleplanner.core.covers.domain.usecase.ObserveCover
import com.quare.bibleplanner.core.model.book.BookId
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/*
 * Why: one for the whole app. Reading and parsing a cover takes some frames, so the last ones shown stay parsed: a list
 * scrolled back, or come back to from a book, draws its covers on the first frame instead of blinking.
 */
class CoverCompositionStore(
    private val observeCover: ObserveCover,
    private val dispatcher: CoroutineDispatcher,
) {
    private val parsedCovers = LruCache<Pair<BookId, CoverKind>, ParsedCover>(MAX_PARSED_COVERS)

    internal fun getParsedOrNull(
        bookId: BookId,
        kind: CoverKind,
    ): CoverCompositions? = parsedCovers[bookId to kind]?.compositions

    internal fun observe(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<CoverCompositions?> = observeCover(
        bookId = bookId,
        kind = kind,
    ).map { animation ->
        animation?.let {
            getOrParse(
                key = bookId to kind,
                animation = it,
            )
        }
    }.flowOn(dispatcher)

    private fun getOrParse(
        key: Pair<BookId, CoverKind>,
        animation: CoverAnimation,
    ): CoverCompositions? {
        val contentHash = animation.hashCode()
        parsedCovers[key]?.takeIf { it.contentHash == contentHash }?.let { return it.compositions }
        val colored = parseOrNull(animation.coloredJson) ?: return null
        val compositions = CoverCompositions(
            colored = colored,
            grey = animation.greyJson?.let { parseOrNull(it) ?: return null },
        )
        parsedCovers.put(
            key,
            ParsedCover(
                contentHash = contentHash,
                compositions = compositions,
            ),
        )
        return compositions
    }

    // Why: a null cache key keeps Lottie's own cache out, which would hold the same files a second time.
    private fun parseOrNull(json: String): LottieComposition? = LottieCompositionFactory
        .fromJsonStringSync(json, null)
        .value

    private class ParsedCover(
        val contentHash: Int,
        val compositions: CoverCompositions,
    )

    private companion object {
        const val MAX_PARSED_COVERS = 24
    }
}
