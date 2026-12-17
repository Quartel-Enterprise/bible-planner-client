package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsEventNames
import com.quare.bibleplanner.core.provider.analytics.domain.model.AnalyticsParams
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackEvent
import com.quare.bibleplanner.core.search.presentation.model.FilterOptionModel
import com.quare.bibleplanner.core.search.presentation.model.NameSortOrder
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeFilterType
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeListOptionsModel
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class EpisodeListOptionsTest {
    private lateinit var listOptions: EpisodeListOptions
    private lateinit var trackedEvents: MutableList<Pair<String, Map<String, Any>>>

    @BeforeTest
    fun setUp() {
        trackedEvents = mutableListOf()
        listOptions = EpisodeListOptions(TrackEvent { name, params -> trackedEvents += name to params })
    }

    @Test
    fun `GIVEN nothing picked WHEN reading the options THEN has no order no filter and menus closed`() {
        // When
        val state = listOptions.state.value

        // Then
        assertEquals(
            EpisodeListOptionsModel(
                activeFilters = emptySet(),
                filterOptions = EpisodeFilterType.entries.map { type ->
                    FilterOptionModel(
                        type = type,
                        isSelected = false,
                    )
                },
                sortOrder = null,
                isFilterMenuVisible = false,
                isSortMenuVisible = false,
            ),
            state,
        )
    }

    @Test
    fun `GIVEN the sort menu closed WHEN toggling it THEN opens it`() {
        // When
        listOptions.toggleSortMenu()

        // Then
        assertTrue(listOptions.state.value.isSortMenuVisible)
    }

    @Test
    fun `GIVEN the sort menu open WHEN toggling it THEN closes it`() {
        // Given
        listOptions.toggleSortMenu()

        // When
        listOptions.toggleSortMenu()

        // Then
        assertFalse(listOptions.state.value.isSortMenuVisible)
    }

    @Test
    fun `GIVEN the sort menu open WHEN dismissing it THEN closes it`() {
        // Given
        listOptions.toggleSortMenu()

        // When
        listOptions.dismissSortMenu()

        // Then
        assertFalse(listOptions.state.value.isSortMenuVisible)
    }

    @Test
    fun `GIVEN the filter menu closed WHEN toggling it THEN opens it without opening the sort menu`() {
        // When
        listOptions.toggleFilterMenu()

        // Then
        assertTrue(listOptions.state.value.isFilterMenuVisible)
        assertFalse(listOptions.state.value.isSortMenuVisible)
    }

    @Test
    fun `GIVEN the filter menu open WHEN dismissing it THEN closes it`() {
        // Given
        listOptions.toggleFilterMenu()

        // When
        listOptions.dismissFilterMenu()

        // Then
        assertFalse(listOptions.state.value.isFilterMenuVisible)
    }

    @Test
    fun `GIVEN the sort menu open WHEN picking A to Z THEN turns it on closes the menu and tracks it`() {
        // Given
        listOptions.toggleSortMenu()

        // When
        listOptions.selectSortOrder(NameSortOrder.AlphabeticalAscending)

        // Then
        assertEquals(NameSortOrder.AlphabeticalAscending, listOptions.state.value.sortOrder)
        assertFalse(listOptions.state.value.isSortMenuVisible)
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODES_SORT_CHANGED to mapOf<String, Any>(
                    AnalyticsParams.SORT_ORDER to "alphabetical_ascending",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN A to Z on WHEN picking Z to A THEN switches the order and tracks it`() {
        // Given
        listOptions.selectSortOrder(NameSortOrder.AlphabeticalAscending)
        trackedEvents.clear()

        // When
        listOptions.selectSortOrder(NameSortOrder.AlphabeticalDescending)

        // Then
        assertEquals(NameSortOrder.AlphabeticalDescending, listOptions.state.value.sortOrder)
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODES_SORT_CHANGED to mapOf<String, Any>(
                    AnalyticsParams.SORT_ORDER to "alphabetical_descending",
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN A to Z on WHEN picking A to Z again THEN turns the order off without tracking a change`() {
        // Given
        listOptions.selectSortOrder(NameSortOrder.AlphabeticalAscending)
        listOptions.toggleSortMenu()
        trackedEvents.clear()

        // When
        listOptions.selectSortOrder(NameSortOrder.AlphabeticalAscending)

        // Then
        assertNull(listOptions.state.value.sortOrder)
        assertFalse(listOptions.state.value.isSortMenuVisible)
        assertEquals(emptyList(), trackedEvents)
    }

    @Test
    fun `GIVEN the filter menu open WHEN turning a filter on THEN applies it closes the menu and tracks it on`() {
        // Given
        listOptions.toggleFilterMenu()

        // When
        listOptions.toggleFilter(EpisodeFilterType.InProgress)

        // Then
        assertEquals(setOf(EpisodeFilterType.InProgress), listOptions.state.value.activeFilters)
        assertFalse(listOptions.state.value.isFilterMenuVisible)
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODES_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "in_progress",
                    AnalyticsParams.IS_ACTIVE to true,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN a filter on WHEN toggling it again THEN turns it off and tracks it off`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.Downloaded)
        trackedEvents.clear()

        // When
        listOptions.toggleFilter(EpisodeFilterType.Downloaded)

        // Then
        assertEquals(emptySet(), listOptions.state.value.activeFilters)
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODES_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "downloaded",
                    AnalyticsParams.IS_ACTIVE to false,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN the Old Testament on WHEN turning the New Testament on THEN keeps only the New Testament`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.OldTestament)

        // When
        listOptions.toggleFilter(EpisodeFilterType.NewTestament)

        // Then
        assertEquals(setOf(EpisodeFilterType.NewTestament), listOptions.state.value.activeFilters)
    }

    @Test
    fun `GIVEN not started on WHEN turning completed on THEN keeps only completed`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.NotStarted)

        // When
        listOptions.toggleFilter(EpisodeFilterType.Completed)

        // Then
        assertEquals(setOf(EpisodeFilterType.Completed), listOptions.state.value.activeFilters)
    }

    @Test
    fun `GIVEN completed on WHEN turning in progress on THEN keeps only in progress`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.Completed)

        // When
        listOptions.toggleFilter(EpisodeFilterType.InProgress)

        // Then
        assertEquals(setOf(EpisodeFilterType.InProgress), listOptions.state.value.activeFilters)
    }

    @Test
    fun `GIVEN a testament and a progress filter on WHEN turning downloaded on THEN keeps all three`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.OldTestament)
        listOptions.toggleFilter(EpisodeFilterType.InProgress)

        // When
        listOptions.toggleFilter(EpisodeFilterType.Downloaded)

        // Then
        assertEquals(
            setOf(EpisodeFilterType.OldTestament, EpisodeFilterType.InProgress, EpisodeFilterType.Downloaded),
            listOptions.state.value.activeFilters,
        )
    }

    @Test
    fun `GIVEN the Old Testament on WHEN turning not started on THEN keeps both kinds`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.OldTestament)

        // When
        listOptions.toggleFilter(EpisodeFilterType.NotStarted)

        // Then
        assertEquals(
            setOf(EpisodeFilterType.OldTestament, EpisodeFilterType.NotStarted),
            listOptions.state.value.activeFilters,
        )
    }

    @Test
    fun `GIVEN the Old Testament on WHEN turning the New Testament on THEN tracks the New Testament as on`() {
        // Given
        listOptions.toggleFilter(EpisodeFilterType.OldTestament)
        trackedEvents.clear()

        // When
        listOptions.toggleFilter(EpisodeFilterType.NewTestament)

        // Then
        assertEquals(
            listOf(
                AnalyticsEventNames.EPISODES_FILTER_TOGGLED to mapOf<String, Any>(
                    AnalyticsParams.FILTER_TYPE to "new_testament",
                    AnalyticsParams.IS_ACTIVE to true,
                ),
            ),
            trackedEvents,
        )
    }

    @Test
    fun `GIVEN every filter WHEN turning each on THEN tracks its analytics name`() {
        // Given
        val filterTypes = EpisodeFilterType.entries

        // When
        filterTypes.forEach(listOptions::toggleFilter)

        // Then
        assertEquals(
            listOf("old_testament", "new_testament", "not_started", "in_progress", "completed", "downloaded"),
            trackedEvents.map { (_, params) -> params[AnalyticsParams.FILTER_TYPE] },
        )
    }
}
