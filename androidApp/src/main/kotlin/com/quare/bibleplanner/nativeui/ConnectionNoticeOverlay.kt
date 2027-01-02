package com.quare.bibleplanner.nativeui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.quare.bibleplanner.R
import com.quare.bibleplanner.android.designsystem.connection.LocalConnectionActions
import com.quare.bibleplanner.android.designsystem.connection.titleRes
import com.quare.bibleplanner.android.designsystem.layout.bottomPadding
import com.quare.bibleplanner.core.connection.domain.model.ConnectionFailureCause
import com.quare.bibleplanner.feature.connectiontrouble.presentation.model.ConnectionNoticeUiEvent
import com.quare.bibleplanner.feature.connectiontrouble.presentation.viewmodel.ConnectionNoticeViewModel
import org.koin.compose.viewmodel.koinViewModel

private val noticeMaxWidth = 600.dp

// Why: in the snackbar's place and under it, so a message of the app covers the notice instead of waiting behind it.
@Composable
internal fun BoxScope.ConnectionNoticeOverlay(bottomInsetPx: () -> Float) {
    val viewModel = koinViewModel<ConnectionNoticeViewModel>()
    val uiState by viewModel.uiState.collectAsState()
    val cause = uiState.cause
    val isFailureShown = LocalConnectionActions.current?.isFailureShown == true
    LaunchedEffect(isFailureShown) { viewModel.onEvent(ConnectionNoticeUiEvent.OnFailureScreenChange(isFailureShown)) }
    val isVisible = uiState.isSessionLost || cause != null
    var lastState by remember { mutableStateOf(uiState) }
    SideEffect { if (isVisible) lastState = uiState }
    AnimatedVisibility(
        visible = isVisible,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .bottomPadding(heightPx = bottomInsetPx)
            .padding(12.dp),
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        val shownState = if (isVisible) uiState else lastState
        val isSessionLost = shownState.isSessionLost
        Snackbar(
            modifier = Modifier
                .widthIn(max = noticeMaxWidth)
                .semantics { liveRegion = LiveRegionMode.Polite },
            action = {
                TextButton(
                    onClick = {
                        viewModel.onEvent(
                            if (isSessionLost) {
                                ConnectionNoticeUiEvent.OnLoginClick
                            } else {
                                ConnectionNoticeUiEvent.OnUnderstandClick
                            },
                        )
                    },
                    // Why: it still shows while it leaves, and a second tap would open the login twice.
                    enabled = isVisible,
                ) {
                    Text(
                        text = stringResource(
                            if (isSessionLost) {
                                R.string.connection_notice_session_lost_login
                            } else {
                                R.string.connection_notice_understand
                            },
                        ),
                        color = MaterialTheme.colorScheme.inversePrimary,
                    )
                }
            },
        ) {
            Text(
                text = shownState.cause.takeUnless { isSessionLost }?.let { connectionNoticeText(it) }
                    ?: stringResource(R.string.connection_notice_session_lost),
            )
        }
    }
}

@Composable
private fun connectionNoticeText(cause: ConnectionFailureCause): String = stringResource(
    if (cause == ConnectionFailureCause.SLOW_NETWORK) {
        R.string.connection_notice_slow
    } else {
        R.string.connection_notice_saved
    },
    stringResource(cause.titleRes),
)
