package com.quare.bibleplanner.wear

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.ui.tooling.preview.WearPreviewDevices
import com.quare.bibleplanner.wear.theme.WearTheme

// Why: one AppScaffold for the whole app, which keeps the time in place while the screens inside it change.
@Composable
internal fun WearAppRoot() {
    WearTheme {
        AppScaffold {
            ScreenScaffold {
                Box(modifier = Modifier.fillMaxSize())
            }
        }
    }
}

@WearPreviewDevices
@Composable
private fun WearAppRootPreview() {
    WearAppRoot()
}
