package com.quare.bibleplanner.android.navigation.root.strategy

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import com.quare.bibleplanner.android.navigation.root.scene.StudyPanelFoldSplit
import com.quare.bibleplanner.android.navigation.root.scene.StudyPanelScene
import com.quare.bibleplanner.core.model.route.ChapterStudyPaneKey
import com.quare.bibleplanner.core.model.route.ReaderPaneKey

/*
 * Why: while its pane shows, the chapter study sits beside its reader instead of covering it; the study only
 * came along with its pane, so going back leaves both.
 */
internal class StudyPanelSceneStrategy(
    private val isStudyPaneShown: Boolean,
    private val getReadingFraction: (windowWidth: Float) -> Float,
    private val getReadingFractionRange: (windowWidth: Float) -> ClosedFloatingPointRange<Float>,
    private val foldSplit: StudyPanelFoldSplit?,
    private val onReadingFractionCommit: (Float) -> Unit,
) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        if (!isStudyPaneShown) return null
        val detailEntry = entries.lastOrNull() ?: return null
        val mainEntry = entries.getOrNull(entries.lastIndex - 1) ?: return null
        if (ChapterStudyPaneKey !in detailEntry.metadata || ReaderPaneKey !in mainEntry.metadata) return null
        return StudyPanelScene(
            key = mainEntry.contentKey,
            mainEntry = mainEntry,
            detailEntry = detailEntry,
            previousEntries = entries.dropLast(2),
            getReadingFraction = getReadingFraction,
            getReadingFractionRange = getReadingFractionRange,
            foldSplit = foldSplit,
            onReadingFractionCommit = onReadingFractionCommit,
        )
    }
}
