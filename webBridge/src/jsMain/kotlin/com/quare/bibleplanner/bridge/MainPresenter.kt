@file:JsExport

package com.quare.bibleplanner.bridge

import com.quare.bibleplanner.core.model.route.MainNavRouteDestination
import com.quare.bibleplanner.core.presentation.bridge.ViewModelHolder
import com.quare.bibleplanner.core.profile.domain.model.photoUrl
import com.quare.bibleplanner.core.provider.analytics.domain.usecase.TrackDestination
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationIcon
import com.quare.bibleplanner.feature.main.presentation.model.MainNavigationItemModel
import com.quare.bibleplanner.feature.main.presentation.model.MainScreenUiEvent
import com.quare.bibleplanner.feature.main.presentation.viewmodel.MainScreenViewModel
import org.koin.mp.KoinPlatform

/*
 * Why: TypeScript can't use a sealed type, a generic NavKey or a Kotlin List, so the tab crosses as plain values:
 * key is "plans", "books", "episodes" or "profile", and profileName and profilePhotoUrl are the signed in user's
 * display name and remote photo on the profile tab. The web hides any tab it can't draw.
 */
class JsMainTab internal constructor(
    val key: String,
    val profileName: String?,
    val profilePhotoUrl: String?,
)

/*
 * Why: the JS analogue of NativeViewModels.createMain(). Members of a Kotlin class that isn't exported get mangled
 * names in JS, so React reaches the ViewModel through this presenter, which maps its state to exported types and
 * clears its ViewModelHolder on dispose().
 */
class MainPresenter {
    private val holder = ViewModelHolder(MainScreenViewModel::class) { KoinPlatform.getKoin().get() }
    private val trackDestination by lazy { KoinPlatform.getKoin().get<TrackDestination>() }

    fun observeTabs(onChange: (Array<JsMainTab>) -> Unit): JsWatch {
        val watch = holder.viewModel.stateWatcher.observe { items ->
            onChange(items.map(::toJsMainTab).toTypedArray())
        }
        return JsWatch(watch::cancel)
    }

    fun observeMobileAppCalloutVisible(onChange: (Boolean) -> Unit): JsWatch {
        val watch = holder.viewModel.mobileAppCalloutWatcher.observe(onChange)
        return JsWatch(watch::cancel)
    }

    // Why: React keeps the picked tab itself, so the ViewModel only hears the pick to track it, by the tab's key.
    fun handleTabClick(key: String) {
        val route = toTabRoute(key) ?: return
        holder.viewModel.onEvent(MainScreenUiEvent.BottomNavItemClicked(route))
    }

    // Why: the tabs are no entries of the back stack here, so its host never tracks their screen_view.
    fun handleTabShown(key: String) {
        toTabRoute(key)?.let(trackDestination::invoke)
    }

    fun handleMobileAppCalloutClick() {
        holder.viewModel.onEvent(MainScreenUiEvent.MobileAppCalloutClicked)
    }

    fun handleMobileAppCalloutDismiss() {
        holder.viewModel.onEvent(MainScreenUiEvent.MobileAppCalloutDismissed)
    }

    // Why: React calls these from a click and an effect, so a key the platform doesn't list goes untracked, not thrown.
    private fun toTabRoute(key: String): MainNavRouteDestination? =
        holder.viewModel.tabRoutes.firstOrNull { toTabKey(it) == key }

    fun dispose() {
        holder.clear()
    }
}

private fun toJsMainTab(item: MainNavigationItemModel<MainNavRouteDestination>): JsMainTab {
    val profileIcon = item.presentationModel.icon as? MainNavigationIcon.Profile
    return JsMainTab(
        key = toTabKey(item.route),
        profileName = profileIcon?.displayName,
        profilePhotoUrl = profileIcon?.avatar?.photoUrl,
    )
}

private fun toTabKey(route: MainNavRouteDestination): String = when (route) {
    MainNavRouteDestination.Plans -> "plans"
    MainNavRouteDestination.Books -> "books"
    MainNavRouteDestination.Episodes -> "episodes"
    MainNavRouteDestination.Profile -> "profile"
}
