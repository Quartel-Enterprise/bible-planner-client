package com.quare.bibleplanner.wear.daycomplete

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.daycomplete.WatchDayCompletePresenter
import kotlinx.coroutines.CoroutineScope

internal class WearDayCompleteViewModel(
    createPresenter: (CoroutineScope) -> WatchDayCompletePresenter,
) : ViewModel() {
    val presenter: WatchDayCompletePresenter = createPresenter(viewModelScope)
}
