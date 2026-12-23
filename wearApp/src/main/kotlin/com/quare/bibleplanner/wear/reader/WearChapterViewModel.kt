package com.quare.bibleplanner.wear.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.quare.bibleplanner.core.watch.presentation.chapter.WatchChapterPresenter
import kotlinx.coroutines.CoroutineScope

internal class WearChapterViewModel(
    createPresenter: (CoroutineScope) -> WatchChapterPresenter,
) : ViewModel() {
    val presenter: WatchChapterPresenter = createPresenter(viewModelScope)
}
