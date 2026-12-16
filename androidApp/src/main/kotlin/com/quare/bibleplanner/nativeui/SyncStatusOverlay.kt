package com.quare.bibleplanner.nativeui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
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
    // Why: AnimatedContent keeps the leaving phase on screen while the pill slides away, and crossfades the others.
    AnimatedContent(
        targetState = uiState.phase,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .bottomPadding(heightPx = bottomInsetPx)
            .padding(12.dp),
        transitionSpec = {
            val isEntering = initialState == SyncStatusPhase.HIDDEN
            val isLeaving = targetState == SyncStatusPhase.HIDDEN
            val enter = if (isEntering) slideInVertically(initialOffsetY = { it }) + fadeIn() else fadeIn()
            val exit = if (isLeaving) slideOutVertically(targetOffsetY = { it }) + fadeOut() else fadeOut()
            enter togetherWith exit
        },
        contentAlignment = Alignment.BottomCenter,
        label = "sync_status_phase",
    ) { phase ->
        if (phase != SyncStatusPhase.HIDDEN) {
            SyncStatusPill(phase = phase)
        }
    }
}

// Why: a plain Box rather than a Material Surface, which would take the taps meant for what lies under the pill.
@Composable
private fun SyncStatusPill(phase: SyncStatusPhase) {
    val shape = MaterialTheme.shapes.extraLarge
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.inverseOnSurface) {
        Row(
            modifier = Modifier
                .widthIn(max = pillMaxWidth)
                .shadow(
                    elevation = 6.dp,
                    shape = shape,
                ).background(
                    color = MaterialTheme.colorScheme.inverseSurface,
                    shape = shape,
                ).semantics { liveRegion = LiveRegionMode.Polite }
                .padding(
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
                PhaseIcon(phase = phase)
            }
            Text(
                text = stringResource(phase.toTextRes()),
                style = MaterialTheme.typography.bodyMedium,
            )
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

        // Why: the overlay never draws the pill for HIDDEN; the exhaustive when puts it with the spinner.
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
