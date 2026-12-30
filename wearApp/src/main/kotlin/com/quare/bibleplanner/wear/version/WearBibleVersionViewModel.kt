package com.quare.bibleplanner.wear.version

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.version.WatchBibleVersionPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearBibleVersionViewModel(
    createPresenter: (CoroutineScope) -> WatchBibleVersionPresenter,
) : ViewModel() {
    val presenter: WatchBibleVersionPresenter = createPresenter(viewModelScope)
}
