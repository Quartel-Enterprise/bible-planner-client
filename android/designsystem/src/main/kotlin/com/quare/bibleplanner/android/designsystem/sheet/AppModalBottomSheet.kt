package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.designsystem.sheet.SheetCloseGuard
import com.quare.bibleplanner.android.designsystem.sheet.SheetExitAnimationEffect
import com.quare.bibleplanner.android.designsystem.sheet.blockPointerInput
import com.quare.bibleplanner.android.designsystem.sheet.rememberSheetCloseGuard

private val horizontalPadding = 16.dp
private val bottomPadding = 16.dp

/*
 * Why: the content gets the close guard so an action that makes the ViewModel pop the sheet can go
 * through it too, and a second tap while the sheet leaves does not pop the screen below. A header action takes the place
 * of the close button, except where a tap outside doesn't close it either: the card at the side, and a dialog that
 * ignores that tap, which a sheet always has its handle for. The footer stays in
 * reach while the content scrolls, and the header with it: such content may take the drags that would scroll back to it.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppModalBottomSheet(
    title: String,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    sheetMaxWidth: Dp = BottomSheetDefaults.SheetMaxWidth,
    isTapOutsideIgnored: Boolean = false,
    snackbarHostState: SnackbarHostState? = null,
    headerAction: (@Composable (sheetCloseGuard: SheetCloseGuard) -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.(sheetCloseGuard: SheetCloseGuard) -> Unit,
) {
    val sheetCloseGuard = rememberSheetCloseGuard()
    val onClose = { sheetCloseGuard.close(onDismiss) }
    val hasCloseButton = when (LocalSheetForm.current) {
        SheetForm.BOTTOM_SHEET -> headerAction == null
        SheetForm.DIALOG -> headerAction == null || isTapOutsideIgnored
        SheetForm.SIDE_CARD -> true
    }
    // Why: held outside the sheet's two forms, so a rotation between them keeps the position.
    val scrollState = rememberScrollState()
    SheetOrSidePanel(
        sheetCloseGuard = sheetCloseGuard,
        onDismiss = onDismiss,
        sheetMaxWidth = sheetMaxWidth,
        isTapOutsideIgnored = isTapOutsideIgnored,
    ) {
        // Why: the sheet is a window over the app, so a message shown while it is open needs a host inside it.
        Box {
            val header: @Composable () -> Unit = {
                SheetHeader(
                    title = title,
                    subtitle = subtitle,
                    onClose = onClose.takeIf { hasCloseButton },
                    action = headerAction?.let { safeHeaderAction -> { safeHeaderAction(sheetCloseGuard) } },
                )
            }
            Column(modifier = Modifier.blockPointerInput(isBlocked = sheetCloseGuard.isClosing)) {
                if (footer != null) {
                    Box(modifier = Modifier.padding(horizontal = horizontalPadding)) { header() }
                }
                Column(
                    modifier = Modifier
                        .weight(
                            weight = 1f,
                            fill = false,
                        ).fillMaxWidth()
                        .verticalScroll(scrollState)
                        .padding(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            bottom = if (footer == null) bottomPadding else 0.dp,
                        ),
                ) {
                    if (footer == null) header()
                    content(sheetCloseGuard)
                }
                footer?.let { safeFooter ->
                    Box(
                        modifier = Modifier.padding(
                            start = horizontalPadding,
                            top = 12.dp,
                            end = horizontalPadding,
                            bottom = bottomPadding,
                        ),
                    ) {
                        safeFooter()
                    }
                }
            }
            snackbarHostState?.let { safeSnackbarHostState ->
                SnackbarHost(
                    modifier = Modifier.align(Alignment.BottomCenter),
                    hostState = safeSnackbarHostState,
                )
            }
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    subtitle: String?,
    onClose: (() -> Unit)?,
    action: (@Composable () -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    top = 8.dp,
                    end = if (action == null) 0.dp else 12.dp,
                ),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle != null) {
                Text(
                    modifier = Modifier.padding(top = 4.dp),
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        action?.invoke()
        onClose?.let { safeOnClose -> SheetCloseButton(onClick = safeOnClose) }
    }
}
