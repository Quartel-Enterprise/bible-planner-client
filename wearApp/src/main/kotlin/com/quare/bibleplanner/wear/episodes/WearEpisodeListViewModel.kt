package com.quare.bibleplanner.wear.episodes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.episodelist.WatchEpisodeListPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearEpisodeListViewModel(
    createPresenter: (CoroutineScope) -> WatchEpisodeListPresenter,
) : ViewModel() {
    val presenter: WatchEpisodeListPresenter = createPresenter(viewModelScope)
}
