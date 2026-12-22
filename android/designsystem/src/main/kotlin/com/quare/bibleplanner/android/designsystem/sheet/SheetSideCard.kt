package com.quare.bibleplanner.android.designsystem.sheet

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.quare.bibleplanner.android.designsystem.dialog.HideSceneDialogScrimEffect
import com.quare.bibleplanner.android.designsystem.theme.isDark

private val cardWidth = 360.dp
private val cardMargin = 8.dp
private val cardShape = RoundedCornerShape(28.dp)
private val cardElevation = 6.dp
private val contentTopPadding = 16.dp

/*
 * Why: a phone on its side has no height for a sheet over the page, so the sheet stands beside it, with no scrim over
 * what is being read. A touch outside does nothing: with a card this small a palm lands there often, and closing would
 * lose what is being written. Its own close button and the system back close it.
 */
@Composable
internal fun SheetSideCard(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        HideSceneDialogScrimEffect()
        val view = LocalView.current
        val isThemeLight = !MaterialTheme.colorScheme.isDark()
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.let { window ->
                // Why: the dialog's window owns the system bars while it is open, and they stand over the page's own color.
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = isThemeLight
                    isAppearanceLightNavigationBars = isThemeLight
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(cardMargin),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Surface(
                modifier = Modifier.width(cardWidth),
                shape = cardShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shadowElevation = cardElevation,
            ) {
                Box(modifier = Modifier.padding(top = contentTopPadding)) {
                    // Why: only the sheet the scene marked is a card, never one opened from inside it.
                    CompositionLocalProvider(LocalSheetForm provides SheetForm.BOTTOM_SHEET, content = content)
                }
            }
        }
    }
}
