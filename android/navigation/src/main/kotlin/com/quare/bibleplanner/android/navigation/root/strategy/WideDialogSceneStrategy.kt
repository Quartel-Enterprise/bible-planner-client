package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.runtime.get
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.WideDialogMaxWidthKey
import com.quare.bibleplanner.android.navigation.root.scene.WideDialogScene
import com.quare.bibleplanner.core.model.route.WideDialogPaneKey

/*
 * Why: on large windows the day, the Bible versions or the share image composer is a dialog over the screen below;
 * others give it the window.
 */
internal class WideDialogSceneStrategy(
    private val isEnabled: Boolean,
) : SceneStrategy<NavKey> {
    private val defaultMaxWidth = 600.dp

    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!isEnabled || entries.size < 2) return null
        val topEntry = entries.last()
        if (WideDialogPaneKey !in topEntry.metadata) return null
        return WideDialogScene(
            key = topEntry.contentKey,
            entry = topEntry,
            previousEntries = entries.dropLast(1),
            maxWidth = topEntry.metadata[WideDialogMaxWidthKey] ?: defaultMaxWidth,
            onDismiss = onBack,
        )
    }
}
