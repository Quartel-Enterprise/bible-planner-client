package com.quare.bibleplanner.wear.nowplaying

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.nowplaying.WatchNowPlayingPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearNowPlayingViewModel(
    createPresenter: (CoroutineScope) -> WatchNowPlayingPresenter,
) : ViewModel() {
    val presenter: WatchNowPlayingPresenter = createPresenter(viewModelScope)
}
