package com.quare.bibleplanner.feature.verse.annotations.presentation.model

import com.quare.bibleplanner.core.verseannotations.domain.model.NoteDrawingContent
import software.quare.loadable.Loadable

/*
 * Why: noteDrawings holds, by note id, only the drawings of the rows on screen, which each row asks for as it shows.
 * Every drawing of a long list at once would be read, and kept, for nothing.
 */
data class AnnotationsUiState(
    val content: Loadable<AnnotationsContentUiModel>,
    val openMenuItemKey: String?,
    val openFilterMenu: AnnotationFilterMenu?,
    val pendingRemoval: AnnotationItemUiModel?,
    val isCustomRangePickerOpen: Boolean,
    val isSearchOpen: Boolean,
    val searchQuery: String,
    val noteDrawings: Map<String, NoteDrawingContent>,
)
