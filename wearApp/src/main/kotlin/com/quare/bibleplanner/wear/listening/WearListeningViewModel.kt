package com.quare.bibleplanner.wear.listening

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.listening.WatchListeningPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearListeningViewModel(
    createPresenter: (CoroutineScope) -> WatchListeningPresenter,
) : ViewModel() {
    val presenter: WatchListeningPresenter = createPresenter(viewModelScope)
}
