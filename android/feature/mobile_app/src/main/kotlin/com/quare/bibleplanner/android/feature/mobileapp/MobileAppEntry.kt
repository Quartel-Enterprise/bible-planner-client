package com.quare.bibleplanner.android.feature.mobileapp

import androidx.compose.runtime.LaunchedEffect
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.DialogSceneStrategy
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.MobileAppNavRoute
import org.koin.compose.koinInject

/*
 * Why: the dialog invites a computer's user to get the phone app, so nothing opens it on Android. Android has no
 * shared fallback for a route without an entry, so one that reached it anyway (a restored back stack, a future
 * caller) leaves at once instead of failing.
 */
internal fun MobileAppNavRoute.toNavEntry(): NavEntry<NavKey> = NavEntry(
    key = this,
    metadata = DialogSceneStrategy.dialog(),
) {
    val navigator = koinInject<Navigator>()
    LaunchedEffect(Unit) {
        navigator.navigateBackFrom(MobileAppNavRoute)
    }
}
