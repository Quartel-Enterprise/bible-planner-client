package com.quare.bibleplanner.feature.daystudy.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.chapterstudy.domain.usecase.ObserveStudyPaneOpen
import com.quare.bibleplanner.feature.daystudy.domain.usecase.ObserveDayStudyPanelReadingFractionUseCase
import com.quare.bibleplanner.feature.daystudy.domain.usecase.SetDayStudyPanelReadingFractionUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DayStudyPanelViewModel(
    private val setReadingFraction: SetDayStudyPanelReadingFractionUseCase,
    observeReadingFraction: ObserveDayStudyPanelReadingFractionUseCase,
    observeStudyPaneOpen: ObserveStudyPaneOpen,
) : ViewModel() {
    // Why: null until the person drags the divider, see DayStudyPanelRatio.getReadingFraction.
    val savedReadingFraction: StateFlow<Float?> = observeReadingFraction().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    // Why: null until the remembered choice is read, so a restored window doesn't close an open pane meanwhile.
    val isStudyPaneOpen: StateFlow<Boolean?> = observeStudyPaneOpen().stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null,
    )

    fun onReadingFractionChanged(fraction: Float) {
        viewModelScope.launch { setReadingFraction(fraction) }
    }
}
