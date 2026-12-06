package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgesUiModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.withIndex
import kotlinx.coroutines.launch

internal class ReadChapterStudyBadgeLoader(
    private val studyUseCases: ReadStudyUseCases,
) {
    /*
     * Why: flatMapLatest drops the request of a chapter the reader already scrolled past, and a null chapter (the
     * study sits beside the reader, where the entry is hidden) clears the badge and prefetches nothing. The status
     * is prefetched once the chapter shows, as a head start for the tap, and again whenever the badge has nothing
     * to tell: a generation clears the prefetched statuses, and a login makes them worth asking for. Each badge is
     * shown before that request, so a slow or offline one never holds back what is already known.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(
        isStudyBeside: Flow<Boolean>,
        visibleChapter: Flow<ChapterLocationModel?>,
        shownChapters: Flow<List<ChapterLocationModel>>,
    ): Flow<ReadChapterStudyBadgesUiModel> {
        val chapterWithStudyEntry = combine(
            isStudyBeside,
            visibleChapter,
        ) { isBeside, chapter -> chapter.takeUnless { isBeside } }.distinctUntilChanged()
        val visibleBadge = chapterWithStudyEntry.flatMapLatest { chapter ->
            if (chapter == null) flowOf(null) else observeBadge(chapter)
        }
        return combine(
            visibleBadge,
            observeShownBadges(
                chapterWithStudyEntry = chapterWithStudyEntry,
                shownChapters = shownChapters,
            ),
        ) { visible, shown ->
            ReadChapterStudyBadgesUiModel(
                visible = visible,
                shown = shown,
            )
            // Why: the reader's state is built from this, and must not wait for the first badge to be read.
        }.onStart { emit(ReadChapterStudyBadgesUiModel.NONE) }
    }

    /*
     * Why: vertical reading lists several chapters, each with its own study entry, so the chapters around the one
     * in view show their badge too instead of only that one having a badge. Only its two neighbours on each side are
     * observed: they are the ones that can share the screen with it, and a long session would otherwise watch every
     * chapter it has loaded. A neighbour whose badge is not known yet has its status prefetched, so a chapter that
     * was just loaded below (or above) shows its badge before it reaches the top.
     */
    private fun observeShownBadges(
        chapterWithStudyEntry: Flow<ChapterLocationModel?>,
        shownChapters: Flow<List<ChapterLocationModel>>,
    ): Flow<List<ReadChapterStudyBadgeUiModel>> = channelFlow {
        // Why: made here, so each collection has its own and none answers for what another one asked.
        val prefetches = NeighbourPrefetches(scope = this)
        observeShownWindow(
            chapterWithStudyEntry = chapterWithStudyEntry,
            shownChapters = shownChapters,
        ).collectLatest { window ->
            prefetches.keepOnly(window.chapters)
            if (window.chapters.isEmpty()) {
                send(emptyList())
            } else {
                combine(
                    window.chapters.map { chapter ->
                        // Why: the chapter in view is prefetched by its own badge, so it is only read here.
                        if (chapter == window.visible) {
                            observeKnownBadge(chapter)
                        } else {
                            observeNeighbourBadge(
                                chapter = chapter,
                                prefetches = prefetches,
                            )
                        }
                    },
                ) { badges -> badges.filterNotNull() }.collect { badges -> send(badges) }
            }
        }
    }

    private fun observeShownWindow(
        chapterWithStudyEntry: Flow<ChapterLocationModel?>,
        shownChapters: Flow<List<ChapterLocationModel>>,
    ): Flow<ShownChapterWindow> = combine(
        chapterWithStudyEntry,
        shownChapters,
    ) { visible, chapters ->
        val visibleIndex = chapters.indexOf(visible)
        val window = if (visibleIndex < 0) {
            emptyList()
        } else {
            chapters.subList(
                fromIndex = (visibleIndex - NEIGHBOUR_COUNT).coerceAtLeast(0),
                toIndex = (visibleIndex + NEIGHBOUR_COUNT + 1).coerceAtMost(chapters.size),
            )
        }
        ShownChapterWindow(
            visible = visible,
            chapters = window,
        )
    }.distinctUntilChanged()

    // Why: a null told again while observed means a login, a Bible version or a language changed its status.
    private fun observeNeighbourBadge(
        chapter: ChapterLocationModel,
        prefetches: NeighbourPrefetches,
    ): Flow<ReadChapterStudyBadgeUiModel?> = observeKnownBadge(chapter).withIndex().map { (index, badge) ->
        prefetches.onBadge(
            chapter = chapter,
            hasBadge = badge != null,
            isToldAgain = index > 0,
        )
        badge
    }

    /*
     * Why: the requests run beside the badges instead of inside their flows, so a slow one never holds back a badge
     * that changes meanwhile, and the window moving doesn't restart the request of a chapter that is still in it.
     * A neighbour is asked once per stay in the window: the window moves with every chapter scrolled, and asking
     * each time would repeat the request for chapters with nothing to tell (signed out, offline). One that left the
     * window is forgotten, its request cancelled, so it is asked again when it comes back, which is also how a
     * chapter asked while offline gets its badge later.
     */
    private inner class NeighbourPrefetches(
        private val scope: CoroutineScope,
    ) {
        private val askedChapters = mutableSetOf<ChapterLocationModel>()
        private val requests = mutableMapOf<ChapterLocationModel, Job>()

        fun keepOnly(chapters: List<ChapterLocationModel>) {
            askedChapters.retainAll(chapters.toSet())
            requests.keys.filterNot(chapters::contains).forEach { chapter -> requests.remove(chapter)?.cancel() }
        }

        fun onBadge(
            chapter: ChapterLocationModel,
            hasBadge: Boolean,
            isToldAgain: Boolean,
        ) {
            // Why: a badge that showed and is cleared later (a generation clears every status) is asked for again.
            if (hasBadge) {
                askedChapters -= chapter
                return
            }
            val isFirstAsk = askedChapters.add(chapter)
            if (!isFirstAsk && !isToldAgain) return
            requests.remove(chapter)?.cancel()
            requests[chapter] = scope.launch { studyUseCases.prefetchChapterStudyStatus(chapter.toStudyTarget()) }
        }
    }

    private fun observeKnownBadge(chapter: ChapterLocationModel): Flow<ReadChapterStudyBadgeUiModel?> = studyUseCases
        .observeChapterStudyBadge(chapter.toStudyTarget())
        .map { badge ->
            badge?.let {
                ReadChapterStudyBadgeUiModel(
                    chapter = chapter,
                    badge = it,
                )
            }
        }

    private fun ChapterLocationModel.toStudyTarget(): ChapterStudyTargetModel = ChapterStudyTargetModel(
        bookId = bookId,
        chapterNumber = chapterNumber,
    )

    private fun observeBadge(chapter: ChapterLocationModel): Flow<ReadChapterStudyBadgeUiModel?> {
        val target = chapter.toStudyTarget()
        return studyUseCases
            .observeChapterStudyBadge(target)
            .withIndex()
            .transform { (index, badge) ->
                emit(
                    badge?.let {
                        ReadChapterStudyBadgeUiModel(
                            chapter = chapter,
                            badge = it,
                        )
                    },
                )
                if (index == 0 || badge == null) studyUseCases.prefetchChapterStudyStatus(target)
            }
    }

    private data class ShownChapterWindow(
        val visible: ChapterLocationModel?,
        val chapters: List<ChapterLocationModel>,
    )

    private companion object {
        const val NEIGHBOUR_COUNT = 2
    }
}
