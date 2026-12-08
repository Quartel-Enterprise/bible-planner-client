package com.quare.bibleplanner.feature.bookdetails.presentation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute

// Why: the book's series card belongs to the episodes feature, which the book page can't depend on.
fun interface BookEpisodesSectionSlot {
    @Composable
    fun Content(
        route: BookDetailsNavRoute,
        modifier: Modifier,
    )
}
