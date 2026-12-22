@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.provider.platform.domain.model.RatingStore
import com.quare.bibleplanner.feature.mobileapp.presentation.MobileAppQrCode
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiAction
import com.quare.bibleplanner.feature.mobileapp.presentation.model.MobileAppUiEvent
import com.quare.bibleplanner.feature.mobileapp.presentation.viewmodel.MobileAppViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: the dialog to get the phone app, a route the sidebar's callout and the Profile tab open. React reaches its
 * ViewModel through this presenter, which clears its ViewModelHolder on dispose(). The code is the same image the Mac
 * draws, from the module's bundled files.
 */
class MobileAppPresenter {
    private val holder = ViewModelHolder(MobileAppViewModel::class) { KoinPlatform.getKoin().get() }

    // Why: the PNG's bytes, or null when the read failed, so the dialog stops waiting for it.
    fun loadImage(onLoaded: (ByteArray?) -> Unit): JsWatch = loadOnce(
        what = "mobile app QR code",
        read = { MobileAppQrCode.loadImageBytes() },
        fallback = { null },
        onLoaded = onLoaded,
    )

    fun observeOpenLink(onOpenLink: (String) -> Unit): JsWatch {
        val watch = holder.viewModel.actionWatcher.observe { action ->
            when (action) {
                is MobileAppUiAction.OpenLink -> onOpenLink(action.url)
            }
        }
        return JsWatch(watch::cancel)
    }

    // Why: store is a RatingStore name ("PLAY_STORE", "APP_STORE"); one the app doesn't have is ignored.
    fun handleStoreClick(store: String) {
        val ratingStore = RatingStore.entries.find { it.name == store } ?: return
        holder.viewModel.onEvent(MobileAppUiEvent.StoreClick(ratingStore))
    }

    fun handleDismiss() {
        holder.viewModel.onEvent(MobileAppUiEvent.Dismiss)
    }

    fun dispose() {
        holder.clear()
    }
}
