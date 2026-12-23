package com.quare.bibleplanner.wear.day

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.day.WatchDayPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearDayViewModel(
    createPresenter: (CoroutineScope) -> WatchDayPresenter,
) : ViewModel() {
    val presenter: WatchDayPresenter = createPresenter(viewModelScope)
}
