package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.BookListPaneKey
import com.quare.bibleplanner.android.navigation.LocalProfilePanelRoute
import com.quare.bibleplanner.android.navigation.ProfileDetailPaneKey
import com.quare.bibleplanner.android.navigation.root.scene.SidePanelScene

/*
 * Why: on a wide and tall window a preference or the account opens beside the Profile tab instead of as a sheet
 * over it. It comes before the sheet strategy, which takes the same entries on every other window, and only
 * applies right over the main screen, so the same route opened from anywhere else stays a sheet.
 */
internal class ProfilePanelSceneStrategy(
    private val isEnabled: Boolean,
    private val listPaneWidth: Dp,
    private val paneGap: Dp,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!isEnabled) return null
        val detailEntry = entries.lastOrNull() ?: return null
        val listEntry = entries.getOrNull(entries.lastIndex - 1) ?: return null
        if (BookListPaneKey !in listEntry.metadata) return null
        val route = detailEntry.metadata[ProfileDetailPaneKey] ?: return null
        return SidePanelScene(
            key = listEntry.contentKey,
            listEntry = listEntry,
            detailEntry = detailEntry,
            previousEntries = entries.dropLast(1),
            openItem = LocalProfilePanelRoute provides route,
            listPaneWidth = listPaneWidth,
            paneGap = paneGap,
        )
    }
}
