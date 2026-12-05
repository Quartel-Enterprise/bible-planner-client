package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.designsystem.layout.LocalSidePanelItemId
import com.quare.bibleplanner.android.navigation.BookDetailPaneKey
import com.quare.bibleplanner.android.navigation.root.scene.sidePanelSceneOrNull

/*
 * Why: on a wide and tall window a book opens beside the list it was picked from instead of covering it. Going back
 * closes the book and leaves the list, so the list is also what the scene goes back to.
 */
internal class BookPanelSceneStrategy(
    private val isEnabled: Boolean,
    private val listPaneWidth: Dp,
    private val paneGap: Dp,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!isEnabled) return null
        return sidePanelSceneOrNull(
            entries = entries,
            listPaneWidth = listPaneWidth,
            paneGap = paneGap,
        ) { detailEntry ->
            detailEntry.metadata[BookDetailPaneKey]?.let { bookId -> LocalSidePanelItemId provides bookId }
        }
    }
}
