package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.core.books.util.toVerseNumbersLabel
import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupLabel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationItemUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsContentUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiAction
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiState
import com.quare.bibleplanner.windows.bridge.screen.verses.toState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.number
import software.quare.loadable.valueOrNull

internal class AnnotationsMapper {
    fun mapState(state: AnnotationsUiState): AnnotationsState = AnnotationsState(
        searchQuery = state.searchQuery,
        isRangePickerOpen = state.isCustomRangePickerOpen,
        pendingRemoval = state.pendingRemoval?.passage?.let { passage ->
            PendingRemovalState(
                bookId = passage.chapter.bookId.name,
                chapterNumber = passage.chapter.chapterNumber,
                verseNumbers = passage.verseNumbers.toVerseNumbersLabel(),
            )
        },
        content = state.content.valueOrNull()?.let(::mapContent),
    )

    fun mapAction(action: AnnotationsUiAction): AnnotationsAction = when (action) {
        AnnotationsUiAction.NotifyAnnotationRemoved -> AnnotationsAction.Removed
    }

    /*
     * Why: null for what the app names and the state no longer has, such as a passage another device just removed. A menu
     * option on one of those closes the menu instead, which would stay open in the ViewModel.
     */
    fun mapEventOrNull(
        event: AnnotationsEvent,
        state: AnnotationsUiState,
    ): AnnotationsUiEvent? = when (event) {
        AnnotationsEvent.Back -> AnnotationsUiEvent.OnBackClick

        is AnnotationsEvent.Search -> AnnotationsUiEvent.OnSearchQueryChange(event.query)

        is AnnotationsEvent.SelectType -> AnnotationsUiEvent.OnTypeFilterClick(event.filter)

        is AnnotationsEvent.SelectColor ->
            HighlightColor
                .fromKey(event.colorKey)
                ?.let(AnnotationsUiEvent::OnColorFilterClick)

        AnnotationsEvent.OpenBooks -> AnnotationsUiEvent.OnBookFilterClick

        is AnnotationsEvent.SelectBook -> mapBookOrNull(event.bookId)

        AnnotationsEvent.OpenPeriods -> AnnotationsUiEvent.OnPeriodFilterClick

        is AnnotationsEvent.SelectPeriod -> AnnotationsUiEvent.OnPeriodSelected(event.period)

        AnnotationsEvent.DismissMenu -> AnnotationsUiEvent.OnFilterMenuDismiss

        is AnnotationsEvent.ApplyRange -> AnnotationsUiEvent.OnCustomRangeApply(
            startUtcMillis = event.start.toUtcMillis(),
            endUtcMillis = event.end?.toUtcMillis(),
        )

        AnnotationsEvent.DismissRange -> AnnotationsUiEvent.OnCustomRangeDismiss

        AnnotationsEvent.ClearFilters -> AnnotationsUiEvent.OnClearFiltersClick

        is AnnotationsEvent.Open -> state.findItem(event.key)?.let { item -> AnnotationsUiEvent.OnItemClick(item) }

        is AnnotationsEvent.OpenItemMenu ->
            state.findItem(event.key)?.let { item -> AnnotationsUiEvent.OnItemMenuClick(item) }

        AnnotationsEvent.DismissItemMenu -> AnnotationsUiEvent.OnItemMenuDismiss

        is AnnotationsEvent.OpenInChapter ->
            state.mapMenuOption(event.key) { item -> AnnotationsUiEvent.OnOpenInChapterClick(item) }

        is AnnotationsEvent.OpenNote -> state.mapMenuOption(event.key) { item -> AnnotationsUiEvent.OnNoteClick(item) }

        is AnnotationsEvent.Share -> state.mapMenuOption(event.key) { item -> AnnotationsUiEvent.OnShareClick(item) }

        is AnnotationsEvent.Remove -> state.mapMenuOption(event.key) { item -> AnnotationsUiEvent.OnRemoveClick(item) }

        AnnotationsEvent.ConfirmRemoval ->
            state.pendingRemoval?.let { item -> AnnotationsUiEvent.OnRemoveConfirm(item) }

        AnnotationsEvent.CancelRemoval -> AnnotationsUiEvent.OnRemoveCancel

        is AnnotationsEvent.UseVersion -> AnnotationsUiEvent.OnUseVersionClick(
            bibleVersionId = event.id,
            isEmptyState = state.content.valueOrNull()?.totalCount == 0,
        )
    }

    private fun mapContent(content: AnnotationsContentUiModel): AnnotationsContentState = AnnotationsContentState(
        totalCount = content.totalCount,
        shownCount = content.shownCount,
        types = content.typeFilters.map { filter ->
            TypeFilterState(
                type = filter.type,
                isSelected = filter.isSelected,
            )
        },
        colors = content.colorFilters.map { filter ->
            ColorFilterState(
                color = filter.color.toState(),
                count = filter.count,
                isSelected = filter.isSelected,
            )
        },
        books = content.bookFilters.map { filter ->
            BookFilterState(
                bookId = filter.bookId?.name,
                count = filter.count,
                isSelected = filter.isSelected,
            )
        },
        periods = content.periodFilters.map { filter ->
            PeriodFilterState(
                period = filter.period,
                count = filter.count,
                isSelected = filter.isSelected,
            )
        },
        rangeStart = content.customRange?.start,
        rangeEnd = content.customRange?.end,
        today = content.today,
        hasActiveFilters = content.hasActiveFilters,
        groups = content.groups.map(::mapGroup),
        otherVersions = content.otherVersions.map { version ->
            OtherVersionState(
                id = version.bibleVersionId,
                abbreviation = version.versionAbbreviation,
                count = version.count,
            )
        },
    )

    private fun mapGroup(group: AnnotationGroupUiModel): AnnotationGroupState {
        val monthOfYear = group.label as? AnnotationGroupLabel.MonthOfYear
        return AnnotationGroupState(
            kind = when (group.label) {
                AnnotationGroupLabel.Today -> AnnotationGroupKind.Today
                AnnotationGroupLabel.Yesterday -> AnnotationGroupKind.Yesterday
                is AnnotationGroupLabel.MonthOfYear -> AnnotationGroupKind.Month
            },
            month = monthOfYear?.month?.number,
            year = monthOfYear?.year,
            items = group.items.map(::mapItem),
        )
    }

    private fun mapItem(item: AnnotationItemUiModel): AnnotationItemState = AnnotationItemState(
        key = item.key,
        bookId = item.passage.chapter.bookId.name,
        chapterNumber = item.passage.chapter.chapterNumber,
        verseNumbers = item.passage.verseNumbers.toVerseNumbersLabel(),
        versionAbbreviation = item.versionAbbreviation,
        text = item.text,
        color = item.passage.highlightColor?.toState(),
        isSaved = item.passage.isSaved,
        note = item.passage.note?.text,
        isHandwritten = item.passage.note?.hasDrawing == true,
        phrases = item.phrases.map { phrase ->
            AnnotationPhraseState(
                quote = phrase.quote,
                color = phrase.color.toState(),
            )
        },
    )

    private fun mapBookOrNull(bookId: String?): AnnotationsUiEvent? {
        val book = bookId?.let { id -> BookId.entries.find { it.name == id } ?: return null }
        return AnnotationsUiEvent.OnBookSelected(book)
    }

    private fun AnnotationsUiState.findItem(key: String): AnnotationItemUiModel? = content
        .valueOrNull()
        ?.groups
        ?.firstNotNullOfOrNull { group -> group.items.find { item -> item.key == key } }

    private fun AnnotationsUiState.mapMenuOption(
        key: String,
        toEvent: (AnnotationItemUiModel) -> AnnotationsUiEvent,
    ): AnnotationsUiEvent = findItem(key)?.let(toEvent) ?: AnnotationsUiEvent.OnItemMenuDismiss

    // Why: the ViewModel reads the days as Material's range picker hands them over.
    private fun LocalDate.toUtcMillis(): Long = atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
}
