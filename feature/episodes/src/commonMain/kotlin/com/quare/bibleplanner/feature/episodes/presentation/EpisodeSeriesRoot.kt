package com.quare.bibleplanner.feature.episodes.presentation

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.quare.bibleplanner.core.model.Navigator
import com.quare.bibleplanner.core.model.route.EpisodeSeriesNavRoute
import com.quare.bibleplanner.ui.component.icon.BackIcon
import org.koin.compose.koinInject

// Why: like the Episodes tab, a frame with only its way back; Android draws the series in android/feature/episodes.
@OptIn(ExperimentalMaterial3Api::class)
fun EntryProviderScope<NavKey>.episodeSeries() {
    entry<EpisodeSeriesNavRoute> {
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
