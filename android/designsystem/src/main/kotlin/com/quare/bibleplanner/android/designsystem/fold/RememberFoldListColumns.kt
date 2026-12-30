package com.quare.bibleplanner.android.designsystem.fold

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo

@Composable
fun rememberFoldListColumns(screenWidthPx: Int): FoldListColumns? {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val fold = LocalWindowFold.current
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    return remember(
        fold,
        screenWidthPx,
        windowWidthPx,
        density,
        layoutDirection,
    ) {
        createFoldListColumns(
            fold = fold,
            screenWidthPx = screenWidthPx,
            windowWidthPx = windowWidthPx,
            density = density,
            layoutDirection = layoutDirection,
        )
    }
}
