package com.quare.bibleplanner.android.navigation.root.scene

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.Dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.contains
import androidx.navigation3.scene.OverlayScene
import com.quare.bibleplanner.android.designsystem.layout.BoundedDialog
import com.quare.bibleplanner.android.designsystem.layout.LocalWideDialog
import com.quare.bibleplanner.android.designsystem.layout.WideDialogHandle
import com.quare.bibleplanner.core.model.route.SheetPaneKey

internal class WideDialogScene(
    override val key: Any,
    private val entry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    maxWidth: Dp,
    onDismiss: () -> Unit,
) : OverlayScene<NavKey> {
    override val entries: List<NavEntry<NavKey>> = listOf(entry)

    /*
     * Why: the sheet a dialog was opened from leaves while the dialog is open and comes back after it, as it does under a
     * page. A window that gets wide under an open page would otherwise open both at once, the sheet over the dialog.
     */
    override val overlaidEntries: List<NavEntry<NavKey>> =
        previousEntries.dropLastWhile { previousEntry -> SheetPaneKey in previousEntry.metadata }

    override val content: @Composable () -> Unit = {
        val handle = remember { WideDialogHandle() }
        BoundedDialog(
            // Why: the screen's own close once it set one; popping the stack covers the frame before that.
            onDismissRequest = { handle.onDismissRequest?.invoke() ?: onDismiss() },
            maxWidth = maxWidth,
        ) {
            CompositionLocalProvider(LocalWideDialog provides handle) {
                entry.Content()
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as WideDialogScene

        return key == other.key &&
            entry == other.entry &&
            previousEntries == other.previousEntries
    }

    override fun hashCode(): Int = key.hashCode() * 31 +
        entry.hashCode() * 31 +
        previousEntries.hashCode() * 31

    override fun toString(): String = "WideDialogScene(key=$key, entry=$entry, previousEntries=$previousEntries)"
}
