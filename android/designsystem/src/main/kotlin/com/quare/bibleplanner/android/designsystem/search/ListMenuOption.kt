package com.quare.bibleplanner.android.designsystem.search

import androidx.compose.ui.graphics.vector.ImageVector

// Why: one item of a list's sort, filter or testament menu, which keeps a check while it is on.
data class ListMenuOption(
    val title: String,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit,
)
