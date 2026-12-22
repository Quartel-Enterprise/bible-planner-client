package com.quare.bibleplanner.feature.daystudy.presentation.viewmodel

import com.quare.bibleplanner.feature.daystudy.domain.model.DayStudyPanelRatio
import com.quare.bibleplanner.feature.daystudy.domain.usecase.FakeDayStudyPanelRatioRepository
import com.quare.bibleplanner.feature.daystudy.domain.usecase.ObserveDayStudyPanelReadingFractionUseCase
import com.quare.bibleplanner.feature.daystudy.domain.usecase.SetDayStudyPanelReadingFractionUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
internal class DayStudyPanelViewModelTest {
    private val testDispatcher = UnconfinedTestDispatcher()
    private val isStudyPaneOpen = MutableSharedFlow<Boolean>(replay = 1)
    private lateinit var viewModel: DayStudyPanelViewModel
    private lateinit var repository: FakeDayStudyPanelRatioRepository

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `GIVEN no stored fraction WHEN observing THEN exposes no saved share`() = runTest(testDispatcher) {
        // Given
        prepareScenario(storedFraction = null)

        // When
        val fraction = viewModel.savedReadingFraction.value

        // Then
        assertNull(fraction)
    }

    @Test
    fun `GIVEN a stored fraction WHEN observing THEN exposes it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(storedFraction = 0.5f)

        // When
        val fraction = viewModel.savedReadingFraction.value

        // Then
        assertEquals(0.5f, fraction)
    }

    @Test
    fun `GIVEN a drag beyond the limits WHEN changing the fraction THEN stores and exposes the clamped value`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(storedFraction = null)

            // When
            viewModel.onReadingFractionChanged(0.9f)

            // Then
            assertEquals(DayStudyPanelRatio.MAX, repository.lastSetFraction)
            assertEquals(DayStudyPanelRatio.MAX, viewModel.savedReadingFraction.value)
        }

    @Test
    fun `GIVEN the remembered choice not read yet WHEN observing the pane THEN it is unknown`() =
        runTest(testDispatcher) {
            // Given
            prepareScenario(storedFraction = null)

            // When
            val isOpen = viewModel.isStudyPaneOpen.value

            // Then
            assertNull(isOpen)
        }

    @Test
    fun `GIVEN a pane remembered as open WHEN observing the pane THEN it is open`() = runTest(testDispatcher) {
        // Given
        isStudyPaneOpen.emit(true)
        prepareScenario(storedFraction = null)

        // When
        val isOpen = viewModel.isStudyPaneOpen.value

        // Then
        assertEquals(true, isOpen)
    }

    @Test
    fun `GIVEN a pane remembered as closed WHEN observing the pane THEN it is closed`() = runTest(testDispatcher) {
        // Given
        isStudyPaneOpen.emit(false)
        prepareScenario(storedFraction = null)

        // When
        val isOpen = viewModel.isStudyPaneOpen.value

        // Then
        assertEquals(false, isOpen)
    }

    @Test
    fun `GIVEN an unread choice WHEN it is read and then changes THEN the pane follows it`() = runTest(testDispatcher) {
        // Given
        prepareScenario(storedFraction = null)
        val states = mutableListOf<Boolean?>()
        backgroundScope.launch { viewModel.isStudyPaneOpen.collect { state -> states += state } }

        // When
        listOf(true, false, true).forEach { isOpen -> isStudyPaneOpen.emit(isOpen) }

        // Then
        assertEquals(listOf(null, true, false, true), states)
    }

    private fun prepareScenario(storedFraction: Float?) {
        repository = FakeDayStudyPanelRatioRepository(storedFraction)
        viewModel = DayStudyPanelViewModel(
            setReadingFraction = SetDayStudyPanelReadingFractionUseCase(repository),
            observeReadingFraction = ObserveDayStudyPanelReadingFractionUseCase(repository),
            observeStudyPaneOpen = { isStudyPaneOpen },
        )
    }
}
