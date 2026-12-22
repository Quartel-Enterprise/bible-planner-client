package com.quare.bibleplanner.android.feature.read

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.PhraseSelection
import com.quare.bibleplanner.core.verseannotations.domain.model.VersePosition

/*
 * Why: a finger that drags over the text or moves a handle leaves the verse it started on, and each verse is a list
 * item that only knows its own words. This is where the reader looks up whose words are under the finger.
 */
internal class VerseTextPlacements(
    private val listState: LazyListState,
) {
    private val placements = mutableMapOf<Pair<ChapterRef, Int>, VerseTextPlacement>()

    fun add(
        chapter: ChapterRef,
        verseNumber: Int,
        placement: VerseTextPlacement,
    ) {
        placements[chapter to verseNumber] = placement
    }

    // Why: a verse that leaves the list and comes back may register its new row before the old one goes.
    fun remove(
        chapter: ChapterRef,
        verseNumber: Int,
        placement: VerseTextPlacement,
    ) {
        if (placements[chapter to verseNumber] === placement) placements.remove(chapter to verseNumber)
    }

    // Why: between two verses, or past the last one on screen, the closest verse answers, so a drag never stalls.
    fun getPosition(
        chapter: ChapterRef,
        positionInRoot: Offset,
    ): VersePosition? = getShownVerses()
        .filter { (key, _) -> key.first == chapter }
        .minByOrNull { (_, placement) -> placement.getVerticalDistance(positionInRoot) }
        ?.let { (key, placement) ->
            placement.getOffset(positionInRoot)?.let { offset ->
                VersePosition(
                    verseNumber = key.second,
                    offset = offset,
                )
            }
        }

    // Why: a stroke belongs to the verse it starts on; one from the title, a gap or the margin has none.
    fun getStrokeStart(
        positionInRoot: Offset,
        maxDistance: Size,
    ): PhraseSelection? = getShownVerses()
        .filter { (_, placement) ->
            placement.isBesideWords(
                positionInRoot = positionInRoot,
                maxDistance = maxDistance,
            )
        }.minByOrNull { (_, placement) -> placement.getVerticalDistance(positionInRoot) }
        ?.let { (key, placement) ->
            placement.getOffset(positionInRoot)?.let { offset ->
                val start = VersePosition(
                    verseNumber = key.second,
                    offset = offset,
                )
                PhraseSelection(
                    chapter = key.first,
                    start = start,
                    end = start,
                )
            }
        }

    fun getCaretInRoot(
        chapter: ChapterRef,
        position: VersePosition,
        isEnd: Boolean,
    ): Rect? = getShownVerses()
        .firstOrNull { (key, _) -> key == chapter to position.verseNumber }
        ?.value
        ?.getCaretInRoot(
            offset = position.offset,
            isEnd = isEnd,
        )

    /*
     * Why: the list keeps a row that has the focus after it scrolls away, and the row still answers with where it last
     * was.
     */
    private fun getShownVerses(): Sequence<Map.Entry<Pair<ChapterRef, Int>, VerseTextPlacement>> {
        val shownKeys = listState.layoutInfo.visibleItemsInfo
            .mapTo(mutableSetOf()) { item -> item.key }
        return placements.entries
            .asSequence()
            .filter { (key, placement) ->
                placement.isShown && getVerseItemKey(
                    chapter = key.first,
                    verseNumber = key.second,
                ) in shownKeys
            }
    }
}
