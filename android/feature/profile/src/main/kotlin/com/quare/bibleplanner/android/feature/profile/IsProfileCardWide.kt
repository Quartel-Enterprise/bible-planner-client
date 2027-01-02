package com.quare.bibleplanner.android.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.android.navigation.LocalProfilePanelRoute

// Why: the same window breakpoint as the shared screen, where the card's actions change shape.
private val wideCardMinWindowWidth = 600.dp

@Composable
internal fun isProfileCardWide(): Boolean {
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val windowWidth = with(LocalDensity.current) { windowWidthPx.toDp() }
    // Why: beside the panel of an open preference the tab is one narrow pane, whatever the window's width.
    return windowWidth >= wideCardMinWindowWidth && LocalProfilePanelRoute.current == null
}
