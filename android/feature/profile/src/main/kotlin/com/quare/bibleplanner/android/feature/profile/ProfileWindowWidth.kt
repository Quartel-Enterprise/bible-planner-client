package com.quare.bibleplanner.android.feature.profile

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp

// Why: the same window breakpoint as the shared screen, where the card's actions change shape.
private val expandedBreakpoint = 600.dp

@Composable
internal fun isWindowExpanded(): Boolean {
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { windowWidthPx.toDp() } >= expandedBreakpoint
}
