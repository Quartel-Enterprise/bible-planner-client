package com.quare.bibleplanner.android.navigation.root.scene

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.OverlayScene
import com.quare.bibleplanner.android.designsystem.fold.foldHalfDialog
import com.quare.bibleplanner.android.designsystem.layout.LocalWideDialog
import com.quare.bibleplanner.android.designsystem.layout.WideDialogHandle

internal class WideDialogScene(
    override val key: Any,
    private val entry: NavEntry<NavKey>,
    override val previousEntries: List<NavEntry<NavKey>>,
    onDismiss: () -> Unit,
) : OverlayScene<NavKey> {
    private val dialogMaxWidth = 600.dp

    override val entries: List<NavEntry<NavKey>> = listOf(entry)
    override val overlaidEntries: List<NavEntry<NavKey>> = previousEntries

    override val content: @Composable () -> Unit = {
        // Why: read outside the dialog, whose own window only wraps what it holds.
        val windowHeight = with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }
        val handle = remember { WideDialogHandle() }
        Dialog(
            // Why: the screen's own close once it set one; popping the stack covers the frame before that.
            onDismissRequest = { handle.onDismissRequest?.invoke() ?: onDismiss() },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    // Why: on a half opened foldable the dialog takes one half instead of lying across the hinge.
                    .foldHalfDialog()
                    .widthIn(max = dialogMaxWidth)
                    .fillMaxWidth()
                    .heightIn(max = windowHeight * DIALOG_MAX_HEIGHT_FRACTION),
            ) {
                CompositionLocalProvider(LocalWideDialog provides handle) {
                    entry.Content()
                }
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

    private companion object {
        const val DIALOG_MAX_HEIGHT_FRACTION = 0.9f
    }
}
