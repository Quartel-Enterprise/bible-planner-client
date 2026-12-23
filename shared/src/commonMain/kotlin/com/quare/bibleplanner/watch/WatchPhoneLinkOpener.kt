package com.quare.bibleplanner.watch

import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.navigation.MainTabRequests
import com.quare.bibleplanner.core.model.route.LoginNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRoute
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.model.route.PaywallEntrySource
import com.quare.bibleplanner.core.model.route.PaywallNavRoute
import com.quare.bibleplanner.core.prostatus.domain.usecase.IsProUserUseCase
import com.quare.bibleplanner.core.user.domain.usecase.IsSignedOut
import com.quare.bibleplanner.core.utils.coroutines.ApplicationScope
import com.quare.bibleplanner.core.watchlink.domain.model.WatchPhoneChannel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/*
 * Why: "Open on phone" on the watch arrives as a link, the only thing Wear OS lets a watch open on its phone. The Apple
 * Watch sends the same link, so both phones read it here.
 */
internal class WatchPhoneLinkOpener(
    private val applicationScope: ApplicationScope,
    private val isSignedOut: IsSignedOut,
    private val isProUser: IsProUserUseCase,
    private val navigator: Navigator,
    private val mainTabRequests: MainTabRequests,
) {
    fun open(url: String) {
        when (url) {
            WatchPhoneChannel.LOGIN_URL -> applicationScope.launch(Dispatchers.Main) { openLogin() }
            WatchPhoneChannel.PLANS_URL -> applicationScope.launch(Dispatchers.Main) { openPlans() }
            WatchPhoneChannel.PRO_URL -> applicationScope.launch(Dispatchers.Main) { openPro() }
        }
    }

    // Why: the person may have signed in since the watch asked.
    private suspend fun openLogin() {
        if (isSignedOut()) navigator.navigate(LoginNavRoute(notifyResultViaSnackbar = true))
    }

    // Why: the watch trusts its last answer for a while, so the person may have subscribed since it asked.
    private suspend fun openPro() {
        if (!isProUser()) navigator.navigate(PaywallNavRoute(PaywallEntrySource.WATCH))
    }

    private fun openPlans() {
        navigator.navigateOrPopTo(MainNavRoute)
        mainTabRequests.request(MainNavRouteDestination.Plans)
    }
}
