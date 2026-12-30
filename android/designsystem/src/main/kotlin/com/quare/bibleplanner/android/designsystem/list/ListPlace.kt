package com.quare.bibleplanner.android.designsystem.list

// Why: what the reader has at the top of a list, whatever layout shows it. Null is the top of the list itself.
internal data class ListPlace(
    val itemKey: Any?,
    val offset: Int,
)
