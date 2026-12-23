package com.quare.bibleplanner.wear.episodes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearEpisodesViewModel(
    createPresenter: (CoroutineScope) -> WatchEpisodesPresenter,
) : ViewModel() {
    val presenter: WatchEpisodesPresenter = createPresenter(viewModelScope)
}
