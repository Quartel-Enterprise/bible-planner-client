package com.quare.bibleplanner.wear.episodes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.CompactButtonDefaults
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import com.quare.bibleplanner.core.episodes.domain.model.ContinueEpisodeKind
import com.quare.bibleplanner.core.watch.domain.model.WatchNowPlayingModel
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiEvent
import com.quare.bibleplanner.core.watch.presentation.episodes.WatchEpisodesUiState
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.component.EdgeButtonScreen
import com.quare.bibleplanner.wear.component.KickerText
import com.quare.bibleplanner.wear.component.LoadingScreen
import com.quare.bibleplanner.wear.component.SecondaryText
import com.quare.bibleplanner.wear.component.trimTapTarget
import com.quare.bibleplanner.wear.nowplaying.createNowPlayingItem

// Why: the crown switches the home pages, so nothing here scrolls with it.
@Composable
internal fun WearEpisodesScreen(
    uiState: WatchEpisodesUiState,
    nowPlaying: WatchNowPlayingModel?,
    onEvent: (WatchEpisodesUiEvent) -> Unit,
    onNowPlayingClick: () -> Unit,
) {
    val nowPlayingItem = createNowPlayingItem(
        nowPlaying = nowPlaying,
        onClick = onNowPlayingClick,
    )
    when (uiState) {
        WatchEpisodesUiState.Loading -> LoadingScreen()

        is WatchEpisodesUiState.Loaded -> ContinueEpisodeScreen(
            state = uiState,
            nowPlayingItem = nowPlayingItem,
            onEvent = onEvent,
        )

        WatchEpisodesUiState.NothingPublished -> NothingPublishedScreen(nowPlayingItem)

        is WatchEpisodesUiState.Unavailable -> EpisodesUnavailableScreen(
            reason = uiState.reason,
            noConnectionMessage = stringResource(R.string.wear_episodes_no_connection_message),
            unavailableTitle = stringResource(R.string.wear_episodes_unavailable_title),
            isCrownScrollEnabled = false,
            topItem = nowPlayingItem,
            onRetryClick = { onEvent(WatchEpisodesUiEvent.OnRetryClick) },
        )
    }
}

@Composable
private fun ContinueEpisodeScreen(
    state: WatchEpisodesUiState.Loaded,
    nowPlayingItem: (TransformingLazyColumnScope.() -> Unit)?,
    onEvent: (WatchEpisodesUiEvent) -> Unit,
) {
    EdgeButtonScreen(
        buttonText = stringResource(R.string.wear_listen),
        buttonColors = ButtonDefaults.buttonColors(),
        isCrownScrollEnabled = false,
        onButtonClick = { onEvent(WatchEpisodesUiEvent.OnListenClick) },
    ) {
        if (nowPlayingItem == null) {
            item { KickerText(text = stringResource(state.kind.toKickerRes())) }
        } else {
            nowPlayingItem()
        }
        item {
            Text(
                text = state.title,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                maxLines = if (nowPlayingItem == null) 2 else 1,
                // Why: the small type fits more in one line. With the button of what is playing over it, a second line leaves the bottom one no room.
                style = if (nowPlayingItem == null) {
                    MaterialTheme.typography.titleLarge.withoutLargerText()
                } else {
                    MaterialTheme.typography.titleSmall
                },
            )
        }
        item {
            // Why: one line under the button of what is playing, as the title above it.
            SecondaryText(
                text = state.getSummaryLabel(),
                maxLines = if (nowPlayingItem == null) Int.MAX_VALUE else 1,
            )
        }
        item {
            CompactButton(
                onClick = { onEvent(WatchEpisodesUiEvent.OnAllEpisodesClick) },
                modifier = Modifier.trimTapTarget(),
                colors = ButtonDefaults.filledTonalButtonColors(),
            ) {
                Text(text = stringResource(R.string.wear_all_episodes))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    modifier = Modifier.size(CompactButtonDefaults.ExtraSmallIconSize),
                )
            }
        }
    }
}

// Why: the largest text of the screen already. Growing with the rest, it takes a second line and leaves the bottom button no room.
@Composable
private fun TextStyle.withoutLargerText(): TextStyle {
    val density = LocalDensity.current
    if (density.fontScale <= 1f) return this
    // Why: from Android 14 the text grows by a curve, not by fontScale, and only Dp.toSp undoes that curve.
    return with(density) {
        copy(
            fontSize = fontSize.value.dp.toSp(),
            lineHeight = lineHeight.value.dp.toSp(),
        )
    }
}

@Composable
private fun NothingPublishedScreen(nowPlayingItem: (TransformingLazyColumnScope.() -> Unit)?) {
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
            nowPlayingItem?.invoke(this)
            item { KickerText(text = stringResource(R.string.wear_episodes_kicker)) }
            item { SecondaryText(text = stringResource(R.string.wear_episodes_nothing_published)) }
        }
    }
}

private fun ContinueEpisodeKind.toKickerRes(): Int = when (this) {
    ContinueEpisodeKind.CONTINUE -> R.string.wear_episodes_continue_kicker
    ContinueEpisodeKind.START -> R.string.wear_episodes_start_kicker
    ContinueEpisodeKind.LISTEN_AGAIN -> R.string.wear_episodes_again_kicker
}
