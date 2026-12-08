package com.quare.bibleplanner.android.navigation

import androidx.compose.runtime.compositionLocalOf
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.NavMetadataKey
import androidx.navigation3.runtime.metadata
import com.quare.bibleplanner.core.model.route.MainNavRouteDestination

object MainListPaneKey : NavMetadataKey<Boolean>

object ListDetailPaneKey : NavMetadataKey<ListDetailPaneModel>

fun getMainListPane(): Map<String, Any> = metadata { put(MainListPaneKey, true) }

// Why: a book beside the Books tab and a series beside the Episodes tab open the same way, each from its own tab.
fun getListDetailPane(
    itemId: String,
    route: NavKey,
    ownerTab: MainNavRouteDestination,
): Map<String, Any> = metadata {
    put(
        ListDetailPaneKey,
        ListDetailPaneModel(
            itemId = itemId,
            route = route,
            ownerTab = ownerTab,
        ),
    )
}

// Why: the item open in the panel beside a tab's list, null when none is.
val LocalListDetailPane = compositionLocalOf<ListDetailPaneModel?> { null }
