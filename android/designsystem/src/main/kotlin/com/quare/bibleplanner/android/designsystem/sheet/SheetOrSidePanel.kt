package com.quare.bibleplanner.android.designsystem.sheet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.fold.foldHalfSheet
import com.quare.bibleplanner.android.designsystem.fold.getFoldHalfSheetInsets
import com.quare.bibleplanner.android.designsystem.key.WindowEscapeKeyEffect
import com.quare.bibleplanner.android.designsystem.layout.LocalIsInSidePanel

private val sidePanelTopPadding = 16.dp

/*
 * Why: a screen that is a bottom sheet over the app is the page of a side panel when the root navigation opens it
 * beside the screen it came from. One place decides which, so both forms close through the same guard: a swipe or
 * a tap outside for the sheet, the system back for the panel, which the screen then tracks as its own dismissal.
 * A route that asks for it ([LocalSheetForm]) is a dialog or a card at the side instead of a sheet. The content is told
 * when there is no sheet to swipe away, where it needs a close button of its own. One without the handle has a picture
 * up to its top edge, and its own close button over it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SheetOrSidePanel(
    sheetCloseGuard: SheetCloseGuard,
    onDismiss: () -> Unit,
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    isTapOutsideIgnored: Boolean = false,
    hasDragHandle: Boolean = true,
    content: @Composable (hasCloseButton: Boolean) -> Unit,
) {
    val onClose = { sheetCloseGuard.close(onDismiss) }
    if (LocalIsInSidePanel.current) {
        BackHandler(onBack = onClose)
        Box(modifier = Modifier.padding(top = sidePanelTopPadding)) { content(true) }
        return
    }
    when (LocalSheetForm.current) {
        SheetForm.DIALOG -> SheetDialog(
            onDismissRequest = onClose,
            maxWidth = sheetMaxWidth,
            isTapOutsideIgnored = isTapOutsideIgnored,
        ) {
            content(true)
        }

        SheetForm.SIDE_CARD -> SheetSideCard(onDismissRequest = onClose) {
            content(true)
        }

        SheetForm.BOTTOM_SHEET, SheetForm.TABLETOP_SHEET -> BottomSheet(
            sheetCloseGuard = sheetCloseGuard,
            onDismissRequest = onClose,
            sheetMaxWidth = sheetMaxWidth,
            isTapOutsideIgnored = isTapOutsideIgnored,
            hasDragHandle = hasDragHandle,
        ) {
            content(false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BottomSheet(
    sheetCloseGuard: SheetCloseGuard,
    onDismissRequest: () -> Unit,
    sheetMaxWidth: Dp,
    isTapOutsideIgnored: Boolean,
    hasDragHandle: Boolean,
    content: @Composable () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    SheetExitAnimationEffect(
        animateOut = sheetState::hide,
        animateBackIn = sheetState::show,
    )
    ModalBottomSheet(
        modifier = Modifier.foldHalfSheet(),
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        sheetMaxWidth = sheetMaxWidth,
        sheetGesturesEnabled = !sheetCloseGuard.isClosing,
        dragHandle = if (hasDragHandle) {
            { BottomSheetDefaults.DragHandle() }
        } else {
            null
        },
        contentWindowInsets = { getFoldHalfSheetInsets() },
        properties = ModalBottomSheetProperties(shouldDismissOnClickOutside = !isTapOutsideIgnored),
        content = {
            WindowEscapeKeyEffect(onDismissRequest)
            content()
        },
    )
}
