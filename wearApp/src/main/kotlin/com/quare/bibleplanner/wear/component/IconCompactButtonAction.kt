package com.quare.bibleplanner.wear.component

import androidx.compose.ui.graphics.vector.ImageVector

internal data class IconCompactButtonAction(
    val icon: ImageVector,
    val text: String,
    val onClick: () -> Unit,
)
