package com.quare.bibleplanner.android.designsystem.search

// Why: a run of a menu's options under an optional title, such as a filter menu's testaments or progress.
data class ListMenuGroup(
    val title: String?,
    val options: List<ListMenuOption>,
)
