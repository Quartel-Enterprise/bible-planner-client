package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.root.scene.WideDialogScene
import com.quare.bibleplanner.core.model.route.WideDialogPaneKey

// Why: on large windows the day or the Bible versions are a dialog over the screen it was opened from; the others give it the window.
internal class WideDialogSceneStrategy(
    private val isEnabled: Boolean,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!isEnabled || entries.size < 2) return null
        val topEntry = entries.last()
        if (WideDialogPaneKey !in topEntry.metadata) return null
        return WideDialogScene(
            key = topEntry.contentKey,
            entry = topEntry,
            previousEntries = entries.dropLast(1),
            onDismiss = onBack,
        )
    }
}
