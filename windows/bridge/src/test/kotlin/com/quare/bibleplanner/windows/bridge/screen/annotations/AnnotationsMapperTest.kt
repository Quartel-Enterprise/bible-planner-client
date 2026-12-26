package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.core.model.book.BookId
import com.quare.bibleplanner.core.model.book.ChapterRef
import com.quare.bibleplanner.core.verseannotations.domain.model.AnnotatedPassage
import com.quare.bibleplanner.core.verseannotations.domain.model.HighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.PresetHighlightColor
import com.quare.bibleplanner.core.verseannotations.domain.model.VerseNote
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationDateRange
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupLabel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationGroupUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationItemUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPhraseUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsContentUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiAction
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiEvent
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationsUiState
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.BookFilterUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.ColorFilterUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.OtherVersionAnnotationsUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.PeriodFilterUiModel
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.TypeFilterUiModel
import com.quare.bibleplanner.windows.bridge.screen.verses.HighlightColorState
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import software.quare.loadable.Loadable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

internal class AnnotationsMapperTest {
    private val mapper = AnnotationsMapper()
    private val today = LocalDate.parse("2026-12-26")
    private val teal = HighlightColor.Preset(PresetHighlightColor.TEAL)
    private val customColor = HighlightColor.Custom(
        hue = 200,
        saturation = 80,
        lightness = 60,
    )
    private val tealState = HighlightColorState(
        key = "teal",
        hue = null,
        saturation = null,
        lightness = null,
    )
    private val customColorState = HighlightColorState(
        key = "c:200:60",
        hue = 200,
        saturation = 80,
        lightness = 60,
    )

    @Test
    fun `GIVEN annotations that load WHEN mapping the state THEN there is no content yet`() {
        // Given
        val state = state(
            content = Loadable.Loading,
            searchQuery = "light",
        )

        // When
        val mapped = mapper.mapState(state)

        // Then
        assertEquals(
            AnnotationsState(
                searchQuery = "light",
                isRangePickerOpen = false,
                pendingRemoval = null,
                content = null,
            ),
            mapped,
        )
    }

    @Test
    fun `GIVEN the range picker open and closed WHEN mapping the state THEN only the first is open`() {
        // Given
        val states = listOf(true, false).map { isOpen -> state(isCustomRangePickerOpen = isOpen) }

        // When
        val open = states.map { state -> mapper.mapState(state).isRangePickerOpen }

        // Then
        assertEquals(listOf(true, false), open)
    }

    @Test
    fun `GIVEN a removal being asked about WHEN mapping the state THEN has the passage to name`() {
        // Given
        val state = state(pendingRemoval = item(verseNumbers = listOf(3, 4, 6)))

        // When
        val pendingRemoval = mapper.mapState(state).pendingRemoval

        // Then
        assertEquals(
            PendingRemovalState(
                bookId = "GEN",
                chapterNumber = 1,
                verseNumbers = "3-4, 6",
            ),
            pendingRemoval,
        )
    }

    @Test
    fun `GIVEN filters WHEN mapping the state THEN each has its count and whether it is selected`() {
        // Given
        val state = loadedState(
            content().copy(
                typeFilters = listOf(
                    TypeFilterUiModel(
                        type = AnnotationTypeFilter.ALL,
                        count = 4,
                        isSelected = false,
                    ),
                    TypeFilterUiModel(
                        type = AnnotationTypeFilter.SAVED,
                        count = 1,
                        isSelected = true,
                    ),
                ),
                colorFilters = listOf(
                    ColorFilterUiModel(
                        color = teal,
                        count = 2,
                        isSelected = false,
                    ),
                    ColorFilterUiModel(
                        color = customColor,
                        count = 1,
                        isSelected = true,
                    ),
                ),
                bookFilters = listOf(
                    BookFilterUiModel(
                        bookId = null,
                        count = 4,
                        isSelected = true,
                    ),
                    BookFilterUiModel(
                        bookId = BookId.GEN,
                        count = 3,
                        isSelected = false,
                    ),
                ),
                periodFilters = listOf(
                    PeriodFilterUiModel(
                        period = AnnotationPeriod.ANY,
                        count = 4,
                        isSelected = false,
                    ),
                    PeriodFilterUiModel(
                        period = AnnotationPeriod.LAST_30_DAYS,
                        count = 2,
                        isSelected = true,
                    ),
                ),
            ),
        )

        // When
        val content = assertNotNull(mapper.mapState(state).content)

        // Then
        assertEquals(
            listOf(
                TypeFilterState(
                    type = AnnotationTypeFilter.ALL,
                    isSelected = false,
                ),
                TypeFilterState(
                    type = AnnotationTypeFilter.SAVED,
                    isSelected = true,
                ),
            ),
            content.types,
        )
        assertEquals(
            listOf(
                ColorFilterState(
                    color = tealState,
                    count = 2,
                    isSelected = false,
                ),
                ColorFilterState(
                    color = customColorState,
                    count = 1,
                    isSelected = true,
                ),
            ),
            content.colors,
        )
        assertEquals(
            listOf(
                BookFilterState(
                    bookId = null,
                    count = 4,
                    isSelected = true,
                ),
                BookFilterState(
                    bookId = "GEN",
                    count = 3,
                    isSelected = false,
                ),
            ),
            content.books,
        )
        assertEquals(
            listOf(
                PeriodFilterState(
                    period = AnnotationPeriod.ANY,
                    count = 4,
                    isSelected = false,
                ),
                PeriodFilterState(
                    period = AnnotationPeriod.LAST_30_DAYS,
                    count = 2,
                    isSelected = true,
                ),
            ),
            content.periods,
        )
    }

    @Test
    fun `GIVEN no range applied WHEN mapping the state THEN has no start and no end`() {
        // Given
        val state = loadedState(content().copy(customRange = null))

        // When
        val content = assertNotNull(mapper.mapState(state).content)

        // Then
        assertNull(content.rangeStart)
        assertNull(content.rangeEnd)
        assertEquals(today, content.today)
    }

    @Test
    fun `GIVEN a range applied WHEN mapping the state THEN has its two days`() {
        // Given
        val state = loadedState(
            content().copy(
                customRange = AnnotationDateRange(
                    start = LocalDate.parse("2026-12-01"),
                    end = LocalDate.parse("2026-12-05"),
                ),
            ),
        )

        // When
        val content = assertNotNull(mapper.mapState(state).content)

        // Then
        assertEquals(LocalDate.parse("2026-12-01"), content.rangeStart)
        assertEquals(LocalDate.parse("2026-12-05"), content.rangeEnd)
    }

    @Test
    fun `GIVEN a filtered list WHEN mapping the state THEN has the total apart from what it shows`() {
        // Given
        val state = loadedState(
            content(totalCount = 4).copy(
                shownCount = 1,
                hasActiveFilters = true,
            ),
        )

        // When
        val content = assertNotNull(mapper.mapState(state).content)

        // Then
        assertEquals(4, content.totalCount)
        assertEquals(1, content.shownCount)
        assertEquals(true, content.hasActiveFilters)
    }

    @Test
    fun `GIVEN annotations in other versions WHEN mapping the state THEN has each version with its count`() {
        // Given
        val state = loadedState(
            content().copy(
                otherVersions = listOf(
                    OtherVersionAnnotationsUiModel(
                        bibleVersionId = "naa-id",
                        versionAbbreviation = "NAA",
                        count = 2,
                    ),
                ),
            ),
        )

        // When
        val content = assertNotNull(mapper.mapState(state).content)

        // Then
        assertEquals(
            listOf(
                OtherVersionState(
                    id = "naa-id",
                    abbreviation = "NAA",
                    count = 2,
                ),
            ),
            content.otherVersions,
        )
    }

    @Test
    fun `GIVEN groups of every kind WHEN mapping the state THEN only a month has a number and a past one its year`() {
        // Given
        val labels = listOf(
            AnnotationGroupLabel.Today,
            AnnotationGroupLabel.Yesterday,
            AnnotationGroupLabel.MonthOfYear(
                month = Month.JANUARY,
                year = null,
            ),
            AnnotationGroupLabel.MonthOfYear(
                month = Month.DECEMBER,
                year = 2025,
            ),
        )
        val state = loadedState(
            content().copy(
                groups = labels.map { label ->
                    AnnotationGroupUiModel(
                        label = label,
                        items = emptyList(),
                    )
                },
            ),
        )

        // When
        val groups = mapper.mapState(state).content?.groups

        // Then
        assertEquals(
            listOf(
                group(kind = AnnotationGroupKind.Today),
                group(kind = AnnotationGroupKind.Yesterday),
                group(
                    kind = AnnotationGroupKind.Month,
                    month = 1,
                ),
                group(
                    kind = AnnotationGroupKind.Month,
                    month = 12,
                    year = 2025,
                ),
            ),
            groups,
        )
    }

    @Test
    fun `GIVEN a passage with every annotation WHEN mapping the state THEN its item has them all`() {
        // Given
        val state = loadedState(
            content(
                item(
                    verseNumbers = listOf(3, 4, 6),
                    color = customColor,
                    isSaved = true,
                    note = note(
                        text = "A note",
                        drawingUpdatedAtEpochMillis = 1L,
                    ),
                    phrases = listOf(
                        AnnotationPhraseUiModel(
                            quote = "A phrase",
                            color = teal,
                        ),
                    ),
                ),
            ),
        )

        // When
        val items = mapItems(state)

        // Then
        assertEquals(
            listOf(
                AnnotationItemState(
                    key = "first",
                    bookId = "GEN",
                    chapterNumber = 1,
                    verseNumbers = "3-4, 6",
                    versionAbbreviation = "NVI",
                    text = "A verse",
                    color = customColorState,
                    isSaved = true,
                    note = "A note",
                    isHandwritten = true,
                    phrases = listOf(
                        AnnotationPhraseState(
                            quote = "A phrase",
                            color = tealState,
                        ),
                    ),
                ),
            ),
            items,
        )
    }

    @Test
    fun `GIVEN a passage with only a phrase highlighted WHEN mapping the state THEN has no color of its own`() {
        // Given
        val phrase = AnnotationPhraseUiModel(
            quote = "A phrase",
            color = teal,
        )
        val state = loadedState(content(item(phrases = listOf(phrase))))

        // When
        val item = mapItems(state).single()

        // Then
        assertNull(item.color)
        assertEquals(false, item.isSaved)
        assertEquals(listOf("A phrase"), item.phrases.map(AnnotationPhraseState::quote))
    }

    @Test
    fun `GIVEN no note and a typed and a handwritten one WHEN mapping the state THEN tells the three apart`() {
        // Given
        val state = loadedState(
            content(
                item(note = null),
                item(note = note(text = "A note")),
                item(
                    note = note(
                        text = "",
                        drawingUpdatedAtEpochMillis = 1L,
                    ),
                ),
            ),
        )

        // When
        val notes = mapItems(state).map { item -> item.note to item.isHandwritten }

        // Then
        assertEquals(
            listOf(
                null to false,
                "A note" to false,
                "" to true,
            ),
            notes,
        )
    }

    @Test
    fun `GIVEN an annotation removed WHEN mapping the action THEN tells the app`() {
        // Given
        val uiAction = AnnotationsUiAction.NotifyAnnotationRemoved

        // When
        val action = mapper.mapAction(uiAction)

        // Then
        assertEquals(AnnotationsAction.Removed, action)
    }

    @Test
    fun `GIVEN every event without a passage WHEN mapping THEN each becomes the one of the shared ViewModel`() {
        // Given
        val annotationsEvents = listOf(
            AnnotationsEvent.Back,
            AnnotationsEvent.Search(query = "light"),
            AnnotationsEvent.SelectType(filter = AnnotationTypeFilter.NOTES),
            AnnotationsEvent.SelectColor(colorKey = "teal"),
            AnnotationsEvent.SelectColor(colorKey = "c:200:60"),
            AnnotationsEvent.OpenBooks,
            AnnotationsEvent.SelectBook(bookId = null),
            AnnotationsEvent.SelectBook(bookId = "GEN"),
            AnnotationsEvent.OpenPeriods,
            AnnotationsEvent.SelectPeriod(period = AnnotationPeriod.CUSTOM),
            AnnotationsEvent.DismissMenu,
            AnnotationsEvent.DismissRange,
            AnnotationsEvent.ClearFilters,
            AnnotationsEvent.DismissItemMenu,
            AnnotationsEvent.CancelRemoval,
        )

        // When
        val events = annotationsEvents.map(::mapEvent)

        // Then
        assertEquals(
            listOf<AnnotationsUiEvent?>(
                AnnotationsUiEvent.OnBackClick,
                AnnotationsUiEvent.OnSearchQueryChange("light"),
                AnnotationsUiEvent.OnTypeFilterClick(AnnotationTypeFilter.NOTES),
                AnnotationsUiEvent.OnColorFilterClick(teal),
                AnnotationsUiEvent.OnColorFilterClick(customColor),
                AnnotationsUiEvent.OnBookFilterClick,
                AnnotationsUiEvent.OnBookSelected(null),
                AnnotationsUiEvent.OnBookSelected(BookId.GEN),
                AnnotationsUiEvent.OnPeriodFilterClick,
                AnnotationsUiEvent.OnPeriodSelected(AnnotationPeriod.CUSTOM),
                AnnotationsUiEvent.OnFilterMenuDismiss,
                AnnotationsUiEvent.OnCustomRangeDismiss,
                AnnotationsUiEvent.OnClearFiltersClick,
                AnnotationsUiEvent.OnItemMenuDismiss,
                AnnotationsUiEvent.OnRemoveCancel,
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a range with an end and one without WHEN applying THEN its days are midnights in UTC`() {
        // Given
        val ranges = listOf(LocalDate.parse("1970-01-03"), null).map { end ->
            AnnotationsEvent.ApplyRange(
                start = LocalDate.parse("1970-01-02"),
                end = end,
            )
        }

        // When
        val events = ranges.map(::mapEvent)

        // Then
        assertEquals(
            listOf<AnnotationsUiEvent?>(
                AnnotationsUiEvent.OnCustomRangeApply(
                    startUtcMillis = 86_400_000L,
                    endUtcMillis = 172_800_000L,
                ),
                AnnotationsUiEvent.OnCustomRangeApply(
                    startUtcMillis = 86_400_000L,
                    endUtcMillis = null,
                ),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN colors and books the app does not know WHEN selecting them THEN there is no event`() {
        // Given
        val unknownEvents = listOf(
            AnnotationsEvent.SelectColor(colorKey = ""),
            AnnotationsEvent.SelectColor(colorKey = "blue"),
            AnnotationsEvent.SelectColor(colorKey = "c:red:60"),
            AnnotationsEvent.SelectBook(bookId = ""),
            AnnotationsEvent.SelectBook(bookId = "XYZ"),
        )

        // When
        val events = unknownEvents.mapNotNull(::mapEvent)

        // Then
        assertEquals(emptyList(), events)
    }

    @Test
    fun `GIVEN a passage of a later group WHEN mapping its events THEN each has that passage`() {
        // Given
        val second = item(key = "second")
        val state = loadedState(
            content().copy(
                groups = listOf(
                    AnnotationGroupUiModel(
                        label = AnnotationGroupLabel.Today,
                        items = listOf(item(key = "first")),
                    ),
                    AnnotationGroupUiModel(
                        label = AnnotationGroupLabel.Yesterday,
                        items = listOf(item(key = "other"), second),
                    ),
                ),
            ),
        )

        // When
        val events = passageEvents("second").map { event -> mapEvent(event, state) }

        // Then
        assertEquals(
            listOf<AnnotationsUiEvent?>(
                AnnotationsUiEvent.OnItemClick(second),
                AnnotationsUiEvent.OnItemMenuClick(second),
                AnnotationsUiEvent.OnOpenInChapterClick(second),
                AnnotationsUiEvent.OnNoteClick(second),
                AnnotationsUiEvent.OnShareClick(second),
                AnnotationsUiEvent.OnRemoveClick(second),
            ),
            events,
        )
    }

    @Test
    fun `GIVEN a passage that is gone WHEN mapping its events THEN only the options of its menu dismiss the menu`() {
        // Given
        val states = listOf(
            loadedState(content(item(key = "first"))),
            state(content = Loadable.Loading),
        )

        // When
        val events = states.map { state -> passageEvents("gone").map { event -> mapEvent(event, state) } }

        // Then
        val expected = listOf<AnnotationsUiEvent?>(
            null,
            null,
            AnnotationsUiEvent.OnItemMenuDismiss,
            AnnotationsUiEvent.OnItemMenuDismiss,
            AnnotationsUiEvent.OnItemMenuDismiss,
            AnnotationsUiEvent.OnItemMenuDismiss,
        )
        assertEquals(listOf(expected, expected), events)
    }

    @Test
    fun `GIVEN a pending removal and none WHEN confirming THEN only the first removes its passage`() {
        // Given
        val pending = item()
        val states = listOf(pending, null).map { item -> state(pendingRemoval = item) }

        // When
        val events = states.map { state -> mapEvent(AnnotationsEvent.ConfirmRemoval, state) }

        // Then
        assertEquals(listOf(AnnotationsUiEvent.OnRemoveConfirm(pending), null), events)
    }

    @Test
    fun `GIVEN nothing marked and filters that hide it all WHEN using a version THEN only the first is empty`() {
        // Given
        val states = listOf(0, 4).map { totalCount -> loadedState(content(totalCount = totalCount)) }

        // When
        val events = states.map { state -> mapEvent(AnnotationsEvent.UseVersion(id = "NAA"), state) }

        // Then
        assertEquals(
            listOf<AnnotationsUiEvent?>(
                AnnotationsUiEvent.OnUseVersionClick(
                    bibleVersionId = "NAA",
                    isEmptyState = true,
                ),
                AnnotationsUiEvent.OnUseVersionClick(
                    bibleVersionId = "NAA",
                    isEmptyState = false,
                ),
            ),
            events,
        )
    }

    private fun mapEvent(
        event: AnnotationsEvent,
        state: AnnotationsUiState = loadedState(content()),
    ): AnnotationsUiEvent? = mapper.mapEventOrNull(
        event = event,
        state = state,
    )

    private fun mapItems(state: AnnotationsUiState): List<AnnotationItemState> =
        assertNotNull(mapper.mapState(state).content).groups.flatMap(AnnotationGroupState::items)

    private fun passageEvents(key: String): List<AnnotationsEvent> = listOf(
        AnnotationsEvent.Open(key),
        AnnotationsEvent.OpenItemMenu(key),
        AnnotationsEvent.OpenInChapter(key),
        AnnotationsEvent.OpenNote(key),
        AnnotationsEvent.Share(key),
        AnnotationsEvent.Remove(key),
    )

    private fun group(
        kind: AnnotationGroupKind,
        month: Int? = null,
        year: Int? = null,
    ): AnnotationGroupState = AnnotationGroupState(
        kind = kind,
        month = month,
        year = year,
        items = emptyList(),
    )

    private fun loadedState(content: AnnotationsContentUiModel): AnnotationsUiState =
        state(content = Loadable.Loaded(content))

    private fun state(
        content: Loadable<AnnotationsContentUiModel> = Loadable.Loaded(content()),
        pendingRemoval: AnnotationItemUiModel? = null,
        isCustomRangePickerOpen: Boolean = false,
        searchQuery: String = "",
    ): AnnotationsUiState = AnnotationsUiState(
        content = content,
        openMenuItemKey = null,
        openFilterMenu = null,
        pendingRemoval = pendingRemoval,
        isCustomRangePickerOpen = isCustomRangePickerOpen,
        isSearchOpen = false,
        searchQuery = searchQuery,
        noteDrawings = emptyMap(),
    )

    private fun content(
        vararg items: AnnotationItemUiModel,
        totalCount: Int = items.size,
    ): AnnotationsContentUiModel = AnnotationsContentUiModel(
        totalCount = totalCount,
        shownCount = items.size,
        typeFilters = emptyList(),
        colorFilters = emptyList(),
        bookFilters = emptyList(),
        periodFilters = emptyList(),
        selectedBookId = null,
        selectedPeriod = AnnotationPeriod.ANY,
        customRange = null,
        today = today,
        hasActiveFilters = false,
        groups = listOf(
            AnnotationGroupUiModel(
                label = AnnotationGroupLabel.Today,
                items = items.toList(),
            ),
        ),
        otherVersions = emptyList(),
    )

    private fun item(
        key: String = "first",
        verseNumbers: List<Int> = listOf(3),
        color: HighlightColor? = null,
        isSaved: Boolean = false,
        note: VerseNote? = null,
        phrases: List<AnnotationPhraseUiModel> = emptyList(),
    ): AnnotationItemUiModel = AnnotationItemUiModel(
        key = key,
        passage = AnnotatedPassage(
            chapter = chapter(),
            verseNumbers = verseNumbers,
            highlightColor = color,
            highlightRanges = emptyList(),
            isSaved = isSaved,
            note = note,
            updatedAtEpochMillis = 0L,
        ),
        text = "A verse",
        phrases = phrases,
        versionAbbreviation = "NVI",
    )

    private fun note(
        text: String,
        drawingUpdatedAtEpochMillis: Long? = null,
    ): VerseNote = VerseNote(
        id = "note-1",
        chapter = chapter(),
        verseNumbers = listOf(3),
        text = text,
        drawingUpdatedAtEpochMillis = drawingUpdatedAtEpochMillis,
        createdAtEpochMillis = 0L,
        updatedAtEpochMillis = 0L,
    )

    private fun chapter(): ChapterRef = ChapterRef(
        bibleVersionId = "NVI",
        bookId = BookId.GEN,
        chapterNumber = 1,
    )
}
