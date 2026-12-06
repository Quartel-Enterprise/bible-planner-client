package com.quare.bibleplanner.feature.read.presentation.study

import com.quare.bibleplanner.core.chapterstudy.domain.model.ChapterStudyTargetModel
import com.quare.bibleplanner.core.model.book.ChapterLocationModel
import com.quare.bibleplanner.feature.read.domain.usecase.ReadStudyUseCases
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgeUiModel
import com.quare.bibleplanner.feature.read.presentation.model.ReadChapterStudyBadgesUiModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transform
import kotlinx.coroutines.flow.withIndex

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
     * was just loaded below (or above) shows its badge before it reaches the top. That request is made once per
     * chapter until its badge shows: the window moves with every chapter scrolled, and asking again each time would
     * repeat the request for chapters with nothing to tell (signed out, offline). A badge that showed and was
     * cleared by a generation is asked for again, and so is one told again while observed (a login).
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun observeShownBadges(
        chapterWithStudyEntry: Flow<ChapterLocationModel?>,
        shownChapters: Flow<List<ChapterLocationModel>>,
    ): Flow<List<ReadChapterStudyBadgeUiModel>> {
        val prefetchedNeighbours = mutableSetOf<ChapterLocationModel>()
        return combine(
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
            .flatMapLatest { window ->
                if (window.chapters.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(
                        window.chapters.map { chapter ->
                            // Why: the chapter in view is prefetched by its own badge, so it is only read here.
                            if (chapter == window.visible) {
                                observeKnownBadge(chapter)
                            } else {
                                observeNeighbourBadge(
                                    chapter = chapter,
                                    prefetchedNeighbours = prefetchedNeighbours,
                                )
                            }
                        },
                    ) { badges -> badges.filterNotNull() }
                }
            }
    }

    private fun observeNeighbourBadge(
        chapter: ChapterLocationModel,
        prefetchedNeighbours: MutableSet<ChapterLocationModel>,
    ): Flow<ReadChapterStudyBadgeUiModel?> = observeKnownBadge(chapter).withIndex().transform { (index, badge) ->
        emit(badge)
        // Why: a null told again while observed means a login, a Bible version or a language changed its status.
        if (badge != null) {
            prefetchedNeighbours -= chapter
        } else if (prefetchedNeighbours.add(chapter) || index > 0) {
            prefetchNeighbour(
                chapter = chapter,
                prefetchedNeighbours = prefetchedNeighbours,
            )
        }
    }

    // Why: the window moving cancels a request on its way; one that never answered is asked again by the next window.
    private suspend fun prefetchNeighbour(
        chapter: ChapterLocationModel,
        prefetchedNeighbours: MutableSet<ChapterLocationModel>,
    ) {
        var hasAnswered = false
        try {
            studyUseCases.prefetchChapterStudyStatus(chapter.toStudyTarget())
            hasAnswered = true
        } finally {
            if (!hasAnswered) prefetchedNeighbours -= chapter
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
