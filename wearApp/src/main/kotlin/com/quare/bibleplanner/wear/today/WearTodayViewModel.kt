package com.quare.bibleplanner.wear.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.today.WatchTodayPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearTodayViewModel(
    createPresenter: (CoroutineScope) -> WatchTodayPresenter,
) : ViewModel() {
    val presenter: WatchTodayPresenter = createPresenter(viewModelScope)
}
