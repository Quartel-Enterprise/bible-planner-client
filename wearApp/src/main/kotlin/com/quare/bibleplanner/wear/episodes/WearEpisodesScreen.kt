package com.quare.bibleplanner.wear.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ScreenScaffold
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.KickerText
import com.quare.bibleplanner.wear.component.SecondaryText

@Composable
internal fun WearEpisodesScreen() {
    val columnState = rememberTransformingLazyColumnState()
    ScreenScaffold(scrollState = columnState) { contentPadding ->
        TransformingLazyColumn(
            state = columnState,
            contentPadding = contentPadding,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(
                space = 4.dp,
                alignment = Alignment.CenterVertically,
            ),
            rotaryScrollableBehavior = null,
        ) {
            item { KickerText(text = stringResource(R.string.wear_episodes_kicker)) }
            item { SecondaryText(text = stringResource(R.string.wear_episodes_on_phone)) }
        }
    }
}
