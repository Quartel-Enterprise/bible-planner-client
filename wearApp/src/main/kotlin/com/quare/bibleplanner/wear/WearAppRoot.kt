package com.quare.bibleplanner.wear

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.AppScaffold
import com.quare.bibleplanner.wear.component.AmbientModeRoot
import com.quare.bibleplanner.wear.connect.WearAccountRoot
import com.quare.bibleplanner.wear.navigation.WearNavigationRoot
import com.quare.bibleplanner.wear.theme.WearTheme

// Why: one AppScaffold for the whole app, which keeps the time in place while the screens inside it change.
@Composable
internal fun WearAppRoot(
    isPlayerRequested: Boolean,
    onPlayerRequestHandled: () -> Unit,
) {
    WearTheme {
        AmbientModeRoot {
            AppScaffold {
                WearAccountRoot {
                    WearNavigationRoot(
                        isPlayerRequested = isPlayerRequested,
                        onPlayerRequestHandled = onPlayerRequestHandled,
                    )
                }
            }
        }
    }
}
