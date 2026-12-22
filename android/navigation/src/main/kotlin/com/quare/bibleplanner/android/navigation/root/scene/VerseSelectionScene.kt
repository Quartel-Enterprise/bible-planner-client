package com.quare.bibleplanner.android.navigation.root.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import com.quare.bibleplanner.android.designsystem.layout.LocalIsWideLayout

/*
 * Why: the reader stays visible under the selection panel because the selection is built by
 * tapping verses; a modal sheet covering them would end that interaction.
 */
internal class VerseSelectionScene(
    override val key: Any,
    private val readerEntry: NavEntry<NavKey>,
    private val selectionEntry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    private val isBeside: Boolean,
    // Why: half opened like a book the panel takes the half after the hinge, as the study does, so neither crosses it.
    private val foldSplit: StudyPanelFoldSplit?,
) : Scene<NavKey> {
    private val panelWidth = 392.dp
    override val entries: List<NavEntry<NavKey>> = listOf(readerEntry, selectionEntry)

    override val content: @Composable () -> Unit = {
        if (isBeside) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = (
                        foldSplit?.let {
                            Modifier.width(
                                it.mainPaneWidth,
                            )
                        } ?: Modifier.weight(1f)
                    ).fillMaxHeight(),
                ) {
                    readerEntry.Content()
                }
                PaneGapSpacer(foldSplit)
                Box(
                    modifier = (
                        if (foldSplit ==
                            null
                        ) {
                            Modifier.width(panelWidth)
                        } else {
                            Modifier.weight(1f)
                        }
                    ).fillMaxHeight(),
                ) {
                    SelectionContent()
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                readerEntry.Content()
                Box(modifier = Modifier.align(Alignment.BottomCenter)) {
                    SelectionContent()
                }
            }
        }
    }

    // Why: a wide window may still have the panel over the reader's bottom, where it draws itself as a sheet.
    @Composable
    private fun SelectionContent() {
        CompositionLocalProvider(LocalIsWideLayout provides isBeside) {
            selectionEntry.Content()
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as VerseSelectionScene

        return key == other.key &&
            readerEntry == other.readerEntry &&
            selectionEntry == other.selectionEntry &&
            isBeside == other.isBeside &&
            foldSplit == other.foldSplit &&
            previousEntries == other.previousEntries
    }

    override fun hashCode(): Int = key.hashCode() * 31 +
        readerEntry.hashCode() * 31 +
        selectionEntry.hashCode() * 31 +
        isBeside.hashCode() * 31 +
        foldSplit.hashCode() * 31 +
        previousEntries.hashCode() * 31

    override fun toString(): String = "VerseSelectionScene(key=$key, readerEntry=$readerEntry, " +
        "selectionEntry=$selectionEntry, isBeside=$isBeside, foldSplit=$foldSplit, " +
        "previousEntries=$previousEntries)"
}
