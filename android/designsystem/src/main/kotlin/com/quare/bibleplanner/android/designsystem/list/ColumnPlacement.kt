package com.quare.bibleplanner.android.designsystem.list

data class ColumnPlacement<T>(
    val item: T,
    val readingIndex: Int,
    val indexInColumn: Int,
    val columnSize: Int,
)
