package com.quare.bibleplanner.windows.bridge.screen.paywall

import com.quare.bibleplanner.core.provider.billing.domain.usecase.OpenUrl
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

// Why: this process is headless, where Java can't open a browser, so the app opens the checkout of the paywall on screen.
internal class CheckoutPages : OpenUrl {
    val pages: SharedFlow<PaywallAction.OpenLink>
        field = MutableSharedFlow<PaywallAction.OpenLink>(extraBufferCapacity = 1)

    override fun invoke(url: String) {
        // Why: a flow nobody watches takes the address and loses it, and the purchase would wait for a page never opened.
        check(pages.subscriptionCount.value > 0 && pages.tryEmit(PaywallAction.OpenLink(url))) {
            "No paywall is there to open the checkout"
        }
    }
}
