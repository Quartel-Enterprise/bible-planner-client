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
    /*
     * Why: a parsed cover takes some 1.2 MB, so all 66 don't fit a small phone. An eighth of the app's memory holds what a
     * phone shows and a few screens more, and on a tablet, which shows more and has more, twice as many.
     */
    private val maxParsedCovers = (Runtime.getRuntime().maxMemory() / MEMORY_FRACTION / BYTES_PER_COVER)
        .coerceIn(
            minimumValue = MIN_PARSED_COVERS,
            maximumValue = MAX_PARSED_COVERS,
        ).toInt()
    private val parsedBookCovers = LruCache<Pair<BookId, CoverKind>, ParsedCover>(maxParsedCovers)

    /*
     * Why: apart, so the Episodes tab scrolled to its end doesn't leave the list of books to be parsed again. A series'
     * cover has half the drawing and no grey copy, so as many of them add about a quarter of the memory.
     */
    private val parsedSeriesCovers = LruCache<Pair<BookId, CoverKind>, ParsedCover>(maxParsedCovers)

    internal fun getParsedOrNull(
        bookId: BookId,
        kind: CoverKind,
    ): CoverCompositions? = getParsedCovers(kind)[bookId to kind]?.compositions

    internal fun observe(
        bookId: BookId,
        kind: CoverKind,
    ): Flow<DeviceCover> = observeCover(
        bookId = bookId,
        kind = kind,
    ).map { animation ->
        val compositions = animation?.let {
            getOrParse(
                key = bookId to kind,
                animation = it,
            )
        }
        DeviceCover(
            compositions = compositions,
            isUnreadable = animation != null && compositions == null,
        )
    }.flowOn(dispatcher)

    private fun getParsedCovers(kind: CoverKind): LruCache<Pair<BookId, CoverKind>, ParsedCover> =
        if (kind == CoverKind.SERIES) parsedSeriesCovers else parsedBookCovers

    private fun getOrParse(
        key: Pair<BookId, CoverKind>,
        animation: CoverAnimation,
    ): CoverCompositions? {
        val parsedCovers = getParsedCovers(key.second)
        val fingerprint = animation.toFingerprint()
        parsedCovers[key]?.takeIf { it.fingerprint == fingerprint }?.let { return it.compositions }
        // Why: a file that is no animation is remembered too, or every scroll back would parse it again for nothing.
        val compositions = parseOrNull(animation)
        parsedCovers.put(
            key,
            ParsedCover(
                fingerprint = fingerprint,
                compositions = compositions,
            ),
        )
        return compositions
    }

    // Why: it tells a new version of the file without holding the texts, some 300 KB for each cover.
    private fun CoverAnimation.toFingerprint(): List<Int?> = listOf(
        coloredJson.length,
        coloredJson.hashCode(),
        greyJson?.length,
        greyJson?.hashCode(),
    )

    private fun parseOrNull(animation: CoverAnimation): CoverCompositions? {
        val colored = parseOrNull(animation.coloredJson) ?: return null
        return CoverCompositions(
            colored = colored,
            grey = animation.greyJson?.let { parseOrNull(it) ?: return null },
        )
    }

    /*
     * Why: a null cache key keeps Lottie's own cache out, which would hold the same files a second time. It reads any JSON
     * object without a complaint, so one that is no animation comes out with no size or length.
     */
    private fun parseOrNull(json: String): LottieComposition? = LottieCompositionFactory
        .fromJsonStringSync(
            json,
            null,
        ).value
        ?.takeIf { composition -> !composition.bounds.isEmpty && composition.durationFrames > 0f }

    private class ParsedCover(
        val fingerprint: List<Int?>,
        val compositions: CoverCompositions?,
    )

    private companion object {
        const val MEMORY_FRACTION = 8
        const val BYTES_PER_COVER = 1_250_000
        const val MIN_PARSED_COVERS = 16L
        const val MAX_PARSED_COVERS = 66L
    }
}
