package com.quare.bibleplanner.android.feature.episodes

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePictureInPictureControl
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerStatus
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiEvent
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodePlayerUiState
import kotlin.math.roundToInt

private const val ACTION_CONTROL = "com.quare.bibleplanner.episodes.PIP_CONTROL"
private const val EXTRA_CONTROL = "control"
private const val STAGE_WIDTH_RATIO = 16
private const val STAGE_HEIGHT_RATIO = 9

/*
 * Why: leaving the app while a video plays on the watch page keeps it playing in the system's Picture-in-Picture
 * window, as YouTube does: the window enters by itself (Android 12+, or on the leave hint before), with back 10 s,
 * play/pause and, for an episode the person can play, the next one. Audio only, a paused or loading episode and a
 * device without Picture-in-Picture leave the app as before, the audio going on with its notification. Returns whether
 * the activity is in the window now, for the page to draw only its stage.
 */
@Composable
internal fun rememberEpisodePictureInPicture(
    state: EpisodePlayerUiState,
    stageBounds: Rect,
    onEvent: (EpisodePlayerUiEvent) -> Unit,
): Boolean {
    val activity = LocalContext.current as? ComponentActivity ?: return false
    val isSupported = remember(activity) {
        activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }
    var isInPictureInPicture by remember(activity) { mutableStateOf(activity.isInPictureInPictureMode) }
    if (!isSupported) return false
    val currentOnEvent by rememberUpdatedState(onEvent)
    val loaded = state as? EpisodePlayerUiState.Loaded
    val isPlaying = loaded?.status == EpisodePlayerStatus.PLAYING
    // Why: a sheet over the page would show in the small window over the video.
    val isEligible = isPlaying && loaded?.isAudioOnly == false && loaded.openSheet == null
    val hasPlayableNext = loaded?.nextEpisode?.isLocked == false
    // Why: the page recomposes ten times a second, while the window's settings only change with these.
    val actions = remember(isPlaying, hasPlayableNext) {
        createActions(
            context = activity,
            isPlaying = isPlaying,
            hasPlayableNext = hasPlayableNext,
        )
    }
    val sourceRect = stageBounds.toSourceRect()
    val params = remember(isEligible, actions, sourceRect) {
        createParams(
            sourceRect = sourceRect,
            isAutoEnterEnabled = isEligible,
            actions = actions,
        )
    }
    val currentParams by rememberUpdatedState(params)
    val currentIsEligible by rememberUpdatedState(isEligible)
    DisposableEffect(params) {
        activity.setPictureInPictureParams(params)
        onDispose { }
    }
    DisposableEffect(activity) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                val control = EpisodePictureInPictureControl.entries
                    .getOrNull(intent.getIntExtra(EXTRA_CONTROL, -1)) ?: return
                currentOnEvent(EpisodePlayerUiEvent.OnPictureInPictureControlClick(control))
            }
        }
        ContextCompat.registerReceiver(
            activity,
            receiver,
            IntentFilter(ACTION_CONTROL),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        val modeListener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPictureInPicture = info.isInPictureInPictureMode
            // Why: a closed window leaves the activity stopped, while an expanded one brings it back to the front.
            val isDismissed = !info.isInPictureInPictureMode &&
                activity.lifecycle.currentState == Lifecycle.State.CREATED
            currentOnEvent(
                EpisodePlayerUiEvent.OnPictureInPictureChange(
                    isActive = info.isInPictureInPictureMode,
                    isDismissed = isDismissed,
                ),
            )
        }
        activity.addOnPictureInPictureModeChangedListener(modeListener)
        // Why: before Android 12 the window can't enter by itself, so the leave hint (home, recents) enters it.
        val leaveHintListener = Runnable {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && currentIsEligible) {
                activity.enterPictureInPictureMode(currentParams)
            }
        }
        activity.addOnUserLeaveHintListener(leaveHintListener)
        onDispose {
            activity.unregisterReceiver(receiver)
            activity.removeOnPictureInPictureModeChangedListener(modeListener)
            activity.removeOnUserLeaveHintListener(leaveHintListener)
            // Why: once the watch page leaves, leaving the app no longer opens the window.
            activity.setPictureInPictureParams(
                createParams(
                    sourceRect = null,
                    isAutoEnterEnabled = false,
                    actions = emptyList(),
                ),
            )
        }
    }
    return isInPictureInPicture
}

// Why: whole pixels, so a stage moving by fractions (a scroll) doesn't send the window new settings each frame.
private fun Rect.toSourceRect(): android.graphics.Rect? = takeUnless { it.isEmpty }?.let { bounds ->
    android.graphics.Rect(
        bounds.left.roundToInt(),
        bounds.top.roundToInt(),
        bounds.right.roundToInt(),
        bounds.bottom.roundToInt(),
    )
}

private fun createParams(
    sourceRect: android.graphics.Rect?,
    isAutoEnterEnabled: Boolean,
    actions: List<RemoteAction>,
): PictureInPictureParams {
    val builder = PictureInPictureParams
        .Builder()
        .setAspectRatio(Rational(STAGE_WIDTH_RATIO, STAGE_HEIGHT_RATIO))
        .setActions(actions)
    sourceRect?.let(builder::setSourceRectHint)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder
            .setAutoEnterEnabled(isAutoEnterEnabled)
            .setSeamlessResizeEnabled(false)
    }
    return builder.build()
}

// Why: a locked next episode would open the paywall inside the small window, so the window offers none.
private fun createActions(
    context: Context,
    isPlaying: Boolean,
    hasPlayableNext: Boolean,
): List<RemoteAction> = listOfNotNull(
    context.createAction(
        control = EpisodePictureInPictureControl.SKIP_BACKWARD,
        iconRes = R.drawable.episode_pip_rewind,
        titleRes = R.string.episode_player_skip_backward,
    ),
    context.createAction(
        control = EpisodePictureInPictureControl.PLAY_PAUSE,
        iconRes = if (isPlaying) R.drawable.episode_pip_pause else R.drawable.episode_pip_play,
        titleRes = if (isPlaying) R.string.episode_player_pause else R.string.episode_player_play,
    ),
    context
        .createAction(
            control = EpisodePictureInPictureControl.NEXT,
            iconRes = R.drawable.episode_pip_next,
            titleRes = R.string.episode_player_next_episode,
        ).takeIf { hasPlayableNext },
)

private fun Context.createAction(
    control: EpisodePictureInPictureControl,
    iconRes: Int,
    titleRes: Int,
): RemoteAction {
    val intent = Intent(ACTION_CONTROL)
        .setPackage(packageName)
        .putExtra(EXTRA_CONTROL, control.ordinal)
    val pendingIntent = PendingIntent.getBroadcast(
        this,
        control.ordinal,
        intent,
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    val title = getString(titleRes)
    return RemoteAction(
        Icon.createWithResource(this, iconRes),
        title,
        title,
        pendingIntent,
    )
}

@Composable
internal fun EpisodePictureInPictureStageBox(state: EpisodePlayerUiState) {
    val scenes = (state as? EpisodePlayerUiState.Loaded)
        ?.frame
        ?.scenes
        .orEmpty()
    EpisodeStageImage(
        scenes = scenes,
        modifier = Modifier.fillMaxSize(),
    )
}
