package com.quare.bibleplanner.feature.episodes.presentation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EpisodePlayerNavRoute
import com.quare.bibleplanner.ui.component.icon.BackIcon
import org.koin.compose.koinInject

// Why: no shared Compose screen can play an episode, so like the series a frame with only its way back is left here.
@OptIn(ExperimentalMaterial3Api::class)
fun EntryProviderScope<NavKey>.episodePlayer() {
    entry<EpisodePlayerNavRoute> {
        val navigator = koinInject<Navigator>()
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        BackIcon(
                            platform = koinInject(),
                            onBackClick = navigator::navigateBack,
                        )
                    },
                )
            },
        ) {}
    }
}
