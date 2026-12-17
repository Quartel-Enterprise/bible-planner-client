package com.quare.bibleplanner.core.search.presentation.model

data class FilterOptionModel<T : Any>(
    val type: T,
    val isSelected: Boolean,
)
