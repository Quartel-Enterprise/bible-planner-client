package com.quare.bibleplanner.core.navigation.slot

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.quare.bibleplanner.core.model.route.BookDetailsNavRoute
import com.quare.bibleplanner.feature.bookdetails.presentation.BookEpisodesSectionSlot

/*
 * Why: no shared Compose screen can play an episode (the JVM and the web can't stream one, and iOS draws the book in
 * SwiftUI), so the shared book page shows no series card; Android draws it in android/feature/book_details.
 */
internal object RootBookEpisodesSection : BookEpisodesSectionSlot {
    @Composable
    override fun Content(
        route: BookDetailsNavRoute,
        modifier: Modifier,
    ) {
    }
}
