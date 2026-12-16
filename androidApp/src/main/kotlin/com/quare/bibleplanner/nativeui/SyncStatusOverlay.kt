package com.quare.bibleplanner.nativeui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.R
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.feature.syncstatus.presentation.model.SyncStatusPhase
import com.quare.bibleplanner.feature.syncstatus.presentation.viewmodel.SyncStatusViewModel
import org.koin.compose.viewmodel.koinViewModel

private val pillMaxWidth = 600.dp

/*
 * Why: the first sync after a sign-in lands the account's data a piece at a time, so the root tells the user it is
 * on its way without blocking anything: a compact pill in the snackbar's place, with no action and no taps of its
 * own, which a message on the root's snackbar simply covers for a moment.
 */
@Composable
fun BoxScope.SyncStatusOverlay(bottomInsetPx: () -> Float) {
    val viewModel = koinViewModel<SyncStatusViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val isVisible = uiState.phase != SyncStatusPhase.HIDDEN
    // Why: keeps the last phase on screen while the pill slides away.
    val lastShownPhase = remember { LastShownPhase() }
    if (isVisible) lastShownPhase.value = uiState.phase
    // Why: the content lambda must capture the phase itself; a read of the plain holder inside it is never tracked.
    val pillPhase = lastShownPhase.value
    AnimatedVisibility(
        visible = isVisible,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .bottomPadding(heightPx = bottomInsetPx)
            .padding(12.dp),
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        SyncStatusPill(phase = pillPhase)
    }
}

private class LastShownPhase {
    var value: SyncStatusPhase = SyncStatusPhase.BRINGING_DATA
}

@Composable
private fun SyncStatusPill(phase: SyncStatusPhase) {
    Surface(
        modifier = Modifier
            .widthIn(max = pillMaxWidth)
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
    ) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "sync_status_phase",
        ) { shownPhase ->
            Row(
                modifier = Modifier.padding(
                    start = 14.dp,
                    top = 10.dp,
                    end = 18.dp,
                    bottom = 10.dp,
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    PhaseIcon(phase = shownPhase)
                }
                Text(
                    text = stringResource(shownPhase.toTextRes()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun PhaseIcon(phase: SyncStatusPhase) {
    when (phase) {
        SyncStatusPhase.ALL_SET -> Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.inversePrimary,
        )

        SyncStatusPhase.FAILED -> Icon(
            imageVector = Icons.Rounded.Info,
            contentDescription = null,
        )

        SyncStatusPhase.BRINGING_DATA, SyncStatusPhase.HIDDEN -> CircularProgressIndicator(
            modifier = Modifier.size(16.dp),
            color = MaterialTheme.colorScheme.inversePrimary,
            strokeWidth = 2.dp,
        )
    }
}

private fun SyncStatusPhase.toTextRes(): Int = when (this) {
    SyncStatusPhase.ALL_SET -> R.string.sync_status_all_set
    SyncStatusPhase.FAILED -> R.string.sync_status_failed
    SyncStatusPhase.BRINGING_DATA, SyncStatusPhase.HIDDEN -> R.string.sync_status_bringing_data
}
