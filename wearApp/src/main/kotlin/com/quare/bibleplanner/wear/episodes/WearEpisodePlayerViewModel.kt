package com.quare.bibleplanner.wear.episodes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.episodeplayer.WatchEpisodePlayerPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearEpisodePlayerViewModel(
    createPresenter: (CoroutineScope) -> WatchEpisodePlayerPresenter,
) : ViewModel() {
    val presenter: WatchEpisodePlayerPresenter = createPresenter(viewModelScope)
}
