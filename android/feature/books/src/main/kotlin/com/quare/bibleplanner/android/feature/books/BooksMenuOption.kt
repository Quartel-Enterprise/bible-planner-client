package com.quare.bibleplanner.android.feature.books

import androidx.compose.ui.graphics.vector.ImageVector

internal data class BooksMenuOption(
    val title: String,
    val icon: ImageVector,
    val isSelected: Boolean,
    val onClick: () -> Unit,
)
