package com.quare.bibleplanner.wear.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

private const val LARGE_SCREEN_WIDTH_DP = 225

// Why: Google's limit for a third button under the controls of a player, and for a bigger play button.
@Composable
internal fun isLargeScreen(): Boolean = LocalConfiguration.current.screenWidthDp >= LARGE_SCREEN_WIDTH_DP
